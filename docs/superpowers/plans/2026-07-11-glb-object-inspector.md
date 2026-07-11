# GLB Object Inspector Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the user-facing GLB export control and provide a local command that reads `lab.glb`, scans a final scene-attached clone, and writes `frontend/public/models/glb_object_list.json`.

**Architecture:** A Node ESM script uses Three.js `GLTFLoader.parse` to load the local binary, `SkeletonUtils.clone` to mirror the page clone step, and a new Three.js Scene to establish final world transforms. It filters named Mesh/Group nodes, calculates world positions and bounds, and writes formatted JSON directly to the models folder.

**Tech Stack:** Node.js ESM, Three.js, GLTFLoader, SkeletonUtils, Vitest, Vue 3, TypeScript.

---

### Task 1: Establish a failing command-level check

**Files:**
- Modify later: `frontend/package.json`
- Create later: `frontend/scripts/export-glb-objects.mjs`

- [ ] Run `npm.cmd run inspect:glb` from `frontend`.

Expected: FAIL because the `inspect:glb` npm script does not exist.

### Task 2: Remove the user-facing implementation

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.vue`
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`
- Delete: `frontend/src/views/glbObjectInspector.ts`
- Delete: `frontend/src/views/glbObjectInspector.test.ts`

- [ ] Remove the inspector import, result state, clone-time scan, Blob download function, and export button from `PanoramaExplorer.vue`.
- [ ] Remove the inspector mock and JSON download test from `PanoramaExplorer.test.ts`.
- [ ] Delete the browser-oriented inspector utility and its test because inspection now belongs entirely to the local script.
- [ ] Run `npm.cmd test -- src/views/PanoramaExplorer.test.ts --run` and expect the remaining panorama tests to pass.

### Task 3: Implement the local GLB export command

**Files:**
- Create: `frontend/scripts/export-glb-objects.mjs`
- Modify: `frontend/package.json`
- Generate: `frontend/public/models/glb_object_list.json`

- [ ] Add `"inspect:glb": "node scripts/export-glb-objects.mjs"` to package scripts.
- [ ] Implement filesystem reading of `public/models/lab.glb`, parse its exact ArrayBuffer slice with `GLTFLoader.parse`, clone `gltf.scene`, add the clone to a new `THREE.Scene`, and call `scene.updateMatrixWorld(true)`.
- [ ] Traverse only the clone. Include nodes where `(object.isMesh || object.isGroup) && object.name.trim()`, preserving the exact name and serializing `object.type`, `getWorldPosition`, and `Box3.setFromObject(...).getSize(...)`.
- [ ] Write `JSON.stringify(records, null, 2) + '\n'` to `public/models/glb_object_list.json` only after parsing and inspection complete.
- [ ] Run `npm.cmd run inspect:glb` and expect a successful summary containing the generated record count and output path.

### Task 4: Validate the generated artifact and regressions

**Files:**
- Verify: `frontend/public/models/glb_object_list.json`

- [ ] Parse the generated JSON in PowerShell and verify it is a non-empty array whose every record has `object_name`, `type`, numeric `position.x/y/z`, and numeric `boundingBox.x/y/z`.
- [ ] Run `npm.cmd test -- --run`; expect all frontend tests to pass.
- [ ] Run `npm.cmd run build`; expect TypeScript checking and Vite build to pass.
- [ ] Run `git diff --check` and confirm no database or backend files changed and no user-facing export control remains.
