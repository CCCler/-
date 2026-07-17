import type * as THREE from 'three'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'

const gltfLoader = new GLTFLoader()
const modelCache = new Map<string, Promise<THREE.Object3D>>()

export function loadCachedPanoramaModel(url: string): Promise<THREE.Object3D> {
  const cached = modelCache.get(url)
  if (cached) return cached

  let pending: Promise<THREE.Object3D>
  pending = gltfLoader.loadAsync(url)
    .then((gltf) => gltf.scene)
    .catch((error) => {
      if (modelCache.get(url) === pending) modelCache.delete(url)
      throw error
    })
  modelCache.set(url, pending)
  return pending
}

export function clearPanoramaModelCache() {
  modelCache.clear()
}
