<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as THREE from 'three'
import { gsap } from 'gsap'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import * as SkeletonUtils from 'three/examples/jsm/utils/SkeletonUtils.js'
import { equipmentApi, extensionApi } from '../api/modules'
import type { PanoramaHotspot, PanoramaScene } from '../types/api'
import { calculateFallbackFocus, calculateObjectFocus, parseHotspotPosition } from './panoramaCameraFocus'
import { labModelUrl } from './panoramaModels'

type SceneDetail = PanoramaScene & { hotspots: PanoramaHotspot[] }

const router = useRouter()
const scenes = ref<PanoramaScene[]>([])
const selectedSceneId = ref<number>()
const sceneDetail = ref<SceneDetail>()
const selectedHotspot = ref<PanoramaHotspot | null>(null)
const selectedHotspotId = ref<number>()
const loading = ref(false)
const modelError = ref('')
const canvasHost = ref<HTMLElement>()
const qrcodeVisible = ref(false)
const qrcodeLoading = ref(false)
const qrcodeImageUrl = ref('')

let threeScene: THREE.Scene | null = null
let camera: THREE.PerspectiveCamera | null = null
let renderer: THREE.WebGLRenderer | null = null
let controls: OrbitControls | null = null
let focusTimeline: gsap.core.Timeline | null = null
let animationId = 0
const interactiveObjects: THREE.Object3D[] = []
const raycaster = new THREE.Raycaster()
const pointer = new THREE.Vector2()
const gltfLoader = new GLTFLoader()
const modelCache = new Map<string, Promise<THREE.Object3D>>()

const selectedScene = computed(() => scenes.value.find((item) => item.id === selectedSceneId.value))
const sceneHotspots = computed(() => sceneDetail.value?.hotspots ?? [])
const hotspotCount = computed(() => sceneDetail.value?.hotspots.length ?? 0)

async function loadScenes() {
  loading.value = true
  try {
    scenes.value = await extensionApi.panoramas()
    selectedSceneId.value = scenes.value[0]?.id
    if (selectedSceneId.value) {
      await loadScene(selectedSceneId.value)
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载 3D 全景场景失败')
  } finally {
    loading.value = false
  }
}

async function loadScene(id: number) {
  loading.value = true
  try {
    sceneDetail.value = await extensionApi.panoramaScene(id)
    selectedHotspot.value = sceneDetail.value.hotspots[0] ?? null
    selectedHotspotId.value = selectedHotspot.value?.id
    await nextTick()
    await rebuildLabScene()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载场景详情失败')
  } finally {
    loading.value = false
  }
}

function initThree() {
  if (!canvasHost.value || renderer) return

  threeScene = new THREE.Scene()
  threeScene.add(new THREE.AmbientLight(0xffffff, 0.65))

  const keyLight = new THREE.DirectionalLight(0xffffff, 0.9)
  keyLight.position.set(3, 5, 4)
  threeScene.add(keyLight)

  camera = new THREE.PerspectiveCamera(50, 1, 0.1, 100)
  camera.position.set(-2.94, 3.26, 6.08)
  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  canvasHost.value.appendChild(renderer.domElement)

  controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = true
  controls.minDistance = 0.5
  controls.maxDistance = 12
  controls.minPolarAngle = 0.16
  controls.maxPolarAngle = 1.15
  controls.target.set(0, 0.7, 0)
  controls.addEventListener('start', stopFocusAnimation)
  controls.update()

  canvasHost.value.addEventListener('click', onCanvasClick)
  window.addEventListener('resize', resizeRenderer)

  resizeRenderer()
  animate()
}

async function rebuildLabScene() {
  if (!threeScene) return

  modelError.value = ''
  interactiveObjects.splice(0)
  threeScene.children
    .filter((child) => child.userData?.layer === 'lab')
    .forEach((child) => threeScene?.remove(child))

  try {
    const modelUrl = sceneDetail.value?.coverUrl?.trim() || labModelUrl
    const laboratory = await loadModel(modelUrl)
    const laboratoryRoot = SkeletonUtils.clone(laboratory)
    laboratoryRoot.userData.layer = 'lab'
    threeScene.add(laboratoryRoot)
    if (selectedHotspot.value) focusHotspot(selectedHotspot.value)
  } catch (error) {
    modelError.value = error instanceof Error ? error.message : '模型加载失败'
    ElMessage.error(modelError.value)
  }
}

function loadModel(url: string) {
  let pending = modelCache.get(url)
  if (!pending) {
    pending = gltfLoader.loadAsync(url).then((gltf) => gltf.scene)
    modelCache.set(url, pending)
  }
  return pending
}

function selectHotspot(hotspot: PanoramaHotspot) {
  if (selectedHotspot.value?.id !== hotspot.id) {
    releaseQrcodeImage()
    qrcodeVisible.value = false
  }
  selectedHotspot.value = hotspot
  selectedHotspotId.value = hotspot.id
  focusHotspot(hotspot)
}

// QR generation stays in the equipment module; panorama only displays its existing PNG response.
function releaseQrcodeImage() {
  if (qrcodeImageUrl.value) URL.revokeObjectURL(qrcodeImageUrl.value)
  qrcodeImageUrl.value = ''
}

async function openEquipmentQrcode() {
  const hotspot = selectedHotspot.value
  if (!hotspot?.targetId || !hotspot.equipmentQrcodeUrl) return

  releaseQrcodeImage()
  qrcodeVisible.value = true
  qrcodeLoading.value = true
  try {
    qrcodeImageUrl.value = await equipmentApi.generateQRCode(hotspot.targetId)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '设备二维码加载失败')
  } finally {
    qrcodeLoading.value = false
  }
}

