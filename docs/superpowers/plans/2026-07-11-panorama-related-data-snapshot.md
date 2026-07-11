# Panorama Related Data Snapshot Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Create a standalone MySQL migration that replaces both panorama scenes and only their related rooms, equipment, and hotspots with the current database snapshot.

**Architecture:** Read schemas and rows directly from `lab_management`, derive the equipment scope from hotspot `target_id` references, and write a data-only transaction with dependency-ordered scoped deletes followed by complete inserts. Validate it in an isolated temporary database containing sentinels that must survive, then compare the migrated scope with the source database.

**Tech Stack:** MySQL 8, PowerShell, SQL, `mysql.exe`, `mysqldump.exe`

---

### Task 1: Capture the exact source scope

**Files:**
- Read: `backend/src/main/resources/application.yml`
- Read: `database/schema/init.sql`
- Generate: temporary query output outside the repository

- [ ] **Step 1: Re-read all four live table definitions**

Run:

```powershell
& 'C:\AppServ\MySQL\bin\mysql.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 -D lab_management -e "SHOW CREATE TABLE lab_room\G; SHOW CREATE TABLE lab_equipment\G; SHOW CREATE TABLE panorama_scene\G; SHOW CREATE TABLE panorama_hotspot\G"
```

Expected: definitions for all four tables, including every current QR field on `lab_equipment` and `object_name` on `panorama_hotspot`.

- [ ] **Step 2: Resolve the exact related IDs from live relationships**

Run:

```sql
SELECT GROUP_CONCAT(DISTINCT ps.id ORDER BY ps.id) AS scene_ids,
       GROUP_CONCAT(DISTINCT ps.room_id ORDER BY ps.room_id) AS room_ids,
       GROUP_CONCAT(DISTINCT ph.target_id ORDER BY ph.target_id) AS equipment_ids
FROM panorama_scene ps
LEFT JOIN panorama_hotspot ph
  ON ph.scene_id = ps.id
 AND ph.target_type = 'equipment'
 AND ph.target_id IS NOT NULL
WHERE ps.id IN (1, 2);
```

Expected: `scene_ids=1,2`, `room_ids=1,3`, and the complete equipment ID list referenced by the 17 hotspots.

- [ ] **Step 3: Export deterministic source snapshots for comparison**

Run four ordered `SELECT *` statements for rooms `1,3`, resolved equipment IDs, scenes `1,2`, and hotspots whose `scene_id IN (1,2)`, using `--batch --raw --skip-column-names`. Save the outputs under `$env:TEMP\panorama-source-snapshot`.

Expected counts: 2 rooms, 17 referenced equipment records, 2 scenes, and 17 hotspots.

### Task 2: Write the scoped replacement migration

**Files:**
- Create: `database/migration/2026-07-11-panorama-related-data-snapshot.sql`

- [ ] **Step 1: Add transaction and scoped delete guards**

Start the migration with this dependency order:

```sql
SET NAMES utf8mb4;
START TRANSACTION;

DELETE FROM panorama_hotspot
WHERE scene_id IN (1, 2);

DELETE FROM panorama_scene
WHERE (id = 1 AND room_id = 3)
   OR (id = 2 AND room_id = 1);

DELETE FROM lab_equipment
WHERE id IN (
  SELECT equipment_id
  FROM (
    SELECT 1 AS equipment_id
    UNION ALL SELECT 25
    UNION ALL SELECT 26
    UNION ALL SELECT 27
    UNION ALL SELECT 28
    UNION ALL SELECT 29
    UNION ALL SELECT 30
    UNION ALL SELECT 31
    UNION ALL SELECT 32
    UNION ALL SELECT 33
    UNION ALL SELECT 34
    UNION ALL SELECT 35
    UNION ALL SELECT 36
    UNION ALL SELECT 37
    UNION ALL SELECT 38
    UNION ALL SELECT 39
    UNION ALL SELECT 40
  ) AS panorama_equipment
);

DELETE FROM lab_room
WHERE (id = 1 AND room_code = 'LAB-A301')
   OR (id = 3 AND room_code = 'LAB-C201');
```

Before retaining this block, verify the live `room_code` and resolved equipment ID list; the checked-in SQL must contain the verified current values.

- [ ] **Step 2: Insert complete current room rows**

Generate exact complete inserts for the two current room rows with:

```powershell
& 'C:\AppServ\MySQL\bin\mysqldump.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 --no-create-info --skip-triggers --compact --complete-insert --skip-extended-insert --where="id IN (1,3)" lab_management lab_room
```

Copy the two emitted `INSERT INTO lab_room (...) VALUES (...)` statements after the delete block. Preserve every emitted column and literal value.

- [ ] **Step 3: Insert complete current equipment rows**

Generate the 17 complete equipment inserts with:

```powershell
& 'C:\AppServ\MySQL\bin\mysqldump.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 --no-create-info --skip-triggers --compact --complete-insert --skip-extended-insert --where="id IN (1,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40)" lab_management lab_equipment
```

