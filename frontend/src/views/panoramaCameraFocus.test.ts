import { describe, expect, it } from 'vitest'
import * as THREE from 'three'
import {
  calculateFallbackFocus,
  calculateObjectFocus,
  parseHotspotPosition,
} from './panoramaCameraFocus'

function createCamera() {
  const camera = new THREE.PerspectiveCamera(50, 16 / 9, 0.1, 100)
  camera.position.set(8, 4, 8)
  camera.updateMatrixWorld(true)
  return camera
}

describe('panorama camera focus', () => {
  it('frames a transformed object from the current viewing side and above its center', () => {
    const object = new THREE.Mesh(new THREE.BoxGeometry(2, 4, 6), new THREE.MeshBasicMaterial())
    object.position.set(2, 3, -1)
    object.updateMatrixWorld(true)
    const camera = createCamera()

    const pose = calculateObjectFocus(object, camera)

    expect(pose).not.toBeNull()
    expect(pose?.target.toArray()).toEqual([2, 3, -1])
    expect(pose!.position.y).toBeGreaterThan(pose!.target.y)
    const currentSide = new THREE.Vector3().subVectors(camera.position, pose!.target).setY(0).normalize()
    const focusSide = new THREE.Vector3().subVectors(pose!.position, pose!.target).setY(0).normalize()
    expect(focusSide.dot(currentSide)).toBeGreaterThan(0.99)
  })

  it('places the camera farther away for a larger object', () => {
    const camera = createCamera()
    const small = new THREE.Mesh(new THREE.BoxGeometry(1, 1, 1), new THREE.MeshBasicMaterial())
    const large = new THREE.Mesh(new THREE.BoxGeometry(5, 5, 5), new THREE.MeshBasicMaterial())
    small.updateMatrixWorld(true)
    large.updateMatrixWorld(true)

    const smallPose = calculateObjectFocus(small, camera)!
    const largePose = calculateObjectFocus(large, camera)!

    expect(largePose.position.distanceTo(largePose.target)).toBeGreaterThan(
      smallPose.position.distanceTo(smallPose.target),
    )
  })

  it('parses only complete finite position JSON coordinates', () => {
    const validPosition = parseHotspotPosition('{"x":1.5,"y":2,"z":-3}')
    expect(validPosition).not.toBeNull()
    expect(validPosition!.toArray()).toEqual([1.5, 2, -3])
    expect(parseHotspotPosition('{"x":1,"y":2}')).toBeNull()
    expect(parseHotspotPosition('{"x":1,"y":2,"z":"3"}')).toBeNull()
    expect(parseHotspotPosition('{broken')).toBeNull()
    expect(parseHotspotPosition(undefined)).toBeNull()
  })

  it('translates the current camera offset to a fallback target', () => {
    const pose = calculateFallbackFocus(
      new THREE.Vector3(4, 5, 6),
      new THREE.Vector3(8, 4, 8),
      new THREE.Vector3(1, 2, 3),
    )

    expect(pose.target.toArray()).toEqual([4, 5, 6])
    expect(pose.position.toArray()).toEqual([11, 7, 11])
  })
})
