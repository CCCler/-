# Panorama Scene Resource Loading Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Load each panorama scene's GLB from the `resource_url` returned by the backend, including id 1 at `/models/hemical_laboratory.glb`.

**Architecture:** Keep the backend response unchanged because it already maps `resource_url` to `coverUrl`. Publish the configured GLB under Vite's `public/models` directory and make the Three.js scene rebuild prefer `sceneDetail.coverUrl`, with the existing model URL only as a missing-value fallback.

**Tech Stack:** Vue 3, TypeScript, Vite, Three.js `GLTFLoader`, Vitest, Vue Test Utils

---

### Task 1: Prove the scene detail controls the GLB URL

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`
- Test: `frontend/src/views/PanoramaExplorer.test.ts`

- [ ] **Step 1: Write the failing dynamic-resource test**

Add `coverUrl: '/models/hemical_laboratory.glb'` to the mocked `panoramaScene` response and change the main loading assertion to:

```ts
expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledWith('/models/hemical_laboratory.glb')
```

- [ ] **Step 2: Run the targeted test and verify RED**

Run:

```powershell
cd frontend
npm.cmd test -- --run src/views/PanoramaExplorer.test.ts
```

Expected: FAIL because the component actually calls `loadAsync('/models/lab.glb')`.

- [ ] **Step 3: Commit the failing test**

```powershell
git add frontend/src/views/PanoramaExplorer.test.ts
git commit -m "test: cover panorama scene resource URL"
```

### Task 2: Load the configured scene resource with fallback

**Files:**
- Modify: `frontend/src/views/PanoramaExplorer.vue`
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`
- Test: `frontend/src/views/PanoramaExplorer.test.ts`

- [ ] **Step 1: Implement the minimal dynamic selection**

In `rebuildLabScene`, replace the fixed URL call with:

```ts
const modelUrl = sceneDetail.value?.coverUrl?.trim() || labModelUrl
const laboratory = await loadModel(modelUrl)
```

- [ ] **Step 2: Run the targeted test and verify GREEN**

Run:

```powershell
cd frontend
npm.cmd test -- --run src/views/PanoramaExplorer.test.ts
```

Expected: all tests in `PanoramaExplorer.test.ts` PASS.

- [ ] **Step 3: Add the fallback regression test**

Override the detail mock without `coverUrl`, mount the component, and assert:

```ts
expect(gltfLoaderMocks.loadAsync).toHaveBeenCalledWith('/models/lab.glb')
```

- [ ] **Step 4: Run the targeted test again**

Run:

```powershell
cd frontend
npm.cmd test -- --run src/views/PanoramaExplorer.test.ts
```

Expected: dynamic URL and fallback tests both PASS.

- [ ] **Step 5: Commit the component fix**

```powershell
git add frontend/src/views/PanoramaExplorer.vue frontend/src/views/PanoramaExplorer.test.ts
git commit -m "fix: load configured panorama scene model"
```

### Task 3: Publish and verify the configured GLB

**Files:**
- Create: `frontend/public/models/hemical_laboratory.glb`
- Source: `models/hemical_laboratory.glb`

- [ ] **Step 1: Copy the model without transforming it**

```powershell
Copy-Item -LiteralPath models/hemical_laboratory.glb -Destination frontend/public/models/hemical_laboratory.glb
```

- [ ] **Step 2: Verify source and published hashes match**

```powershell
Get-FileHash models/hemical_laboratory.glb
Get-FileHash frontend/public/models/hemical_laboratory.glb
```

Expected: identical SHA256 hashes.

- [ ] **Step 3: Run the frontend regression suite and build**

```powershell
cd frontend
npm.cmd test -- --run src/views/PanoramaExplorer.test.ts
npm.cmd run build
```

Expected: tests PASS and Vite build completes successfully.

- [ ] **Step 4: Verify Vite serves the file**

Start the frontend, request `http://localhost:5173/models/hemical_laboratory.glb`, and compare the response length with the local file size.

Expected: HTTP 200 and `16388184` bytes.

- [ ] **Step 5: Verify the page**

Open `/extensions/panorama`, select id 1 if needed, and inspect the model request and UI.

Expected: `/models/hemical_laboratory.glb` returns HTTP 200 and no model-load error is shown.

- [ ] **Step 6: Commit the published model**

```powershell
git add frontend/public/models/hemical_laboratory.glb
git commit -m "assets: publish chemical laboratory panorama model"
```
