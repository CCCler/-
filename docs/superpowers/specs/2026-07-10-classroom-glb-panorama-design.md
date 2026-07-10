# Classroom GLB Panorama Design

## Goal

Render a simple interactive classroom panorama using the three GLB assets already supplied in `models/`:

- `classroom.glb` is the complete classroom environment.
- `Microscope.glb` is loaded once and cloned onto two front desks.
- `Blocks Lab Equipment.glb` is loaded once and cloned onto two rear desks.

Users rotate the camera by dragging, zoom with the wheel, and click an equipment model to open its information card.

## Scene Layout

The camera starts at the classroom entrance and looks toward the lectern. The existing four desks are used as anchors:

| Desk | Equipment record | GLB asset | Placement |
| --- | --- | --- | --- |
| Front left | Microscope 01 | `Microscope.glb` | Desktop |
| Front right | Microscope 02 | `Microscope.glb` | Desktop |
| Rear left | Chemical equipment 01 | `Blocks Lab Equipment.glb` | Desktop |
| Rear right | Chemical equipment 02 | `Blocks Lab Equipment.glb` | Desktop |

Coordinates, rotations, and scale remain in `panorama_hotspot.position_json`. The frontend uses those values after the classroom asset has loaded. A model asset key stored in `model_type` selects the GLB URL.

## Frontend Design

`PanoramaExplorer.vue` will replace the procedural floor, walls, bench, and primitive equipment with `GLTFLoader` models. It will:

1. Load `classroom.glb` from a public static model path.
2. Load each reusable device GLB once, then clone it for its two hotspot records.
3. Assign hotspot metadata to every interactive cloned root and raycast recursively so child meshes remain clickable.
4. Keep the existing scene selector, drag-to-orbit, wheel zoom, hotspot list, and information card.
5. Report model loading failures in the page instead of silently showing an incomplete scene.

The model files will be served from `frontend/public/models/`; the repository's source `models/` directory remains the supplied-asset source.

## Database Design

No changes will remain in `database/schema/init.sql` or `database/seed/demo-data.sql`.

A new standalone SQL script will create the Member B extension tables if absent, add the 3D fields required by `panorama_hotspot`, and insert only missing demo records. It includes the research activity, research output, visit log, panorama scene, and four equipment hotspot records needed by the implemented Member B APIs.

The script is safe for an existing development database: it uses conditional table creation and `INSERT ... SELECT ... WHERE NOT EXISTS` for demo records. It does not overwrite user data.

## Verification

- A new frontend test first verifies GLTF loader mapping for the classroom and the two device asset types, including four individual hotspot placements.
- Existing panorama component tests verify the scene list, scene detail, and information-card workflow.
- The frontend production build passes.
- The backend Member B extension test suite passes.
- The independent SQL script runs successfully against the local development database and `/api/panoramas/{id}/scene` returns four device hotspots.
