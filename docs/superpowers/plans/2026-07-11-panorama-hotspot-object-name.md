# Panorama Hotspot Object Name Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Carry an optional Three.js GLB Object name from `panorama_hotspot.object_name` through hotspot creation, scene retrieval, and the frontend `PanoramaHotspot` type without changing camera behavior.

**Architecture:** Add one nullable database column through an idempotent incremental migration and the canonical initialization schema. Extend the existing request object and annotation-based MyBatis mapper so the current map-based scene response exposes `objectName`, then declare that property in the frontend API interface.

**Tech Stack:** MySQL 8, Java 17, Spring Boot 3, MyBatis, JUnit 5/Mockito/AssertJ, Vue 3, TypeScript, Vitest.

---

## File Map

- Create `database/migration/2026-07-11-panorama-hotspot-object-name.sql`: idempotently add the nullable database column.
- Modify `database/schema/init.sql`: include the column for clean database initialization.
- Modify `backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java`: prove request normalization passes `objectName` to persistence.
- Modify `backend/src/main/java/com/hd/lab/extensions/MemberBExtensionRequests.java`: model the nullable request field.
- Modify `backend/src/main/java/com/hd/lab/extensions/MemberBExtensionService.java`: retain the field while normalizing defaults.
- Modify `backend/src/main/java/com/hd/lab/extensions/mapper/MemberBExtensionMapper.java`: select and insert the database field.
- Modify `frontend/src/types/api.ts`: expose the optional camel-case response property.

### Task 1: Add a failing backend data-path test

**Files:**
- Modify: `backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java`
- Test: `backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java`

- [ ] **Step 1: Write the failing persistence test**

Add an `ArgumentCaptor`-based test that constructs a request with object name `FumeHood_01`, calls `createPanoramaHotspot`, and asserts the request passed to `mapper.insertPanoramaHotspot` retains that value:

```java
@Test
void createPanoramaHotspotPreservesThreeObjectName() {
    MemberBExtensionRequests.PanoramaHotspotRequest request =
        new MemberBExtensionRequests.PanoramaHotspotRequest(
            "fume hood", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            "equipment", 25L, "hood", "chemical-fume-hood", "{}", "FumeHood_01"
        );
    when(mapper.countPanoramaById(2L)).thenReturn(1L);

    service.createPanoramaHotspot(2L, request, 1L);

    ArgumentCaptor<MemberBExtensionRequests.PanoramaHotspotRequest> captor =
        ArgumentCaptor.forClass(MemberBExtensionRequests.PanoramaHotspotRequest.class);
    verify(mapper).insertPanoramaHotspot(eq(2L), captor.capture(), eq(1L));
    assertThat(captor.getValue().getObjectName()).isEqualTo("FumeHood_01");
}
```

Add static imports for `eq` and import `org.mockito.ArgumentCaptor`.

- [ ] **Step 2: Run the focused test and verify RED**

Run: `mvn -Dtest=MemberBExtensionServiceTest#createPanoramaHotspotPreservesThreeObjectName test` from `backend`.

Expected: compilation fails because the ten-argument constructor and `getObjectName()` do not exist yet.

### Task 2: Implement the backend field path

**Files:**
- Modify: `backend/src/main/java/com/hd/lab/extensions/MemberBExtensionRequests.java`
- Modify: `backend/src/main/java/com/hd/lab/extensions/MemberBExtensionService.java`
- Modify: `backend/src/main/java/com/hd/lab/extensions/mapper/MemberBExtensionMapper.java`
- Test: `backend/src/test/java/com/hd/lab/extensions/MemberBExtensionServiceTest.java`

- [ ] **Step 1: Extend the request model minimally**

Add:

```java
private String objectName;
```

Extend the full constructor with `String objectName`, assign it, and add:

```java
public String getObjectName() { return objectName; }
public void setObjectName(String objectName) { this.objectName = objectName; }
```

Update the shorter constructor delegation to pass a final `null`, and update existing full-constructor test calls to pass either the expected object name or `null`.

- [ ] **Step 2: Preserve the field during service normalization**

