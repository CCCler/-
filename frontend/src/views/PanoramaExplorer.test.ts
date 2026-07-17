import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import PanoramaExplorer from './PanoramaExplorer.vue'
import { useAuthStore } from '../stores/auth'
import { clearPanoramaModelCache } from './panoramaModelCache'

const apiMocks = vi.hoisted(() => ({
  panoramas: vi.fn(),
  panoramaScene: vi.fn(),
  generateQRCode: vi.fn(),
  getProcessDetail: vi.fn(),
  getPanoramaEquipmentContext: vi.fn(),
  startPanoramaEquipment: vi.fn(),
  endPanoramaEquipment: vi.fn(),
}))

const routeMocks = vi.hoisted(() => ({
  query: {} as Record<string, string>,
  push: vi.fn(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: routeMocks.query }),
  useRouter: () => ({ push: routeMocks.push }),
}))

const gltfLoaderMocks = vi.hoisted(() => ({
  loadAsync: vi.fn(),
}))

const sceneMocks = vi.hoisted(() => ({
  getObjectByName: vi.fn(),
}))

const controlsMocks = vi.hoisted(() => ({
  instances: [] as Array<{
    target: { x: number; y: number; z: number; set: ReturnType<typeof vi.fn>; copy: ReturnType<typeof vi.fn> }
    update: ReturnType<typeof vi.fn>
    addEventListener: ReturnType<typeof vi.fn>
    dispose: ReturnType<typeof vi.fn>
  }>,
}))

const gsapMocks = vi.hoisted(() => ({
  timelines: [] as Array<{
    to: ReturnType<typeof vi.fn>
    kill: ReturnType<typeof vi.fn>
  }>,
  timeline: vi.fn(),
}))

const focusMocks = vi.hoisted(() => ({
  calculateObjectFocus: vi.fn(),
  parseHotspotPosition: vi.fn(),
  calculateFallbackFocus: vi.fn(),
}))

const qrcodeMocks = vi.hoisted(() => ({
  revokeObjectURL: vi.fn(),
}))

function createModelScene() {
  return {
    children: [],
    parent: null,
    userData: {},
    position: { set: vi.fn() },
    rotation: { y: 0 },
    scale: { setScalar: vi.fn() },
    traverse: vi.fn(),
  }
}

vi.mock('../api/modules', () => ({
  extensionApi: apiMocks,
  equipmentApi: {
    generateQRCode: apiMocks.generateQRCode,
  },
}))

vi.mock('../api/teaching', () => ({
  teachingApi: {
    getProcessDetail: apiMocks.getProcessDetail,
    getPanoramaEquipmentContext: apiMocks.getPanoramaEquipmentContext,
    startPanoramaEquipment: apiMocks.startPanoramaEquipment,
    endPanoramaEquipment: apiMocks.endPanoramaEquipment,
  },
}))

vi.mock('three/examples/jsm/loaders/GLTFLoader.js', () => ({
  GLTFLoader: class {
    loadAsync = gltfLoaderMocks.loadAsync
  },
}))

vi.mock('three/examples/jsm/utils/SkeletonUtils.js', () => ({
  clone: (model: unknown) => model,
}))

vi.mock('three/examples/jsm/controls/OrbitControls.js', () => ({
  OrbitControls: class {
    target = { x: 0, y: 0, z: 0, set: vi.fn(), copy: vi.fn() }
    update = vi.fn()
    addEventListener = vi.fn()
    dispose = vi.fn()
    enableDamping = false
    minDistance = 0
    maxDistance = 0
    minPolarAngle = 0
    maxPolarAngle = 0

    constructor() {
      controlsMocks.instances.push(this)
    }
  },
}))

vi.mock('gsap', () => ({
  gsap: {
    timeline: gsapMocks.timeline,
  },
}))

vi.mock('./panoramaCameraFocus', () => ({
  calculateObjectFocus: focusMocks.calculateObjectFocus,
  parseHotspotPosition: focusMocks.parseHotspotPosition,
  calculateFallbackFocus: focusMocks.calculateFallbackFocus,
}))

