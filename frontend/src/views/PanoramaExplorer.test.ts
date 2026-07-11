import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import PanoramaExplorer from './PanoramaExplorer.vue'

const apiMocks = vi.hoisted(() => ({
  panoramas: vi.fn(),
  panoramaScene: vi.fn(),
  generateQRCode: vi.fn(),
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
    vi.clearAllMocks()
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
