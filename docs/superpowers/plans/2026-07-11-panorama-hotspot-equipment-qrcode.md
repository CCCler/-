# Panorama Hotspot Equipment QR Code Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an equipment QR-code button and dialog to panorama hotspot cards by reusing the existing equipment QR endpoint and scan-to-borrow page.

**Architecture:** Keep `panorama_hotspot.target_id` as the equipment relationship, expose the existing `/api/equipment/{id}/qrcode` endpoint path in hotspot query results, and let `PanoramaExplorer` reuse `equipmentApi.generateQRCode`. Preserve the established QR token, public scan page, and borrow submission flow unchanged.

**Tech Stack:** MySQL 8, Spring Boot 3, MyBatis annotations, JUnit 5, Vue 3, TypeScript, Element Plus, Vitest

---

### Task 1: Restore the existing equipment view baseline

**Files:**
- Modify: `frontend/src/views/BusinessListView.vue:863`
- Test: `frontend/src/views/BusinessListView.test.ts`

- [ ] **Step 1: Verify the baseline fails because conflict markers remain**

Run:

```powershell
rg -n "<<<<<<<|=======|>>>>>>>" frontend/src/views/BusinessListView.vue
cd frontend
npm.cmd test -- --run src/views/BusinessListView.test.ts
```

Expected: `rg` finds three markers and the Vue test cannot transform the component.

- [ ] **Step 2: Preserve both intended UI blocks and remove only the markers**

Keep the equipment global action slider first, followed by the pagination block:

```vue
<div v-if="moduleName === 'equipment' && globalActionScroll.max > 0" class="business-action-global-slider">
  <input
    aria-label="所有设备操作按钮滑块"
    :max="globalActionScroll.max"
    min="0"
    type="range"
    :value="globalActionScroll.left"
    @input="slideAllActionRows($event)"
  />
</div>
<div class="business-pagination">
  <span class="business-pagination__total">共 {{ page.total }} 条</span>
  <el-pagination
    background
    layout="prev, pager, next, jumper"
    :current-page="page.page"
    :page-size="10"
    :total="page.total"
    :hide-on-single-page="false"
    @current-change="handlePageChange"
  />
</div>
```

- [ ] **Step 3: Verify the existing equipment tests pass**

Run `npm.cmd test -- --run src/views/BusinessListView.test.ts` from `frontend`.

Expected: existing QR-code, borrowing, scrolling, and pagination tests pass.

### Task 2: Verify hotspot-to-equipment associations

**Files:**
- Verify: `database/migration/2026-07-11-panorama-related-data-snapshot.sql`

- [ ] **Step 1: Query live association completeness**

```sql
SELECT ph.id, ph.scene_id, ph.name, ph.target_type, ph.target_id, le.id AS equipment_id
FROM panorama_hotspot ph
LEFT JOIN lab_equipment le
  ON le.id = ph.target_id
 AND le.deleted = 0
WHERE ph.scene_id IN (1,2)
ORDER BY ph.id;
```

Expected: all 17 rows use `target_type='equipment'`, have a non-null `target_id`, and resolve `equipment_id`. Because all are already associated, make no database or migration change.

### Task 3: Return the existing equipment QR endpoint from hotspot queries

**Files:**
- Modify: `backend/src/main/java/com/hd/lab/extensions/mapper/MemberBExtensionMapper.java`
- Modify: `backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java`

- [ ] **Step 1: Write the failing service contract test**

Add `equipmentQrcodeUrl` to the mocked hotspot and assert it survives the service response:

```java
hotspot.put("equipmentQrcodeUrl", "/api/equipment/25/qrcode");

assertThat((List<?>) result.get("hotspots"))
    .first()
    .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
    .containsEntry("equipmentQrcodeUrl", "/api/equipment/25/qrcode");
```

Also add a mapper SQL source assertion that reads the `@Select` annotation and requires `equipmentQrcodeUrl`; this test must fail before the select changes:

```java
Select select = MemberBExtensionMapper.class
    .getMethod("selectHotspotsBySceneId", Long.class)
    .getAnnotation(Select.class);
assertThat(String.join("\n", select.value())).contains("equipmentQrcodeUrl");
```

- [ ] **Step 2: Run the backend test and verify RED**

Run:

```powershell
cd backend
mvn.cmd -Dtest=MemberBExtensionServiceTest test
```

Expected: mapper SQL assertion fails because the alias is absent.

- [ ] **Step 3: Add the computed existing endpoint path**

In `selectHotspotsBySceneId`, after equipment status, add:

```sql
CASE
  WHEN le.id IS NOT NULL THEN CONCAT('/api/equipment/', le.id, '/qrcode')
  ELSE NULL
END AS equipmentQrcodeUrl
```

Add a concise comment explaining that this points to the existing QR generator rather than generating QR data in the panorama module.

- [ ] **Step 4: Run the backend test and verify GREEN**

Run `mvn.cmd -Dtest=MemberBExtensionServiceTest test`.

Expected: all member-B extension tests pass.