vi.mock('three', () => {
  class Object3D {
    children: unknown[] = []
    userData: Record<string, unknown> = {}
    position = { set: vi.fn() }
    rotation = { y: 0 }
    scale = { setScalar: vi.fn() }
    add(child: unknown) {
      this.children.push(child)
    }
    remove(child: unknown) {
      this.children = this.children.filter((item) => item !== child)
    }
    traverse(callback: (child: Object3D) => void) {
      callback(this)
      this.children.forEach((child) => callback(child as Object3D))
    }
    getObjectByName(name: string) {
      return sceneMocks.getObjectByName(name)
    }
  }

  return {
    Scene: class extends Object3D {},
    PerspectiveCamera: class extends Object3D {
      aspect = 1
      updateProjectionMatrix = vi.fn()
      lookAt = vi.fn()
    },
    WebGLRenderer: class {
      domElement = document.createElement('canvas')
      setSize = vi.fn()
      setPixelRatio = vi.fn()
      render = vi.fn()
      dispose = vi.fn()
    },
    AmbientLight: class extends Object3D {},
    DirectionalLight: class extends Object3D {},
    GridHelper: class extends Object3D {},
    Mesh: class extends Object3D {
      constructor(public geometry?: unknown, public material?: unknown) {
        super()
      }
    },
    MeshBasicMaterial: class {
      constructor(public options?: unknown) {}
    },
    MeshStandardMaterial: class {
      constructor(public options?: unknown) {}
    },
    PlaneGeometry: class {
      constructor(public width?: number, public height?: number) {}
    },
    BoxGeometry: class {
      constructor(public width?: number, public height?: number, public depth?: number) {}
    },
    SphereGeometry: class {
      constructor(public radius?: number) {}
    },
    Raycaster: class {
      setFromCamera = vi.fn()
      intersectObjects = vi.fn(() => [])
    },
    Vector2: class {
      constructor(public x = 0, public y = 0) {}
    },
    Color: class {
      constructor(public color?: string) {}
    },
  }
})

