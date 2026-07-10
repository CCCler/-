import * as THREE from 'three'

export interface GlbObjectRecord {
  object_name: string
  type: string
  position: {
    x: number
    y: number
    z: number
  }
  boundingBox: {
    x: number
    y: number
    z: number
  }
}

export function inspectGlbObjects(root: THREE.Object3D): GlbObjectRecord[] {
  root.updateMatrixWorld(true)

  const records: GlbObjectRecord[] = []
  const worldPosition = new THREE.Vector3()
  const boundingBoxSize = new THREE.Vector3()

  root.traverse((object) => {
    const isModelObject = object instanceof THREE.Mesh || object instanceof THREE.Group
    if (!isModelObject || !object.name.trim()) return

    object.getWorldPosition(worldPosition)
    new THREE.Box3().setFromObject(object).getSize(boundingBoxSize)

    records.push({
      object_name: object.name,
      type: object.type,
      position: {
        x: worldPosition.x,
        y: worldPosition.y,
        z: worldPosition.z,
      },
      boundingBox: {
        x: boundingBoxSize.x,
        y: boundingBoxSize.y,
        z: boundingBoxSize.z,
      },
    })
  })

  return records
}
