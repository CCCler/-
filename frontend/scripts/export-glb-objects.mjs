import { readFile, writeFile } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import * as THREE from 'three'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import * as SkeletonUtils from 'three/examples/jsm/utils/SkeletonUtils.js'

if (!globalThis.self) {
  globalThis.self = globalThis
}

if (!globalThis.ProgressEvent) {
  globalThis.ProgressEvent = class ProgressEvent extends Event {
    constructor(type, init = {}) {
      super(type)
      this.lengthComputable = init.lengthComputable ?? false
      this.loaded = init.loaded ?? 0
      this.total = init.total ?? 0
    }
  }
}

const frontendRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const modelPath = path.join(frontendRoot, 'public', 'models', 'lab.glb')
const outputPath = path.join(frontendRoot, 'public', 'models', 'glb_object_list.json')

function parseGlb(arrayBuffer, resourcePath) {
  return new Promise((resolve, reject) => {
    new GLTFLoader().parse(arrayBuffer, resourcePath, resolve, reject)
  })
}

function inspectClone(root) {
  root.updateMatrixWorld(true)
  const records = []

  root.traverse((object) => {
    if (!(object.isMesh || object.isGroup) || !object.name.trim()) return

    const position = new THREE.Vector3()
    const boundingBox = new THREE.Vector3()
    object.getWorldPosition(position)
    new THREE.Box3().setFromObject(object).getSize(boundingBox)

    records.push({
      object_name: object.name,
      type: object.type,
      position: { x: position.x, y: position.y, z: position.z },
      boundingBox: { x: boundingBox.x, y: boundingBox.y, z: boundingBox.z },
    })
  })

  return records
}

async function main() {
  const modelBuffer = await readFile(modelPath)
  const arrayBuffer = modelBuffer.buffer.slice(modelBuffer.byteOffset, modelBuffer.byteOffset + modelBuffer.byteLength)
  const resourcePath = pathToFileURL(`${path.dirname(modelPath)}${path.sep}`).href
  const gltf = await parseGlb(arrayBuffer, resourcePath)
  const laboratoryRoot = SkeletonUtils.clone(gltf.scene)
  const scene = new THREE.Scene()
  scene.add(laboratoryRoot)
  scene.updateMatrixWorld(true)

  const records = inspectClone(laboratoryRoot)
  await writeFile(outputPath, `${JSON.stringify(records, null, 2)}\n`, 'utf8')
  console.log(`Generated ${records.length} GLB object records at ${outputPath}`)
}

main().catch((error) => {
  console.error(error)
  process.exitCode = 1
})