function selectHotspotById(id: number | string) {
  const numericId = Number(id)
  const hotspot = sceneHotspots.value.find((item) => item.id === numericId)
  if (hotspot) {
    selectHotspot(hotspot)
  }
}

function stopFocusAnimation() {
  focusTimeline?.kill()
  focusTimeline = null
}

function focusHotspot(hotspot: PanoramaHotspot) {
  if (!threeScene || !camera || !controls) return

  let pose = null
  if (hotspot.objectName) {
    const object = threeScene.getObjectByName(hotspot.objectName)
    if (object) pose = calculateObjectFocus(object, camera)
  }

  if (!pose) {
    const fallbackCenter = parseHotspotPosition(hotspot.positionJson)
    if (fallbackCenter) {
      pose = calculateFallbackFocus(fallbackCenter, camera.position, controls.target)
    }
  }

  if (!pose) return

  stopFocusAnimation()
  const target = pose.target
  focusTimeline = gsap.timeline({
    onComplete: () => {
      controls?.target.set(target.x, target.y, target.z)
      controls?.update()
      focusTimeline = null
    },
  })
  focusTimeline
    .to(camera.position, {
      x: pose.position.x,
      y: pose.position.y,
      z: pose.position.z,
      duration: 2,
      ease: 'power2.inOut',
    }, 0)
    .to(controls.target, {
      x: target.x,
      y: target.y,
      z: target.z,
      duration: 2,
      ease: 'power2.inOut',
    }, 0)
}

function resizeRenderer() {
  if (!canvasHost.value || !renderer || !camera) return
  const width = canvasHost.value.clientWidth || 800
  const height = canvasHost.value.clientHeight || 520
  renderer.setSize(width, height)
  camera.aspect = width / height
  camera.updateProjectionMatrix()
}

function animate() {
  controls?.update()
  if (renderer && threeScene && camera) {
    renderer.render(threeScene, camera)
  }
  animationId = window.requestAnimationFrame(animate)
}