### Task 4: Add the QR dialog to the panorama card

**Files:**
- Modify: `frontend/src/types/api.ts`
- Modify: `frontend/src/views/PanoramaExplorer.vue`
- Modify: `frontend/src/views/PanoramaExplorer.test.ts`

- [ ] **Step 1: Write failing panorama interaction tests**

Extend the mocked hotspot with:

```ts
equipmentQrcodeUrl: '/api/equipment/25/qrcode',
```

Mock `equipmentApi.generateQRCode`, then test:

```ts
expect(wrapper.get('[data-test="hotspot-qrcode-button"]').exists()).toBe(true)
await wrapper.get('[data-test="hotspot-qrcode-button"]').trigger('click')
await flushPromises()
expect(apiMocks.generateQRCode).toHaveBeenCalledWith(25)
expect(wrapper.get('[data-test="hotspot-qrcode-dialog"]').exists()).toBe(true)
expect(wrapper.get('[data-test="hotspot-qrcode-image"]').attributes('src')).toBe('blob:panorama-qrcode')
```

Add a second test whose hotspot has no equipment association and assert the button does not exist.

- [ ] **Step 2: Run the frontend test and verify RED**

Run `npm.cmd test -- --run src/views/PanoramaExplorer.test.ts` from `frontend`.

Expected: button selector is absent and the test fails for the missing feature.

- [ ] **Step 3: Extend the hotspot type**

```ts
equipmentQrcodeUrl?: string
```

- [ ] **Step 4: Implement dialog state using the existing API**

Import `equipmentApi`, add `qrcodeVisible`, `qrcodeLoading`, and `qrcodeImageUrl` refs, then implement:

```ts
function releaseQrcodeImage() {
  if (qrcodeImageUrl.value) URL.revokeObjectURL(qrcodeImageUrl.value)
  qrcodeImageUrl.value = ''
}

async function openEquipmentQrcode() {
  if (!selectedHotspot.value?.targetId || !selectedHotspot.value.equipmentQrcodeUrl) return
  releaseQrcodeImage()
  qrcodeVisible.value = true
  qrcodeLoading.value = true
  try {
    qrcodeImageUrl.value = await equipmentApi.generateQRCode(selectedHotspot.value.targetId)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '设备二维码加载失败')
  } finally {
    qrcodeLoading.value = false
  }
}
```

Call `releaseQrcodeImage()` from `onBeforeUnmount` and before replacing an image.

- [ ] **Step 5: Add the card button and Element Plus dialog**

Add a button gated by `targetId` and `equipmentQrcodeUrl`, and a dialog containing device name, asset number, loading state, empty state, and QR image with the test selectors defined above.

- [ ] **Step 6: Run the panorama tests and verify GREEN**

Run `npm.cmd test -- --run src/views/PanoramaExplorer.test.ts`.

Expected: dynamic model, camera focus, QR dialog, no-association, and cleanup tests all pass.

### Task 5: Verify the original QR and borrow flows

**Files:**
- Verify: `backend/src/main/java/com/hd/lab/business/service/BusinessService.java`
- Verify: `frontend/src/views/BusinessListView.vue`
- Verify: `frontend/src/views/EquipmentScanView.vue`

- [ ] **Step 1: Run backend regression tests**

Run from `backend`:

```powershell
mvn.cmd test
```

Expected: hotspot response and all existing backend QR/borrow tests pass.

- [ ] **Step 2: Run targeted frontend regression tests**

Run from `frontend`:

```powershell
npm.cmd test -- --run src/views/PanoramaExplorer.test.ts src/views/BusinessListView.test.ts src/api/client.test.ts
```

Expected: panorama QR, existing equipment QR dialog, API calls, and borrow submission tests pass. The scan landing page is covered by the browser smoke test in Step 4 because this repository has no existing `EquipmentScanView` component test.

- [ ] **Step 3: Run builds and residue checks**

```powershell
rg -n "<<<<<<<|=======|>>>>>>>" frontend/src backend/src
cd backend
mvn.cmd test
cd ..\frontend
npm.cmd run build
```

Expected: no conflict markers, backend tests pass, and frontend build succeeds.

- [ ] **Step 4: Perform a real API/browser smoke test**

Use a hotspot-linked available device. Open `/extensions/panorama`, select its hotspot, open the QR dialog, verify `GET /api/equipment/{id}/qrcode` returns PNG, scan/open the encoded `/device/scan/{token}` URL, and confirm the existing borrow form submits through `POST /api/equipment/borrow` without changing its validation rules.

- [ ] **Step 5: Commit only scoped files**

```powershell
git add frontend/src/views/BusinessListView.vue backend/src/main/java/com/hd/lab/extensions/mapper/MemberBExtensionMapper.java backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java frontend/src/types/api.ts frontend/src/views/PanoramaExplorer.vue frontend/src/views/PanoramaExplorer.test.ts docs/superpowers/plans/2026-07-11-panorama-hotspot-equipment-qrcode.md
git commit -m "feat: add equipment qrcode to panorama hotspots"
```