Append `request.getObjectName()` to the normalized `PanoramaHotspotRequest` construction in `createPanoramaHotspot`.

- [ ] **Step 3: Select and insert the database column**

In `selectHotspotsBySceneId`, add:

```sql
ph.object_name AS objectName,
```

after `ph.model_type AS modelType`.

In `insertPanoramaHotspot`, include `object_name` after `model_type` and bind `#{request.objectName}` in the corresponding value position.

- [ ] **Step 4: Run the focused test and verify GREEN**

Run: `mvn -Dtest=MemberBExtensionServiceTest#createPanoramaHotspotPreservesThreeObjectName test` from `backend`.

Expected: one test passes with no failures.

- [ ] **Step 5: Run the complete extension service test**

Run: `mvn -Dtest=MemberBExtensionServiceTest test` from `backend`.

Expected: all tests in the class pass.

### Task 3: Add the database schema and migration

**Files:**
- Create: `database/migration/2026-07-11-panorama-hotspot-object-name.sql`
- Modify: `database/schema/init.sql`

- [ ] **Step 1: Add the canonical schema column**

In `database/schema/init.sql`, add after `model_type`:

```sql
object_name VARCHAR(255) NULL COMMENT 'GLB模型中的Three.js Object名称',
```

Keep `position_json` after it so related GLB metadata stays grouped.

- [ ] **Step 2: Create an idempotent incremental migration**

Create the migration with an `INFORMATION_SCHEMA.COLUMNS` guard and prepared `ALTER TABLE` statement:

```sql
SET @object_name_exists = (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'panorama_hotspot'
    AND COLUMN_NAME = 'object_name'
);
SET @object_name_sql = IF(
  @object_name_exists = 0,
  'ALTER TABLE panorama_hotspot ADD COLUMN object_name VARCHAR(255) NULL COMMENT ''GLB模型中的Three.js Object名称'' AFTER model_type',
  'SELECT 1'
);
PREPARE object_name_stmt FROM @object_name_sql;
EXECUTE object_name_stmt;
DEALLOCATE PREPARE object_name_stmt;
```

- [ ] **Step 3: Execute the migration twice**

Run twice from the repository root:

`mysql -h localhost -u root -p12341234 lab_management -e "source database/migration/2026-07-11-panorama-hotspot-object-name.sql"`

Expected: both executions exit successfully, proving idempotency.

- [ ] **Step 4: Verify the live column definition**

Run:

`mysql -h localhost -u root -p12341234 lab_management -e "SELECT COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA='lab_management' AND TABLE_NAME='panorama_hotspot' AND COLUMN_NAME='object_name';"`

Expected: `object_name`, `varchar(255)`, `YES`, `NULL`.

### Task 4: Extend the frontend API type

**Files:**
- Modify: `frontend/src/types/api.ts`

- [ ] **Step 1: Declare the optional response property**

Add after `modelType?: string`:

```typescript
objectName?: string
```

- [ ] **Step 2: Run frontend type and build verification**

Run: `npm run build` from `frontend`.

Expected: `vue-tsc --noEmit` and the Vite production build both succeed.

### Task 5: Run regressions and enforce scope

**Files:**
- Verify only; do not modify `frontend/src/views/PanoramaExplorer.vue` for this feature.

- [ ] **Step 1: Run backend regression tests**

Run: `mvn test` from `backend`.

Expected: all backend tests pass.

- [ ] **Step 2: Run frontend tests**

Run: `npm test -- --run` from `frontend`.

Expected: all frontend Vitest tests pass. If pre-existing user changes cause an unrelated failure, report the exact failing test without overwriting those changes.

- [ ] **Step 3: Inspect the final diff and scope**

Run:

`git diff --check`

`git diff -- database backend/src/main/java/com/hd/lab/extensions backend/src/test/java/com/hd/lab/extensions frontend/src/types/api.ts`

Expected: no whitespace errors; feature changes are limited to the migration, canonical schema, backend hotspot request/service/mapper/test, and frontend type. No camera or Three.js movement logic is added.
