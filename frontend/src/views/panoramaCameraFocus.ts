import * as THREE from 'three'

export interface CameraFocusPose {
  target: THREE.Vector3
  position: THREE.Vector3
}

export function calculateObjectFocus(
  object: THREE.Object3D,
  camera: THREE.PerspectiveCamera,
): CameraFocusPose | null {
  object.updateWorldMatrix(true, true)
  const box = new THREE.Box3().setFromObject(object)
  if (box.isEmpty()) return null

  const target = box.getCenter(new THREE.Vector3())
  const size = box.getSize(new THREE.Vector3())
  if (![target.x, target.y, target.z, size.x, size.y, size.z].every(Number.isFinite)) return null

  const verticalFov = THREE.MathUtils.degToRad(camera.fov)
  const horizontalFov = 2 * Math.atan(Math.tan(verticalFov / 2) * camera.aspect)
  const fitHeight = size.y / 2 / Math.tan(verticalFov / 2)
  const fitWidth = size.x / 2 / Math.tan(horizontalFov / 2)
  const distance = (Math.max(fitHeight, fitWidth) + size.z / 2) * 1.35

  const approach = new THREE.Vector3().subVectors(camera.position, target).setY(0)
  if (approach.lengthSq() < 1e-8) {
    camera.getWorldDirection(approach).negate().setY(0)
  }
  if (approach.lengthSq() < 1e-8) approach.set(0, 0, 1)
  approach.normalize()

  const heightOffset = size.y * 0.3
  const position = target.clone().addScaledVector(approach, distance)
  position.y += heightOffset

  return { target, position }
}

export function parseHotspotPosition(positionJson?: string): THREE.Vector3 | null {
  if (!positionJson) return null

  try {
    const value: unknown = JSON.parse(positionJson)
    if (!value || typeof value !== 'object') return null
    const { x, y, z } = value as Record<string, unknown>
    if (
      typeof x !== 'number' ||
      typeof y !== 'number' ||
      typeof z !== 'number' ||
      ![x, y, z].every(Number.isFinite)
    ) {
      return null
    }
    return new THREE.Vector3(x, y, z)
  } catch {
    return null
  }
}

export function calculateFallbackFocus(
  center: THREE.Vector3,
  cameraPosition: THREE.Vector3,
  currentTarget: THREE.Vector3,
): CameraFocusPose {
  return {
    target: center.clone(),
    position: center.clone().add(new THREE.Vector3().subVectors(cameraPosition, currentTarget)),
  }
}
