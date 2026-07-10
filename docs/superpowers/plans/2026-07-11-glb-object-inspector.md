# GLB Object Inspector Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Generate and download `glb_object_list.json` containing the names, types, world positions, and bounding-box sizes of meaningful Mesh and Group objects from the final cloned GLB scene.

**Architecture:** A focused `glbObjectInspector.ts` utility traverses the displayed clone and returns typed JSON-safe records. `PanoramaExplorer.vue` invokes it only after the clone is attached to the Three.js scene, stores the current results, and exposes a download button that serializes those results without calling any backend API.

**Tech Stack:** Vue 3, TypeScript, Three.js, Vitest, Vue Test Utils, browser Blob/Object URL APIs.

---

## File Map

- Create `frontend/src/views/glbObjectInspector.ts`: pure inspection and JSON record types.
- Create `frontend/src/views/glbObjectInspector.test.ts`: traversal, filtering, world-position, and bounds tests.
- Modify `frontend/src/views/PanoramaExplorer.vue`: scan the final clone and download the current result.
- Modify `frontend/src/views/PanoramaExplorer.test.ts`: extend Three.js mocks and verify page integration.

### Task 1: Drive the inspector utility with failing tests

**Files:**
- Create: `frontend/src/views/glbObjectInspector.test.ts`
- Create later: `frontend/src/views/glbObjectInspector.ts`

- [ ] **Step 1: Write the filtering and measurement test**

Create a test that imports `inspectGlbObjects`, constructs real Three.js nodes with a named group, named mesh, unnamed mesh, camera, and light, applies parent transforms, and asserts exactly the named Group and Mesh records are returned:

```typescript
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
```

- [ ] **Step 2: Run the test and verify RED**

Run: `npm.cmd test -- src/views/glbObjectInspector.test.ts --run` from `frontend`.

Expected: FAIL because `./glbObjectInspector` does not exist.

### Task 2: Implement GLB clone inspection

**Files:**
- Create: `frontend/src/views/glbObjectInspector.ts`
- Test: `frontend/src/views/glbObjectInspector.test.ts`

- [ ] **Step 1: Define the serializable record type and implementation**

Implement:

```typescript
import * as THREE from 'three'

export interface GlbObjectRecord {
  object_name: string
  type: string
  position: { x: number; y: number; z: number }
  boundingBox: { x: number; y: number; z: number }
}

export function inspectGlbObjects(root: THREE.Object3D): GlbObjectRecord[] {
  root.updateMatrixWorld(true)
  const records: GlbObjectRecord[] = []
  const worldPosition = new THREE.Vector3()
  const size = new THREE.Vector3()

  root.traverse((object) => {
    if (!(object instanceof THREE.Mesh || object instanceof THREE.Group) || !object.name.trim()) return
    object.getWorldPosition(worldPosition)
    new THREE.Box3().setFromObject(object).getSize(size)
    records.push({
      object_name: object.name,
      type: object.type,
      position: { x: worldPosition.x, y: worldPosition.y, z: worldPosition.z },
      boundingBox: { x: size.x, y: size.y, z: size.z },
    })
  })

  return records
}
```

- [ ] **Step 2: Run the focused test and verify GREEN**

Run: `npm.cmd test -- src/views/glbObjectInspector.test.ts --run` from `frontend`.

Expected: one test passes.

### Task 3: Drive page integration with a failing test

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`
- Modify later: `frontend/src/views/PanoramaExplorer.vue`

- [ ] **Step 1: Extend the test mocks for inspection geometry**

Add `name`, `type`, `updateMatrixWorld`, `getWorldPosition`, `Vector3`, `Box3`, and `Group` behavior needed by the inspector. Make `createModelScene()` return a named Group containing a named Mesh so the final cloned root has exportable records.

- [ ] **Step 2: Add the failing export-control test**

Mount the page, await GLB loading, assert the clone was added before inspection results enabled the control, then assert:

```typescript
expect(wrapper.get('[data-test="export-glb-objects"]').attributes('disabled')).toBeUndefined()
```

Stub `URL.createObjectURL`, `URL.revokeObjectURL`, and the anchor click. Click the button and verify a JSON Blob is created and the temporary download name is `glb_object_list.json`.

- [ ] **Step 3: Run the page test and verify RED**

Run: `npm.cmd test -- src/views/PanoramaExplorer.test.ts --run` from `frontend`.

Expected: FAIL because the export control does not exist.

### Task 4: Integrate inspection and JSON download

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.vue`
- Test: `frontend/src/views/PanoramaExplorer.test.ts`

- [ ] **Step 1: Store results from the final attached clone**

Import `inspectGlbObjects` and `GlbObjectRecord`, create `const glbObjectRecords = ref<GlbObjectRecord[]>([])`, clear it before rebuild, and after:

```typescript
threeScene.add(laboratoryRoot)
```

assign:

```typescript
glbObjectRecords.value = inspectGlbObjects(laboratoryRoot)
```

- [ ] **Step 2: Implement the browser JSON download**

Add:

```typescript
function exportGlbObjectList() {
  if (glbObjectRecords.value.length === 0) return
  const blob = new Blob([JSON.stringify(glbObjectRecords.value, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = 'glb_object_list.json'
  anchor.click()
  URL.revokeObjectURL(url)
}
```

- [ ] **Step 3: Add the export control**

Place an Element Plus button in the existing panorama action area:

```vue
<el-button
  data-test="export-glb-objects"
  :disabled="glbObjectRecords.length === 0"
  @click="exportGlbObjectList"
>
  导出 GLB 对象 JSON
</el-button>
```

- [ ] **Step 4: Run both focused tests and verify GREEN**

Run: `npm.cmd test -- src/views/glbObjectInspector.test.ts src/views/PanoramaExplorer.test.ts --run` from `frontend`.

Expected: inspector and panorama tests pass.

### Task 5: Verify regression and scope boundaries

**Files:**
- Verify only; do not modify database files or backend files.

- [ ] **Step 1: Run all frontend tests**

Run: `npm.cmd test -- --run` from `frontend`.

Expected: all Vitest tests pass; existing Vue unresolved-component warnings may remain but no new failures occur.

- [ ] **Step 2: Run type checking and production build**

Run: `npm.cmd run build` from `frontend`.

Expected: `vue-tsc --noEmit` and Vite build succeed.

- [ ] **Step 3: Inspect final scope**

Run `git diff --check` and inspect `git diff -- frontend/src/views`.

Expected: changes are limited to the inspector utility, its tests, and panorama page integration. No database, backend, hotspot persistence, camera, raycasting, or animation logic changes are present.
