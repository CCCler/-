# Panorama Hotspot Object Name Design

## Goal

Extend the panorama hotspot data path with an optional `objectName` value that stores the exact Three.js Object name from the scene GLB. This change supplies data for future equipment auto-location but does not implement camera movement or object focusing.

## Database

Add `object_name VARCHAR(255) NULL` to `panorama_hotspot`. Existing hotspot rows remain valid because the field is nullable.

Create a new idempotent migration under `database/migration` so an existing database can be upgraded safely. Also update `database/schema/init.sql` so a newly initialized database contains the same column.

The migration must check `INFORMATION_SCHEMA.COLUMNS` before running `ALTER TABLE`, matching the repository's existing handwritten SQL migration convention.

## Backend Data Path

`MemberBExtensionRequests.PanoramaHotspotRequest` gains a nullable `String objectName` property with matching constructor support, getter, and setter.

`MemberBExtensionMapper` writes `object_name` when a hotspot is created and selects it as `objectName` when scene hotspots are loaded. Because the scene endpoint returns mapper result maps directly, `/api/panoramas/{id}/scene` will expose `objectName` without introducing another response model.

The existing create-hotspot endpoint keeps its current compact creation response. It accepts and persists `objectName`, while retrieval through the scene endpoint verifies the returned data path.

## Frontend Data Path

Add `objectName?: string` to the `PanoramaHotspot` TypeScript interface. No component consumes the field in this change.

Do not modify Three.js scene traversal, raycasting, selection, object lookup, camera position, camera target, or animation behavior.

## Validation

Follow test-first development for backend behavior:

1. Extend the hotspot request/service test to require preservation of `objectName` through request normalization and mapper insertion.
2. Confirm the focused backend test fails before production changes.
3. Implement the backend field path and confirm the test passes.

Then validate the complete change by running the relevant backend tests, frontend type checking/tests, executing the new migration against the local `lab_management` database, and querying `INFORMATION_SCHEMA.COLUMNS` to confirm the nullable `varchar(255)` column.

## Scope Boundaries

- No camera movement or animation logic.
- No automatic Three.js Object lookup.
- No hotspot UI behavior changes.
- No backfill of `object_name` values for existing records unless separately requested.
- Preserve unrelated uncommitted workspace changes.
