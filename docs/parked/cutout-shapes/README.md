# Parked: cut-out shapes (circle, hexagon, …)

Parked on 2026-11-27 by the user's decision (task #94). Illustration "shapes" now mean **aspect
ratios** (formats A–H in `docs/mockups/illustration-formats.html`); cut-out shapes are dropped for
now. Kept here in case we revisit them; the user thought they might suit **character portraits**.

## What was built (SagaLib 1.5 prototype, never checked in game)

- Shapes `rect`, `rounded`, `oval`, `circle`, `hexagon`, `octagon`, `diamond`, `arch`, as a key
  `shape` (+ `radius`) on a visual in `data/sagaforge/visuals/*.json`.
- `soft` edge (fades to transparent at the outline), `border` + `borderColor` following the outline,
  `tint`; worked on every shape and with every animation.
- Drawn without a stencil buffer: each shape is a convex polygon around the box centre, drawn as one
  textured `GL_TRIANGLE_FAN`; soft edges and borders are a `GL_TRIANGLE_STRIP` ring between the
  outline and an inset copy of it. Texture y runs bottom-up (vanilla's sheet maths).
- Copies of the code at the time: `Shapes.java.txt` (outlines, inset, cover/contain regions) and
  `VisualDraw.java.txt` (the GL drawing). Unit tests were in `test/.../PresentationTests.java`
  (`shapesStayInTheirBox`, `outlinesRunCounterClockwise`, `insetMovesEdgesEvenly`).
- Test content: EditorScratchpadMod's `edi15_visuals.json` (`edi15_circle`, `edi15_hexagon`,
  `edi15_diamond`, `edi15_arch`, `edi15_octagon`, `edi15_oval_soft`, `edi15_sheet_round`) and the
  lab's "Shapes" option (both deleted in task #96, when the demo replaced the lab).

## Notes for a revisit

- **Portraits**: vanilla portraits are 128×128; circle / hexagon / octagon / diamond fit without
  losing much. Upscaling past 128 looks soft. A border works on any shape; a soft edge plus a border
  looks odd (sharp ring round a fading picture), so pick one.
- Pair with an image reference `person:<id>` (the person's current portrait), planned for the
  formats build.
- Vanilla's own person panel can't be restyled; a cut-out portrait would show in SagaLib's own
  places (picture panel, inline in the text, cards, menus, a layer of a layered scene).
- Only convex shapes; stars or custom silhouettes would need triangulation or a mask image (a mask
  PNG multiplied in is the easier route).
- The `rounded` shape and `soft` edge survive as **frames** on the formats, so part of this code
  lives on there.
