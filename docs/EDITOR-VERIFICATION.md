# Editor verification checklist

Development policy: do not run APK builds or release workflows until the user authorizes them. The workflow is manual-only. This document records source coverage, not successful test execution.

## Source coverage
- StudioModel: 15 four-panel layouts (6 general, 9 diagonal), 16 standard frame shapes plus custom polygon, serializable project and layer properties.
- StudioRenderer: non-generative image composition, shape clipping, color matrix, typography, bubbles with tail side/lean, comic effects, background transforms, PNG canvas.
- StudioGeometry: vertex and edge geometry, neighboring edge alignment, polygon merge.
- StudioEditor: four creation modes, thumbnails, multiple photo import and empty-panel fill, replacement, native URI drop, drag and pinch, frame and edge controls, typography, decoration, backgrounds, layers, undo/redo, named project and template persistence, export button.
- StudioStorage: private original image copies, preview cache, separate export decoding.
- MainActivity: opens StudioEditor and retains release update check.

## Refinements added (source reviewed, not built)
- Pinch gestures: one undo snapshot on the first actual two-finger movement; subsequent scale, rotation and translation update the same transaction. Zoom and rotation are anchored to the fingers.
- Complex panels: Android Path intersection and union retain concave boundaries, disjoint contours and holes. Close, nearly parallel edges can be joined within the selected gap tolerance. Curves are serialized as polygons at approximately 0.65 output-pixel tolerance.
- Split panels retain the original photo mapping; merged panels retain the selected photo and its mapping. The photo-fit action can refill the merged frame. Undo restores the other panel and photo.
- Export: decode from the original based on output coverage, zoom and available heap; release each decoded source after compositing. Retry decoding with a smaller memory budget on allocation failure, and delete incomplete MediaStore output if export fails.
- Source checks: balanced delimiters across six Kotlin files, model serialization for compound contours and crop bounds, editor-to-geometry and editor-to-export links, 15 layout names and manual-only workflow verified. These are static checks, not compilation or runtime tests.

## Remaining verification and design limits
- Curved paths are approximated for vertex editing. The gap bridge intentionally only joins sufficiently close, overlapping, nearly parallel edges; otherwise a merged layer may contain separate contours.
- Merge uses the selected photo, not a blend of two distinct photos. The original of the other photo is retained in private storage and recoverable through undo.
- Font choices are Android system font families. Native photo drops depend on the sending app granting URI access.
- Very large images may still be downsampled when heap is limited. PNG pixel dimensions remain fixed at 1440 x 3120; visual quality and memory behavior need device tests.
- Release signing secrets and an actual update install remain unverified.
- No APK build or device test has been run for this expanded version, per user instruction.

## Device test cases (not executed)
1. Build only after authorization; install on Galaxy S24+.
2. Open each of 4 creation modes, each of 15 layouts and 16 shapes; verify distinct thumbnails and clipping.
3. Import 4 different original photos, fill panels, replace one, delete another, drag, pinch, rotate, adjust brightness, contrast and saturation; check one undo/redo per pinch, locked layers and unchanged originals.
4. Move/add/remove vertices; adjust edge angle, align neighbor gap; split circles, stars, hearts and concave polygons vertically, horizontally and diagonally; merge overlapping, adjacent and disjoint frames, confirm contours, image mapping and undo.
5. Add text, change every style and transform, switch writing direction; check Hangul, Japanese and multiline text.
6. Test all bubble shapes and tail sides, effects and decorations; verify layer order, lock, hide, duplicate and delete.
7. Change background color, gradient and image transforms; undo and redo edits.
8. Save named project, restart, reopen and compare; save and reuse image-free template.
9. Export PNG; check exact pixel size, image quality at high zoom, no selection outlines, missing-photo handling, repeated exports and large photos under constrained heap.
10. Publish signed APK only when signing secrets are securely registered; install newer version over previous release and check saved projects.

No compilation or device tests have been run for this expanded editor.
