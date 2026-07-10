import { describe, expect, it } from 'vitest'
import * as THREE from 'three'
import { inspectGlbObjects } from './glbObjectInspector'

describe('inspectGlbObjects', () => {
  it('returns named mesh and group records with world measurements', () => {
    const root = new THREE.Group()
    const group = new THREE.Group()
    group.name = 'equipment_group'
    group.position.set(4, 0, 0)

    const mesh = new THREE.Mesh(new THREE.BoxGeometry(2, 4, 6), new THREE.MeshBasicMaterial())
    mesh.name = 'object_130'
    mesh.position.set(1, 2, 3)
    group.add(mesh, new THREE.Mesh(new THREE.BoxGeometry(1, 1, 1)))
    root.add(group, new THREE.PerspectiveCamera(), new THREE.DirectionalLight())

    const records = inspectGlbObjects(root)

    expect(records.map((record) => record.object_name)).toEqual(['equipment_group', 'object_130'])
    expect(records[1]).toMatchObject({
      type: 'Mesh',
      position: { x: 5, y: 2, z: 3 },
      boundingBox: { x: 2, y: 4, z: 6 },
    })
  })
})