function onCanvasClick(event: MouseEvent) {
  if (!canvasHost.value || !camera) return
  const rect = canvasHost.value.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  raycaster.setFromCamera(pointer, camera)
  const hit = raycaster.intersectObjects(interactiveObjects, true)[0]
  let target: THREE.Object3D | undefined = hit?.object
  while (target && !target.userData.hotspot) target = target.parent ?? undefined
  const hotspot = target?.userData.hotspot as PanoramaHotspot | undefined
  if (hotspot) {
    selectHotspot(hotspot)
  }
}

watch(selectedSceneId, (id) => {
  if (id) {
    loadScene(id)
  }
})

watch(selectedHotspotId, (id) => {
  if (id !== undefined) {
    selectHotspotById(id)
  }
})

onMounted(async () => {
  await nextTick()
  initThree()
  await loadScenes()
})

onBeforeUnmount(() => {
  if (animationId) window.cancelAnimationFrame(animationId)
  canvasHost.value?.removeEventListener('click', onCanvasClick)
  window.removeEventListener('resize', resizeRenderer)
  stopFocusAnimation()
  releaseQrcodeImage()
  controls?.dispose()
  renderer?.dispose()
  modelCache.clear()
  renderer = null
  controls = null
  threeScene = null
  camera = null
})
</script>

<template>
  <div class="panorama-page">
    <div class="lab-page-header">
      <div>
        <h1>3D 全景展示</h1>
        <p>{{ selectedScene?.sceneName ?? '加载实验室场景' }}</p>
      </div>
      <div class="panorama-actions">
        <el-select
          v-model="selectedSceneId"
          class="scene-select lab-glass-select"
          data-test="scene-select"
          popper-class="lab-glass-select-popper"
          :disabled="loading"
        >
          <el-option v-for="item in scenes" :key="item.id" :label="item.sceneName" :value="item.id" />
        </el-select>
        <el-button :loading="loading" @click="loadScenes">刷新</el-button>
        <el-button @click="router.push('/extensions')">返回</el-button>
      </div>
    </div>

    <section v-loading="loading" class="panorama-shell">
      <div ref="canvasHost" class="panorama-canvas" data-test="panorama-canvas"></div>

      <aside class="panorama-panel">
        <div>
          <p class="panel-label">当前场景</p>
          <h2>{{ sceneDetail?.sceneName ?? '-' }}</h2>
          <p>{{ sceneDetail?.roomName ?? '实验室空间' }} · {{ sceneDetail?.location ?? '校内实验楼' }}</p>
          <div class="panel-stats">
            <span>{{ hotspotCount }} 个设备热点</span>
            <span>{{ sceneDetail?.visibility ?? '-' }}</span>
          </div>
        </div>

        <div class="hotspot-selector">
          <label for="hotspot-select">设备热点</label>
          <select
            id="hotspot-select"
            v-model.number="selectedHotspotId"
            class="hotspot-select lab-glass-native-select"
            data-test="hotspot-select"
            :disabled="sceneHotspots.length === 0"
          >
            <option v-for="hotspot in sceneHotspots" :key="hotspot.id" :value="hotspot.id">
              {{ hotspot.equipmentName ?? hotspot.name }}
            </option>
          </select>
        </div>

        <div v-if="selectedHotspot" class="device-card" data-test="device-card">
          <p class="panel-label">设备信息</p>
          <h3>{{ selectedHotspot.equipmentName ?? selectedHotspot.name }}</h3>
          <p>{{ selectedHotspot.description }}</p>
          <dl>
            <div v-if="selectedHotspot.equipmentAssetNo">
              <dt>设备编号</dt>
              <dd>{{ selectedHotspot.equipmentAssetNo }}</dd>
            </div>
            <div>
              <dt>类型</dt>
              <dd>{{ selectedHotspot.equipmentType ?? selectedHotspot.targetType }}</dd>
            </div>
            <div>
              <dt>模型</dt>
              <dd>{{ selectedHotspot.equipmentModel ?? selectedHotspot.modelType ?? 'primitive' }}</dd>
            </div>
            <div v-if="selectedHotspot.equipmentStatus">
              <dt>设备状态</dt>
              <dd>{{ selectedHotspot.equipmentStatus }}</dd>
            </div>
            <div v-if="selectedHotspot.targetId">
              <dt>设备 ID</dt>
              <dd>{{ selectedHotspot.targetId }}</dd>
            </div>
          </dl>
          <el-button
            v-if="selectedHotspot.targetId && selectedHotspot.equipmentQrcodeUrl"
            class="device-qrcode-button"
            data-test="hotspot-qrcode-button"
            type="primary"
            @click="openEquipmentQrcode"
          >
            设备二维码
          </el-button>
        </div>
      </aside>
    </section>

    <el-dialog
      v-model="qrcodeVisible"
      data-test="hotspot-qrcode-dialog"
      title="设备二维码"
      width="420px"
      @closed="releaseQrcodeImage"
    >
      <div v-loading="qrcodeLoading" class="hotspot-qrcode-panel">
        <strong>{{ selectedHotspot?.equipmentName ?? selectedHotspot?.name }}</strong>
        <span>{{ selectedHotspot?.equipmentAssetNo ?? '' }}</span>
        <img
          v-if="qrcodeImageUrl"
          :src="qrcodeImageUrl"
          :alt="`${selectedHotspot?.equipmentName ?? selectedHotspot?.name}二维码`"
          data-test="hotspot-qrcode-image"
        />
        <el-empty v-else-if="!qrcodeLoading" description="暂无二维码" />
      </div>
      <template #footer>
        <el-button @click="qrcodeVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.panorama-page {
  min-height: 100%;
}