Copy every emitted insert after the room inserts, including `qr_token`, `qrcode_url`, `qr_image`, and `image_file_id`.

- [ ] **Step 4: Insert complete current scene and hotspot rows**

Generate complete inserts with these commands and append them in scene-then-hotspot order:

```powershell
& 'C:\AppServ\MySQL\bin\mysqldump.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 --no-create-info --skip-triggers --compact --complete-insert --skip-extended-insert --where="id IN (1,2)" lab_management panorama_scene
& 'C:\AppServ\MySQL\bin\mysqldump.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 --no-create-info --skip-triggers --compact --complete-insert --skip-extended-insert --where="scene_id IN (1,2)" lab_management panorama_hotspot
```

Preserve literal `resource_url`, detailed descriptions, `position_json`, and every current `object_name` value.

- [ ] **Step 5: Add executable integrity assertions and commit**

Before `COMMIT`, create a temporary table with a `CHECK (ok = 1)` constraint. Insert each count and relationship condition as a Boolean row so any false assertion aborts the client while the transaction remains uncommitted:

```sql
CREATE TEMPORARY TABLE panorama_snapshot_assertion (
  ok TINYINT NOT NULL CHECK (ok = 1)
);
INSERT INTO panorama_snapshot_assertion VALUES
((SELECT COUNT(*) = 2 FROM lab_room WHERE id IN (1,3))),
((SELECT COUNT(*) = 17 FROM lab_equipment WHERE id IN (1,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40))),
((SELECT COUNT(*) = 2 FROM panorama_scene WHERE id IN (1,2))),
((SELECT COUNT(*) = 17 FROM panorama_hotspot WHERE scene_id IN (1,2))),
((SELECT COUNT(*) = 0
  FROM panorama_hotspot ph
  LEFT JOIN lab_equipment le ON le.id = ph.target_id
  WHERE ph.scene_id IN (1,2)
    AND ph.target_type = 'equipment'
    AND le.id IS NULL));
DROP TEMPORARY TABLE panorama_snapshot_assertion;
COMMIT;
```

Run `git diff --check`, then commit the migration and plan together after validation.

### Task 3: Prove scope safety in a temporary database

**Files:**
- Test: `database/migration/2026-07-11-panorama-related-data-snapshot.sql`

- [ ] **Step 1: Create an isolated schema-only database**

Run:

```powershell
& 'C:\AppServ\MySQL\bin\mysql.exe' -h localhost -P 3306 -u root -p12341234 -e "DROP DATABASE IF EXISTS lab_management_panorama_snapshot_test; CREATE DATABASE lab_management_panorama_snapshot_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
& 'C:\AppServ\MySQL\bin\mysqldump.exe' -h localhost -P 3306 -u root -p12341234 --no-data lab_management lab_room lab_equipment panorama_scene panorama_hotspot | & 'C:\AppServ\MySQL\bin\mysql.exe' -h localhost -P 3306 -u root -p12341234 lab_management_panorama_snapshot_test
```

Expected: four empty tables with the current schema.

- [ ] **Step 2: Insert non-panorama sentinels**

Insert room ID `9001` with room code `SNAPSHOT-SENTINEL` and equipment ID `9001` with asset number `SNAPSHOT-SENTINEL-EQ`, linked to that room.

- [ ] **Step 3: Execute the migration twice**

Run twice:

```powershell
& 'C:\AppServ\MySQL\bin\mysql.exe' -h localhost -P 3306 -u root -p12341234 --default-character-set=utf8mb4 lab_management_panorama_snapshot_test -e "source database/migration/2026-07-11-panorama-related-data-snapshot.sql"
```

Expected: both runs succeed, demonstrating repeatable scoped replacement.

- [ ] **Step 4: Verify counts, references, mappings, and sentinels**

Query the two rooms, 17 scoped equipment rows, two scenes, and 17 hotspots. Verify zero missing scene-room references, zero missing equipment targets, all expected `object_name` mappings, and exactly one sentinel room/equipment row still present.

### Task 4: Compare source and migrated snapshots

**Files:**
- Verify: `database/migration/2026-07-11-panorama-related-data-snapshot.sql`

- [ ] **Step 1: Export target rows in the same deterministic order**

Use the same four `SELECT * ... ORDER BY id` commands from Task 1 against `lab_management_panorama_snapshot_test`.

- [ ] **Step 2: Compare normalized outputs**

Compare source and target UTF-8 files with `Compare-Object`. Expected: no differences across all columns of all scoped rows.

- [ ] **Step 3: Remove the temporary validation database**

```powershell
& 'C:\AppServ\MySQL\bin\mysql.exe' -h localhost -P 3306 -u root -p12341234 -e "DROP DATABASE lab_management_panorama_snapshot_test;"
```

- [ ] **Step 4: Review and commit only intended files**

Run `git status --short` and stage only:

```powershell
git add docs/superpowers/plans/2026-07-11-panorama-related-data-snapshot.md database/migration/2026-07-11-panorama-related-data-snapshot.sql
git commit -m "data: snapshot panorama related records"
```
