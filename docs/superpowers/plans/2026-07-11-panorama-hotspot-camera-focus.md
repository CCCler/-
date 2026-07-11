# Panorama Hotspot Camera Focus Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Smoothly focus the 3D panorama camera and orbit target on the selected hotspot's named GLB object, with size-aware framing and `positionJson` fallback.

**Architecture:** A focused `panoramaCameraFocus.ts` module owns Box3/FOV framing and fallback coordinate parsing. `PanoramaExplorer.vue` replaces custom camera input with OrbitControls, resolves final clone objects through `threeScene.getObjectByName`, and uses one replaceable GSAP timeline to animate camera position and controls target.

**Tech Stack:** Vue 3, TypeScript, Three.js, OrbitControls, GSAP, Vitest, Vue Test Utils.

---

## File Map

- Create `frontend/src/views/panoramaCameraFocus.ts`: pure target/framing and fallback helpers.
- Create `frontend/src/views/panoramaCameraFocus.test.ts`: real Three.js geometry tests.
- Modify `frontend/src/views/PanoramaExplorer.vue`: OrbitControls lifecycle, object lookup, focus animation, fallback.
- Modify `frontend/src/views/PanoramaExplorer.test.ts`: controls/GSAP mocks and integration tests.
- Modify `frontend/package.json` and `frontend/package-lock.json`: add GSAP dependency.

### Task 1: Drive size-aware framing with failing tests

**Files:**
- Create: `frontend/src/views/panoramaCameraFocus.test.ts`
- Create later: `frontend/src/views/panoramaCameraFocus.ts`

- [ ] Write a test using a transformed `THREE.Mesh` with `BoxGeometry` and a `PerspectiveCamera`. Assert `calculateObjectFocus` returns the Box3 world center, positions the camera above the center, preserves the current horizontal viewing side, and places a larger mesh farther away than a smaller mesh.
- [ ] Run `npm.cmd test -- src/views/panoramaCameraFocus.test.ts --run` from `frontend`.

Expected: FAIL because the helper module does not exist.

### Task 2: Implement and verify pure focus helpers

**Files:**
- Create: `frontend/src/views/panoramaCameraFocus.ts`
- Test: `frontend/src/views/panoramaCameraFocus.test.ts`

- [ ] Define `CameraFocusPose` with `target: THREE.Vector3` and `position: THREE.Vector3`.
- [ ] Implement `calculateObjectFocus(object, camera)` with `Box3.setFromObject`, `getCenter`, `getSize`, vertical/horizontal FOV fit distance, depth allowance, framing padding, current horizontal approach direction, and proportional height offset. Return `null` for empty or non-finite bounds.
- [ ] Implement `parseHotspotPosition(positionJson)` returning a Vector3 only for valid finite numeric `x/y/z`.
- [ ] Implement `calculateFallbackFocus(center, cameraPosition, currentTarget)` by translating the current camera-target offset to the parsed center.
- [ ] Add valid, incomplete, malformed, and non-finite JSON tests.
- [ ] Run the focused helper test and expect all cases to pass.

### Task 3: Introduce OrbitControls and GSAP under failing component tests

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`
- Modify later: `frontend/src/views/PanoramaExplorer.vue`
- Modify later: `frontend/package.json`
- Modify later: `frontend/package-lock.json`

- [ ] Add hoisted mocks for OrbitControls and GSAP timeline calls.
- [ ] Extend the Three.js scene mock with `getObjectByName`, Box3/Vector3-compatible objects, and a final clone containing the named hotspot object.
- [ ] Add a test that switches hotspots and expects `getObjectByName(hotspot.objectName)` plus coordinated camera/target timeline tweens.
- [ ] Add a test where lookup returns undefined and valid `positionJson` still starts animation.
- [ ] Add a test where lookup fails and `positionJson` is invalid; card selection changes but no animation starts.
- [ ] Run `npm.cmd test -- src/views/PanoramaExplorer.test.ts --run` and expect failures because OrbitControls and focus integration do not exist.

### Task 4: Replace custom camera controls and integrate focus

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.vue`
- Modify: `frontend/package.json`
- Modify: `frontend/package-lock.json`

- [ ] Run `npm.cmd install gsap` from `frontend` to add the current GSAP dependency and lockfile entry.
- [ ] Import OrbitControls, GSAP, and focus helpers.
- [ ] Create and configure controls after renderer/camera creation: damping enabled, existing polar limits, practical distance limits, and initial target `(0, 0.7, 0)`.
- [ ] Remove yaw/pitch/distance, pointer drag handlers, wheel handler, and per-frame `updateCamera`; keep canvas click raycasting.
- [ ] Call `controls.update()` in the render loop and dispose controls during unmount.
- [ ] Track the final GLB clone availability. After adding it, call `focusHotspot(selectedHotspot.value)` once.
- [ ] Implement `focusHotspot`: kill the prior timeline, resolve `threeScene.getObjectByName(objectName)`, calculate object pose, fall back to valid `positionJson`, and return without movement if neither works.
- [ ] Animate `camera.position` and `controls.target` in the same two-second GSAP timeline. On completion copy the exact target and update controls.
- [ ] Kill the active timeline when OrbitControls emits `start`, and on unmount.
- [ ] Route selector and canvas selection through `selectHotspot`, which invokes focus only after the scene is ready.
- [ ] Run helper and component tests; expect all focused tests to pass.

### Task 5: Verify regression and boundaries

- [ ] Run `npm.cmd test -- --run`; expect all frontend tests to pass.
- [ ] Run `npm.cmd run build`; expect TypeScript checking and Vite build to pass.
- [ ] Inspect `git diff --check` and the final diff. Confirm no database/backend changes, no hard-coded per-device positions, `positionJson` remains supported, and no material highlighting was added.
