<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as THREE from 'three'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import * as SkeletonUtils from 'three/examples/jsm/utils/SkeletonUtils.js'
import { extensionApi } from '../api/modules'
import type { PanoramaHotspot, PanoramaScene } from '../types/api'
import { inspectGlbObjects } from './glbObjectInspector'
import type { GlbObjectRecord } from './glbObjectInspector'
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
const glbObjectRecords = ref<GlbObjectRecord[]>([])
const canvasHost = ref<HTMLElement>()

let threeScene: THREE.Scene | null = null
let camera: THREE.PerspectiveCamera | null = null
let renderer: THREE.WebGLRenderer | null = null
let animationId = 0
let dragging = false
let lastPointerX = 0
let lastPointerY = 0
let yaw = -0.45
let pitch = 0.45
let distance = 7.5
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
  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  canvasHost.value.appendChild(renderer.domElement)

  canvasHost.value.addEventListener('pointerdown', onPointerDown)
  window.addEventListener('pointermove', onPointerMove)
  window.addEventListener('pointerup', onPointerUp)
  canvasHost.value.addEventListener('wheel', onWheel, { passive: false })
  canvasHost.value.addEventListener('click', onCanvasClick)
  window.addEventListener('resize', resizeRenderer)

  resizeRenderer()
  animate()
}

async function rebuildLabScene() {
  if (!threeScene) return

  modelError.value = ''
  glbObjectRecords.value = []
  interactiveObjects.splice(0)
  threeScene.children
    .filter((child) => child.userData?.layer === 'lab')
    .forEach((child) => threeScene?.remove(child))

  try {
    const laboratory = await loadModel(labModelUrl)
    const laboratoryRoot = SkeletonUtils.clone(laboratory)
    laboratoryRoot.userData.layer = 'lab'
    threeScene.add(laboratoryRoot)
    glbObjectRecords.value = inspectGlbObjects(laboratoryRoot)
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
  selectedHotspot.value = hotspot
  selectedHotspotId.value = hotspot.id
}

function exportGlbObjectList() {
  if (glbObjectRecords.value.length === 0) return

  const json = JSON.stringify(glbObjectRecords.value, null, 2)
  const blob = new Blob([json], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = 'glb_object_list.json'
  anchor.click()
  URL.revokeObjectURL(url)
}

function selectHotspotById(id: number | string) {
  const numericId = Number(id)
  const hotspot = sceneHotspots.value.find((item) => item.id === numericId)
  if (hotspot) {
    selectHotspot(hotspot)
  }
}

function updateCamera() {
  if (!camera) return
  const y = Math.sin(pitch) * distance
  const radius = Math.cos(pitch) * distance
  camera.position.set(Math.sin(yaw) * radius, y, Math.cos(yaw) * radius)
  camera.lookAt(0, 0.7, 0)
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
  updateCamera()
  if (renderer && threeScene && camera) {
    renderer.render(threeScene, camera)
  }
  animationId = window.requestAnimationFrame(animate)
}

function onPointerDown(event: PointerEvent) {
  dragging = true
  lastPointerX = event.clientX
  lastPointerY = event.clientY
}

function onPointerMove(event: PointerEvent) {
  if (!dragging) return
  const dx = event.clientX - lastPointerX
  const dy = event.clientY - lastPointerY
  yaw -= dx * 0.008
  pitch = Math.min(1.15, Math.max(0.16, pitch + dy * 0.006))
  lastPointerX = event.clientX
  lastPointerY = event.clientY
}

function onPointerUp() {
  dragging = false
}

function onWheel(event: WheelEvent) {
  event.preventDefault()
  distance = Math.min(12, Math.max(4.2, distance + event.deltaY * 0.006))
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
    selectedHotspot.value = hotspot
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
  canvasHost.value?.removeEventListener('pointerdown', onPointerDown)
  window.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('pointerup', onPointerUp)
  canvasHost.value?.removeEventListener('wheel', onWheel)
  canvasHost.value?.removeEventListener('click', onCanvasClick)
  window.removeEventListener('resize', resizeRenderer)
  renderer?.dispose()
  modelCache.clear()
  renderer = null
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
        <el-button
          data-test="export-glb-objects"
          :disabled="glbObjectRecords.length === 0"
          @click="exportGlbObjectList"
        >
          导出 GLB 对象 JSON
        </el-button>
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
        </div>
      </aside>
    </section>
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