describe('PanoramaExplorer', () => {
  beforeEach(() => {
    clearPanoramaModelCache()
    vi.clearAllMocks()
    setActivePinia(createPinia())
    const auth = useAuthStore()
    auth.permissions = ['teaching:process:view', 'teaching:process:start']
    auth.roles = ['ROLE_STUDENT']
    auth.user = { id: 8, username: 'student', realName: '学生甲', userType: 'student', dept: '化学系', status: 'enabled' }
    Object.defineProperty(URL, 'revokeObjectURL', {
      configurable: true,
      value: qrcodeMocks.revokeObjectURL,
    })
    controlsMocks.instances.splice(0)
    gsapMocks.timelines.splice(0)
    gsapMocks.timeline.mockImplementation(() => {
      const timeline = {
        to: vi.fn().mockReturnThis(),
        kill: vi.fn(),
      }
      gsapMocks.timelines.push(timeline)
      return timeline
    })
    focusMocks.calculateObjectFocus.mockReturnValue({
      target: { x: 1, y: 2, z: 3 },
      position: { x: 4, y: 5, z: 6 },
    })
    focusMocks.parseHotspotPosition.mockReturnValue(null)
    sceneMocks.getObjectByName.mockReturnValue({ name: 'Object_130' })
    apiMocks.panoramas.mockResolvedValue([
      {
        id: 1,
        sceneNo: 'PANO-2026-001',
        sceneName: 'A301 lab scene',
        resourceType: 'three-lab',
        visibility: 'public',
        status: 'enabled',
      },
    ])
    apiMocks.panoramaScene.mockResolvedValue({
      id: 1,
      sceneNo: 'PANO-2026-001',
      sceneName: 'A301 lab scene',
        coverUrl: '/models/hemical_laboratory.glb',
      roomId: 1,
      roomName: 'A301',
      location: 'teaching building',
      hotspots: [
        {
          id: 31,
          sceneNo: 'PANO-2026-002',
          name: '化学通风柜01',
          targetType: 'equipment',
          targetId: 25,
          description: '用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。',
          equipmentAssetNo: 'EQ-LAB-FH-001',
          equipmentName: '化学通风柜01',
          equipmentType: 'chemical-fume-hood',
          equipmentModel: 'lab.glb',
          equipmentStatus: 'available',
          equipmentQrcodeUrl: '/api/equipment/25/qrcode',
          modelType: 'chemical-fume-hood',
          objectName: 'Object_130',
          positionJson: '{"x":-1.4,"y":1.1,"z":-1.2}',
        },
        {
          id: 32,
          sceneNo: 'PANO-2026-002',
          name: '实验室排风扇',
          targetType: 'equipment',
          targetId: 32,
          description: '为实验室排风系统提供动力。',
          equipmentAssetNo: 'EQ-LAB-FAN-001',
          equipmentName: '实验室排风扇',
          equipmentType: 'exhaust-fan',
          equipmentModel: 'lab.glb',
          equipmentStatus: 'available',
          modelType: 'exhaust-fan',
          objectName: 'Object_4',
          positionJson: '{"x":3,"y":2,"z":1}',
        },
      ],
    })
    gltfLoaderMocks.loadAsync.mockImplementation(async () => ({ scene: createModelScene() }))
    apiMocks.generateQRCode.mockResolvedValue('blob:panorama-qrcode')
    apiMocks.getProcessDetail.mockResolvedValue({
      id: 123,
      processNo: 'PROC-123',
      taskId: 45,
      taskTitle: '化学实验',
      studentId: 8,
      studentName: '学生甲',
      roomId: 1,
      roomName: 'A301',
      status: 'running',
    })
    apiMocks.getPanoramaEquipmentContext.mockResolvedValue({
      processId: 123,
      equipmentId: 25,
      assetNo: 'EQ-LAB-FH-001',
      equipmentName: '化学通风柜01',
      equipmentType: 'chemical-fume-hood',
      equipmentStatus: 'available',
      equipmentRoomId: 1,
      processRoomId: 1,
      allowed: true,
      canStart: true,
      canEnd: false,
    })
    apiMocks.startPanoramaEquipment.mockResolvedValue({ activeUsageId: 99, usageStatus: 'in_use', canStart: false, canEnd: true, allowed: true })
    apiMocks.endPanoramaEquipment.mockResolvedValue({ activeUsageId: 99, usageStatus: 'completed', canStart: false, canEnd: false, allowed: true })
    routeMocks.query = {}
  })

  it('keeps teaching controls hidden in normal panorama mode', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.find('[data-test="teaching-equipment-start"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="teaching-equipment-end"]').exists()).toBe(false)
  })

  it('enters teaching mode when a processId query is present', async () => {
    routeMocks.query = { processId: '123', taskId: '45' }
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.get('[data-test="teaching-process-context"]').text()).toContain('教学实验模式')
    expect(wrapper.find('[data-test="teaching-equipment-start"]').exists()).toBe(true)
    expect(apiMocks.getProcessDetail).toHaveBeenCalledWith(123)
    expect(apiMocks.getPanoramaEquipmentContext).toHaveBeenCalledWith(123, 25, 1)
  })

  it('does not load teaching equipment context for a non-equipment hotspot', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.panoramaScene.mockResolvedValue({
      id: 1, sceneNo: 'PANO-1', sceneName: 'A301', roomId: 1,
      hotspots: [{ id: 90, sceneNo: 'PANO-1', name: '安全出口', targetType: 'safety', description: '出口' }],
    })
    mount(PanoramaExplorer)
    await flushPromises()

    expect(apiMocks.getPanoramaEquipmentContext).not.toHaveBeenCalled()
  })

  it('disables teaching operations when the process room differs from the scene room', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.getProcessDetail.mockResolvedValue({ id: 123, taskId: 45, roomId: 2, roomName: 'B201', status: 'running' })
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.text()).toContain('当前实验过程不属于该实验室，无法操作设备。')
    expect(wrapper.get('[data-test="teaching-equipment-start"]').attributes('disabled')).toBe('true')
  })

  it('shows end instead of start when the current equipment is in use', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.getPanoramaEquipmentContext.mockResolvedValue({
      processId: 123, equipmentId: 25, allowed: true, activeUsageId: 99,
      usageStatus: 'in_use', usageSource: 'panorama', canStart: false, canEnd: true,
    })
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.find('[data-test="teaching-equipment-start"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="teaching-equipment-end"]').exists()).toBe(true)
  })

  it('starts panorama equipment and refreshes only the selected context', async () => {
    routeMocks.query = { processId: '123' }
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()
    const sceneCalls = apiMocks.panoramaScene.mock.calls.length
    const modelCalls = gltfLoaderMocks.loadAsync.mock.calls.length

    await wrapper.get('[data-test="teaching-equipment-start"]').trigger('click')
    await flushPromises()

    expect(apiMocks.startPanoramaEquipment).toHaveBeenCalledWith(123, 25, 1)
    expect(apiMocks.getPanoramaEquipmentContext).toHaveBeenCalledTimes(2)
    expect(apiMocks.panoramaScene).toHaveBeenCalledTimes(sceneCalls)
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledTimes(modelCalls)
  })

  it('ends panorama equipment through the teaching API', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.getPanoramaEquipmentContext.mockResolvedValue({ processId: 123, equipmentId: 25, allowed: true, activeUsageId: 99, usageStatus: 'in_use', canStart: false, canEnd: true })
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    await wrapper.get('[data-test="teaching-equipment-end"]').trigger('click')
    await flushPromises()

    expect(apiMocks.endPanoramaEquipment).toHaveBeenCalledWith(123, 25, 1)
  })

  it('prevents duplicate clicks while the selected equipment request is pending', async () => {
    routeMocks.query = { processId: '123' }
    let resolve!: (value: unknown) => void
    apiMocks.startPanoramaEquipment.mockImplementation(() => new Promise((done) => { resolve = done }))
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    const button = wrapper.get('[data-test="teaching-equipment-start"]')
    await button.trigger('click')
    await button.trigger('click')
    expect(apiMocks.startPanoramaEquipment).toHaveBeenCalledTimes(1)
    resolve({ allowed: true })
    await flushPromises()
  })

  it('shows a denied reason returned by the teaching backend', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.getPanoramaEquipmentContext.mockResolvedValue({
      processId: 123, equipmentId: 25, allowed: false, deniedReason: '设备不在当前教学预约的分配范围内', canStart: false, canEnd: false,
    })
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.text()).toContain('设备不在当前教学预约的分配范围内')
    expect(wrapper.get('[data-test="teaching-equipment-start"]').attributes('disabled')).toBe('true')
  })

  it('keeps laboratory managers read-only in teaching panorama mode', async () => {
    const auth = useAuthStore()
    auth.user = { id: 7, username: 'manager', realName: '实验室管理员', userType: 'manager', dept: '实验中心', status: 'enabled' }
    auth.roles = ['ROLE_LAB_MANAGER']
    auth.permissions = ['teaching:process:view', 'teaching:process:manage']
    routeMocks.query = { processId: '123' }
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.find('[data-test="teaching-equipment-start"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="teaching-equipment-end"]').exists()).toBe(false)
  })

  it('marks teacher proxy operations explicitly', async () => {
    const auth = useAuthStore()
    auth.user = { id: 6, username: 'teacher', realName: '教师甲', userType: 'teacher', dept: '化学系', status: 'enabled' }
    auth.roles = ['ROLE_TEACHER']
    auth.permissions = ['teaching:process:view', 'teaching:process:manage']
    routeMocks.query = { processId: '123' }
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.get('[data-test="teaching-process-context"]').text()).toContain('教师/管理员代操作')
    expect(wrapper.find('[data-test="teaching-equipment-start"]').exists()).toBe(true)
  })

  it('keeps the Three scene alive when a teaching context request fails', async () => {
    routeMocks.query = { processId: '123' }
    apiMocks.getPanoramaEquipmentContext.mockRejectedValue(new Error('教学上下文加载失败'))
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.find('[data-test="panorama-canvas"] canvas').exists()).toBe(true)
    expect(wrapper.text()).toContain('教学上下文加载失败')
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledTimes(1)
  })

  it('shows database-backed hotspot descriptions without overlay equipment models', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(apiMocks.panoramas).toHaveBeenCalled()
    expect(apiMocks.panoramaScene).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('A301 lab scene')
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledTimes(1)
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledWith('/models/hemical_laboratory.glb')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('EQ-LAB-FH-001')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('chemical-fume-hood')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('lab.glb')
  })

  it('falls back to the bundled lab model when the scene has no resource URL', async () => {
    apiMocks.panoramaScene.mockResolvedValue({
      id: 1,
      sceneNo: 'PANO-2026-001',
      sceneName: 'A301 lab scene',
      roomName: 'A301',
      location: 'teaching building',
      hotspots: [],
    })

    mount(PanoramaExplorer)
    await flushPromises()

    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledWith('/models/lab.glb')
  })

  it('uses a compact hotspot selector with the device card directly below it', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.findAll('.hotspot-item')).toHaveLength(0)
    expect(wrapper.find('[data-test="scene-select"]').classes()).toContain('lab-glass-select')
    expect(wrapper.find('[data-test="hotspot-select"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hotspot-select"]').classes()).toContain('lab-glass-native-select')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('化学通风柜01')
    expect(wrapper.get('[data-test="device-card"]').text()).not.toContain('实验室排风扇')

    await wrapper.get('[data-test="hotspot-select"]').setValue('32')

    expect(wrapper.get('[data-test="device-card"]').text()).toContain('实验室排风扇')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('EQ-LAB-FAN-001')
  })

  it('loads the existing equipment QR code in a hotspot dialog', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    await wrapper.get('[data-test="hotspot-qrcode-button"]').trigger('click')
    await flushPromises()

    expect(apiMocks.generateQRCode).toHaveBeenCalledWith(25)
    expect(wrapper.find('[data-test="hotspot-qrcode-dialog"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="hotspot-qrcode-image"]').attributes('src')).toBe('blob:panorama-qrcode')

    wrapper.unmount()
    expect(qrcodeMocks.revokeObjectURL).toHaveBeenCalledWith('blob:panorama-qrcode')
  })

  it('opens the existing equipment page from an equipment hotspot', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    await wrapper.get('[data-test="hotspot-detail-button"]').trigger('click')

    expect(routeMocks.push).toHaveBeenCalledWith({ path: '/equipment', query: { equipmentId: '25' } })
  })

  it('hides the QR button when a hotspot is not linked to equipment', async () => {
    apiMocks.panoramaScene.mockResolvedValue({
      id: 1,
      sceneNo: 'PANO-2026-001',
      sceneName: 'A301 lab scene',
      hotspots: [{
        id: 99,
        sceneNo: 'PANO-2026-001',
        name: 'Safety exit',
        targetType: 'safety',
        description: 'Emergency exit',
      }],
    })

    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(wrapper.find('[data-test="hotspot-qrcode-button"]').exists()).toBe(false)
  })

  it('focuses the camera and orbit target on the named object when a hotspot is selected', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(sceneMocks.getObjectByName).toHaveBeenCalledWith('Object_130')
    expect(focusMocks.calculateObjectFocus).toHaveBeenCalled()
    expect(gsapMocks.timeline).toHaveBeenCalled()
    expect(gsapMocks.timelines[0].to).toHaveBeenCalledTimes(2)

    sceneMocks.getObjectByName.mockReturnValue({ name: 'Object_4' })
    await wrapper.get('[data-test="hotspot-select"]').setValue('32')

    expect(sceneMocks.getObjectByName).toHaveBeenCalledWith('Object_4')
  })

  it('uses position JSON when the named object cannot be found', async () => {
    sceneMocks.getObjectByName.mockReturnValue(undefined)
    focusMocks.parseHotspotPosition.mockReturnValue({ x: 3, y: 2, z: 1 })
    focusMocks.calculateFallbackFocus.mockReturnValue({
      target: { x: 3, y: 2, z: 1 },
      position: { x: 6, y: 4, z: 5 },
    })

    mount(PanoramaExplorer)
    await flushPromises()

    expect(focusMocks.parseHotspotPosition).toHaveBeenCalledWith('{"x":-1.4,"y":1.1,"z":-1.2}')
    expect(focusMocks.calculateFallbackFocus).toHaveBeenCalled()
    expect(gsapMocks.timeline).toHaveBeenCalled()
  })
})
