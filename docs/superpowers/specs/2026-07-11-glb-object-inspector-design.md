# GLB Object Inspector Design

## Goal

Add a developer-facing export tool to the 3D panorama page that identifies named model objects after the cached GLB has been cloned and the clone has been added to the rendered Three.js scene. The exported `glb_object_list.json` will support later manual mapping from panorama hotspots to GLB object names.

## Scan Target and Timing

The existing loader caches the original `gltf.scene` and `rebuildLabScene()` creates the displayed instance with `SkeletonUtils.clone(laboratory)`. Inspection must run against `laboratoryRoot`, not the cached original.

After `threeScene.add(laboratoryRoot)`, update the clone's world matrices and traverse that clone subtree. Starting at the clone root prevents the export from including the panorama page's ambient light, directional light, camera, or outer Three.js scene.

## Object Filtering

Include objects only when both conditions are true:

- The object is a Three.js `Mesh` or `Group`.
- `object.name.trim()` is not empty.

Exclude `Scene`, cameras, lights, unnamed transform nodes, and all other helper or non-model object types. Preserve `object.name` exactly in the exported `object_name` property; trimming is used only to decide whether the name is meaningful.

## Export Record

Each included object produces:

```json
{
  "object_name": "object_130",
  "type": "Mesh",
  "position": { "x": 0, "y": 0, "z": 0 },
  "boundingBox": { "x": 0, "y": 0, "z": 0 }
}
```

World position comes from `object.getWorldPosition()`. Bounding-box size comes from `new THREE.Box3().setFromObject(object).getSize()`, so parent transformations and descendant geometry are reflected. Numeric values remain JavaScript numbers without presentation strings.

## Components

Create a focused TypeScript utility module beside the panorama page. It accepts the final clone root and returns typed serializable records. This keeps traversal and geometry calculations independently testable.

`PanoramaExplorer.vue` stores the latest inspection result immediately after adding the clone. A visible `Export GLB Object JSON` button remains disabled until scan results exist. Clicking it serializes the records with indentation, creates a JSON `Blob`, and downloads `glb_object_list.json` through a temporary object URL. The URL and temporary anchor are cleaned up after the download is triggered.

The tool does not rely on console output and does not automatically download during page load, avoiding repeated downloads when the scene reloads.

## Error and Empty States

Clear prior scan results before rebuilding a scene. If GLB loading fails, the existing model error path remains responsible for user feedback and export stays disabled. If a valid GLB contains no named Mesh or Group objects, keep an empty result and disable export.

## Testing

Follow test-first development:

1. Add utility tests with a transformed hierarchy containing named Mesh and Group nodes plus excluded Scene, Camera, Light, and unnamed nodes.
2. Verify the tests fail because the inspector utility does not exist.
3. Implement traversal, world-position extraction, and bounding-box sizing.
4. Add a page test proving inspection receives the cloned object after it is added and that the export control becomes available.
5. Run focused tests, the complete frontend suite, and the production TypeScript build.

## Scope Boundaries

- Do not update or backfill any database record.
- Do not call a backend write API.
- Do not implement hotspot-to-object matching.
- Do not change camera position, camera target, controls, raycasting, or animation.
- Do not inspect only the cached original GLB scene.
