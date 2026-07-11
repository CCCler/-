# GLB Object Inspector Design

## Goal

Add a developer-only local export script that identifies named model objects from the panorama GLB and writes `frontend/public/models/glb_object_list.json`. The generated file will support later manual mapping from panorama hotspots to GLB object names, but no inspector control or export behavior is exposed to application users.

## Scan Target and Timing

The script reads `frontend/public/models/lab.glb` from disk and parses it with Three.js `GLTFLoader`. To reproduce the page's relevant object lifecycle, it clones the parsed scene with `SkeletonUtils.clone`, adds that clone to a new Three.js `Scene`, updates world matrices, and inspects the final clone rather than the parsed source scene.

Starting traversal at the clone root prevents the export from including the script's outer Scene or any non-model page objects.

## Object Filtering

Include objects only when both conditions are true:

- The object is a Three.js `Mesh` or `Group`.
- `object.name.trim()` is not empty.

Exclude `Scene`, cameras, lights, unnamed transform nodes, and all other helper or non-model object types. Preserve `object.name` exactly in the exported `object_name` property; trimming is used only to decide whether the name is meaningful.

## Export Record

Each included object produces:

```json
{
  "object_name": "Object_130",
  "type": "Mesh",
  "position": { "x": 0, "y": 0, "z": 0 },
  "boundingBox": { "x": 0, "y": 0, "z": 0 }
}
```

World position comes from `object.getWorldPosition()`. Bounding-box size comes from `new THREE.Box3().setFromObject(object).getSize()`, so parent transformations and descendant geometry are reflected. Numeric values remain JavaScript numbers without presentation strings.

## Components

Create a Node-compatible development script under `frontend/scripts`. It owns GLB file parsing, cloning, inspection, serialization, and file writing. Add an npm script so the export can be regenerated explicitly from the frontend directory.

Running the command writes formatted JSON directly to `frontend/public/models/glb_object_list.json`. It replaces the previous generated file atomically enough for local development by completing parsing and inspection before writing the final JSON content.

Remove the inspector import, scan state, Blob download function, and export button from `PanoramaExplorer.vue`. The normal page continues loading and rendering the GLB without developer-only UI.

## Error and Empty States

If the GLB cannot be read or parsed, the command exits unsuccessfully and does not modify database data. A valid GLB with no named Mesh or Group objects produces an empty JSON array.

## Testing

Follow test-first development:

1. Retain the traversal test with a transformed hierarchy containing named Mesh and Group nodes plus excluded Scene, Camera, Light, and unnamed nodes.
2. Add a script-level test or command verification that parses the real `lab.glb`, clones it, and writes the expected JSON file.
3. Run the export command and validate that every record has the required name, type, position, and bounding-box structure.
4. Run the complete frontend suite and production TypeScript build after removing the page integration.

## Scope Boundaries

- Do not update or backfill any database record.
- Do not call a backend write API.
- Do not implement hotspot-to-object matching.
- Do not change camera position, camera target, controls, raycasting, or animation.
- Do not expose GLB inspection or export controls in the user interface.
- Do not inspect only the parsed original GLB scene; inspect the clone after it has been added to a Scene.