.panorama-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.scene-select {
  width: 240px;
}

.panorama-shell {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 16px;
  min-height: 620px;
}

.panorama-canvas {
  min-height: 620px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: linear-gradient(180deg, #eef4fb 0%, #d9e2ec 100%);
}

.panorama-canvas :deep(canvas) {
  display: block;
  width: 100%;
  height: 100%;
}

.panorama-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 16px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-bg-color);
}

.panel-label {
  margin: 0 0 6px;
  color: var(--el-color-primary);
  font-size: 12px;
  font-weight: 700;
}

.panorama-panel h2,
.device-card h3 {
  margin: 0 0 8px;
}

.panorama-panel p {
  margin: 0;
  color: var(--el-text-color-regular);
  line-height: 1.6;
}

.panel-stats {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}

.panel-stats span {
  padding: 5px 8px;
  border-radius: 6px;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  font-size: 12px;
}

.hotspot-selector {
  display: grid;
  gap: 8px;
}

.hotspot-selector label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  font-weight: 700;
}

.hotspot-select {
  width: 100%;
  min-height: 38px;
}

.device-card {
  padding: 14px;
  border-radius: 8px;
  color: #edf5ff;
  background: #1c2735;
}

.device-card p {
  color: #c6d4e5;
}

.device-card dl {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin: 14px 0 0;
}

.device-card dt {
  color: #8fb8ff;
  font-size: 12px;
}

.device-card dd {
  margin: 3px 0 0;
}

.device-qrcode-button {
  width: 100%;
  margin-top: 16px;
}

.hotspot-qrcode-panel {
  display: grid;
  gap: 10px;
  justify-items: center;
  min-height: 260px;
}

.hotspot-qrcode-panel span {
  color: var(--el-text-color-secondary);
}

.hotspot-qrcode-panel img {
  width: min(280px, 100%);
  aspect-ratio: 1;
  object-fit: contain;
}

.empty-module {
  display: grid;
  min-height: 360px;
  place-items: center;
}

@media (max-width: 980px) {
  .panorama-actions,
  .panorama-shell {
    display: grid;
    grid-template-columns: 1fr;
  }

  .scene-select {
    width: 100%;
  }
}
</style>
