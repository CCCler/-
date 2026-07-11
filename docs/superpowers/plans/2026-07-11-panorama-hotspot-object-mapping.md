# Panorama Hotspot Object Mapping Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist eight confirmed GLB Object names on existing scene-2 panorama hotspots without creating records or changing unrelated hotspot data.

**Architecture:** Add an idempotent incremental SQL migration that updates by stable ID, scene ID, target ID, and active-row status. Append the same guarded mapping update to the panorama equipment seed migration so rerunning seed setup leaves the confirmed mappings in place.

**Tech Stack:** MySQL 8, handwritten SQL migrations, PowerShell verification.

---

### Task 1: Capture the failing precondition

- [ ] Query hotspot IDs 9, 10, 11, 12, 13, 14, 16, and 17 and verify their `object_name` values are not yet equal to the confirmed mapping.
- [ ] Snapshot all columns except `object_name` and `updated_at` for post-update comparison.

### Task 2: Add persistent mapping SQL

**Files:**
- Create: `database/migration/2026-07-11-panorama-hotspot-object-mappings.sql`
- Modify: `database/migration/2026-07-10-panorama-equipment-hotspots.sql`

- [ ] Add eight guarded `UPDATE panorama_hotspot SET object_name = ..., updated_at = NOW()` statements using exact `id`, `scene_id = 2`, `target_id`, and `deleted = 0` predicates.
- [ ] Append the same eight guarded updates to the existing panorama equipment seed migration so future seed reruns preserve mappings.
- [ ] Do not add updates for nonexistent hotspot 05 or 06.

### Task 3: Execute and verify

- [ ] Execute the new migration twice against local `lab_management`; expect both runs to succeed.
- [ ] Query the eight records and verify exact mappings: 9→`Object_130`, 10→`Object_156`, 11→`Object_639`, 12→`Object_597`, 13→`Object_555`, 14→`Object_429`, 16→`Object_4`, 17→`Object_106`.
- [ ] Compare the before/after snapshot and confirm no field except `object_name` and `updated_at` changed.
- [ ] Confirm no hotspot 05/06 records were created and the total hotspot row count is unchanged.
- [ ] Run `git diff --check` and confirm only SQL migration files and plan documentation changed.
