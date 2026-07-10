import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import PanoramaExplorer from './PanoramaExplorer.vue'

const apiMocks = vi.hoisted(() => ({
  panoramas: vi.fn(),
  panoramaScene: vi.fn(),
}))

const gltfLoaderMocks = vi.hoisted(() => ({
  loadAsync: vi.fn(),
}))

const inspectorMocks = vi.hoisted(() => ({
  inspectGlbObjects: vi.fn(),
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
}))

vi.mock('three/examples/jsm/loaders/GLTFLoader.js', () => ({
  GLTFLoader: class {
    loadAsync = gltfLoaderMocks.loadAsync
  },
}))

vi.mock('three/examples/jsm/utils/SkeletonUtils.js', () => ({
  clone: (model: unknown) => model,
}))

vi.mock('./glbObjectInspector', () => ({
  inspectGlbObjects: inspectorMocks.inspectGlbObjects,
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
          modelType: 'chemical-fume-hood',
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
        },
      ],
    })
    gltfLoaderMocks.loadAsync.mockImplementation(async () => ({ scene: createModelScene() }))
    inspectorMocks.inspectGlbObjects.mockReturnValue([
      {
        object_name: 'object_130',
        type: 'Mesh',
        position: { x: 1, y: 2, z: 3 },
        boundingBox: { x: 4, y: 5, z: 6 },
      },
    ])
  })

  it('shows database-backed hotspot descriptions without overlay equipment models', async () => {
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    expect(apiMocks.panoramas).toHaveBeenCalled()
    expect(apiMocks.panoramaScene).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('A301 lab scene')
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledTimes(1)
    expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledWith('/models/lab.glb')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('EQ-LAB-FH-001')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('chemical-fume-hood')
    expect(wrapper.get('[data-test="device-card"]').text()).toContain('lab.glb')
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

  it('inspects the displayed GLB clone and downloads its object list as JSON', async () => {
    const createObjectUrl = vi.fn(() => 'blob:glb-objects')
    const revokeObjectUrl = vi.fn()
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: createObjectUrl })
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: revokeObjectUrl })
    let downloadedFileName = ''
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (this: HTMLAnchorElement) {
      downloadedFileName = this.download
    })
    const wrapper = mount(PanoramaExplorer)
    await flushPromises()

    const loadedClone = await (
      gltfLoaderMocks.loadAsync.mock.results[0].value as Promise<{ scene: unknown }>
    ).then((gltf) => gltf.scene)
    expect(inspectorMocks.inspectGlbObjects).toHaveBeenCalledWith(loadedClone)
    expect(wrapper.get('[data-test="export-glb-objects"]').attributes('disabled')).toBe('false')

    await wrapper.get('[data-test="export-glb-objects"]').trigger('click')

    expect(createObjectUrl).toHaveBeenCalledWith(expect.any(Blob))
    expect(click).toHaveBeenCalled()
    expect(downloadedFileName).toBe('glb_object_list.json')
    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:glb-objects')
  })
})
