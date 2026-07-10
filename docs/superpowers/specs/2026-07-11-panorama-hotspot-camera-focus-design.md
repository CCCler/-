# Panorama Hotspot Camera Focus Design

## Goal

When the selected equipment hotspot changes, smoothly focus the panorama camera on the corresponding Object3D in the loaded GLB. Resolve the target by `objectName`, derive framing from real world bounds, and fall back to `positionJson` when the named object cannot be found.

## Existing Constraints

`PanoramaExplorer.vue` currently uses custom yaw, pitch, and distance state. Its render loop recalculates `camera.position` every frame and always calls `lookAt(0, 0.7, 0)`. There is no OrbitControls instance and no tween library. Direct camera animation would therefore be overwritten immediately.

The GLB loader caches the parsed source scene, while `rebuildLabScene()` clones that source and adds the clone to `threeScene`. Object lookup must use `threeScene.getObjectByName()` after the clone is attached.

## Camera Controls

Replace the custom pointer-drag, wheel, yaw, pitch, distance, and fixed `lookAt` implementation with Three.js OrbitControls. Configure damping, sensible minimum and maximum distances, and the existing polar-angle range. The animation loop calls `controls.update()` before rendering.

The initial camera position remains visually equivalent to the existing overview, and `controls.target` starts at the existing room target `(0, 0.7, 0)`. OrbitControls preserves manual rotate and zoom behavior while providing the mutable target required for focus animation.

## Named Object Focus

When a hotspot is selected and the GLB clone is available:

1. Read `hotspot.objectName`.
2. Call `threeScene.getObjectByName(objectName)`.
3. Build `new THREE.Box3().setFromObject(object)`.
4. Read the box center and size in world coordinates.
5. Compute a required viewing distance from the largest relevant size dimension and the perspective camera's vertical and horizontal FOV. Apply framing padding rather than a fixed device distance.

The camera approach direction is based on the horizontal vector from the device center toward the camera's current position. This keeps the device on the user's current viewing side. If that horizontal vector is degenerate, use the camera's current world direction reversed as the fallback direction. Add a height component proportional to object height so the camera finishes slightly above the center.

## Animation

Add GSAP as a frontend dependency. Animate `camera.position` and `controls.target` concurrently for approximately two seconds with an ease-in-out curve. Kill any prior focus timeline before starting a new one so rapid hotspot switching always converges on the latest selection.

OrbitControls `start` events kill the active focus animation, giving manual input immediate priority. On completion, copy the exact object center into `controls.target` and update controls so the device remains the current orbit target.

## Selection Timing

Do not focus merely because the scene API selected its initial first hotspot before the GLB exists. After `rebuildLabScene()` adds the clone, focus the current hotspot once. Later selector changes call the same focus function immediately.

Canvas raycasting continues to update the selected hotspot and must route through the same selection function so a future clickable GLB object can use identical focusing behavior.

## positionJson Fallback

If `objectName` is absent, lookup fails, or the named object's bounds are empty, parse `positionJson`. Accept finite numeric `x`, `y`, and `z` values as the fallback target center.

Because fallback data has no object dimensions, preserve the camera's current target-to-camera direction and distance while translating both camera and target to the fallback center. This avoids hard-coded fallback coordinates or distance. Invalid or incomplete JSON produces no camera movement and does not break hotspot card selection.

Keep the existing database field and API property unchanged.

## Highlighting

Do not add highlighting in this phase. GLB materials may be shared across cloned meshes, and safe highlighting requires a separate material ownership/restoration design.

## Testing

Follow test-first development:

- Unit-test target framing calculations using transformed Object3D bounds and camera FOV.
- Unit-test valid, missing, and invalid `positionJson` fallback handling.
- Component-test `scene.getObjectByName(objectName)` lookup after clone attachment.
- Component-test hotspot switching starts coordinated camera and controls-target animation.
- Component-test missing objects use `positionJson` and invalid fallback data does not throw.
- Run the complete frontend test suite and production build.

## Scope Boundaries

- Do not modify database data or migrations.
- Do not remove or rewrite `position_json` data.
- Do not use cached source GLB objects for lookup.
- Do not hard-code per-device coordinates or camera positions.
- Do not add material highlighting.
