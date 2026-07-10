# Panorama Hotspot Object Mapping Design

## Goal

Persist the confirmed GLB Object names for existing panorama equipment hotspots so later automatic positioning logic can locate the corresponding Three.js objects.

## Update Scope

Update exactly these existing `panorama_hotspot` records:

| Hotspot ID | Existing name | Target ID | Object name |
|---:|---|---:|---|
| 9 | 化学通风柜01 | 25 | `object_130` |
| 10 | 化学通风柜02 | 26 | `object_156` |
| 11 | 万向排风罩01 | 27 | `object_639` |
| 12 | 万向排风罩02 | 28 | `object_597` |
| 13 | 万向排风罩03 | 29 | `object_555` |
| 14 | 万象排风罩04 | 30 | `object_429` |
| 16 | 实验室排风扇 | 32 | `object_4` |
| 17 | 实验室排风主管道 | 33 | `object_106` |

Record 14 is intentionally treated as the supplied 万向排风罩04 mapping despite the existing 万象排风罩04 spelling. This change does not rename it.

No database records currently exist for 万向排风罩05 or 万向排风罩06. Do not create them and do not assign their supplied Object names in this change.

## Persistence

Create an idempotent incremental SQL migration. Update by the stable combination of hotspot ID, scene ID 2, target ID, and `deleted = 0`, avoiding accidental updates to similarly named hotspots. Set `updated_at = NOW()` while leaving all other fields unchanged.

Also update the existing panorama equipment seed/upsert migration so future executions preserve the same eight `object_name` mappings. The seed SQL must include `object_name` in its insert and duplicate-key update clauses.

Execute the new migration against the local `lab_management` database and query all eight IDs to verify exact values. Re-run the migration to prove idempotency.

## Scope Boundaries

- Do not create hotspot records 05 or 06.
- Do not rename 万象排风罩04.
- Do not modify coordinates, descriptions, target IDs, model types, or position JSON.
- Do not implement camera movement or automatic positioning logic.
- Do not change frontend or backend code.
