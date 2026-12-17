# Editor verification checklist

Development policy: do not run APK builds or release workflows until the user authorizes them. The workflow is manual-only. This document records source coverage, not successful test execution.

## Source coverage
- StudioModel: 15 four-panel layouts (6 general, 9 diagonal), 16 standard frame shapes plus custom polygon, serializable project and layer properties.
- StudioRenderer: non-generative image composition, shape clipping, color matrix, typography, bubbles with tail side/lean, comic effects, background transforms, PNG canvas.
- StudioGeometry: vertex and edge geometry, neighboring edge alignment, polygon merge.
- StudioEditor: four creation modes, thumbnails, multiple photo import and empty-panel fill, replacement, native URI drop, drag and pinch, frame and edge controls, typography, decoration, backgrounds, layers, undo/redo, named project and template persistence, export button.
- StudioStorage: private original image copies, preview cache, separate export decoding.
- MainActivity: opens StudioEditor and retains release update check.

## Known design limits and pending work
- Export is 1440 x 3120 by design. Large source images may be downsampled according to available heap. Confirm no visible quality loss in typical use.
- Splits approximate curved frame boundaries with sampled polygons. For concave shapes, review disconnected results. Merge uses a convex enclosure and retains the selected photo; the other photo remains in local storage and the undo history.
- Sliders and single-finger drags group history. Pinch currently records successive changes; improve gesture-level history.
- Font choices are Android system font families, not bundled font files.
- Native photo drops rely on URI grants from the sending application.
- Release signing secrets and an actual update install remain unverified.

## Device test cases (not executed)
1. Build only after authorization; install on Galaxy S24+.
2. Open each of 4 creation modes, each of 15 layouts and 16 shapes; verify distinct thumbnails and clipping.
3. Import 4 different original photos, fill panels, replace one, delete another, drag, pinch, rotate, adjust brightness, contrast and saturation; verify original files unchanged.
4. Move/add/remove vertices; adjust edge angle, align neighbor gap, split and merge; inspect all corner cases.
5. Add text, change every style and transform, switch writing direction; check Hangul, Japanese and multiline text.
6. Test all bubble shapes and tail sides, effects and decorations; verify layer order, lock, hide, duplicate and delete.
7. Change background color, gradient and image transforms; undo and redo edits.
8. Save named project, restart, reopen and compare; save and reuse image-free template.
9. Export PNG; check exact pixel size, image quality, no selection outlines, and error handling for missing photos.
10. Publish signed APK only when signing secrets are securely registered; install newer version over previous release and check saved projects.

No compilation or device tests have been run for this expanded editor.
