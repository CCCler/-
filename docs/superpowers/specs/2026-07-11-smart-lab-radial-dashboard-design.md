# Smart Lab Radial Dashboard Design

## Goal

Replace the current dashboard composition with a Vue 3 adaptation of the Radial Orbital Timeline component. The adapted component represents a smart laboratory operations center rather than a chronological timeline.

The orbital layout, automatic rotation, orbit effects, node pulse feedback, relationship lines, and click-to-expand interaction remain behaviorally equivalent to the source component. Only the data model's domain meaning and the displayed content change.

## Technical Direction

The frontend remains Vue 3, TypeScript, Vite, and Element Plus. Do not introduce React, shadcn, or Tailwind solely for this component. The component belongs in the project's established component directory:

- `frontend/src/components/RadialOrbitalTimeline.vue`

The route-level integration remains in:

- `frontend/src/views/DashboardView.vue`

The public 21st.dev Radial Orbital Timeline component is the behavioral reference for the Vue adaptation. React state, refs, effects, and event handlers are translated to Vue composition API equivalents without redesigning the orbital experience.

## Component Contract

`RadialOrbitalTimeline.vue` accepts a typed `items` prop. Each item contains:

- `id`: stable numeric identity.
- `title`: Chinese operational-domain title.
- `category`: English category label.
- `content`: multiline operational details.
- `icon`: an Element Plus icon component.
- `relatedIds`: nodes connected by relationship lines.
- `status`: `completed`, `in-progress`, or `pending`.
- `energy`: numeric health or readiness percentage from 0 to 100.

Chronological fields and timeline-specific labels are not displayed. Status and energy continue to drive the existing visual states and detail presentation.

## Dashboard Data

The dashboard supplies exactly five nodes:

1. Environment sensing: temperature 23.5 C, humidity 46%, VOC 0.02 ppm, CO2 420 ppm, and excellent air quality; completed; energy 95.
2. Safety situation: 2 high-risk events, 3 pending events, and 91% inspection completion; in progress; energy 80.
3. Equipment life: 12 of 14 devices online, centrifuge 01 and microscope 02 running, and 6 loans today; completed; energy 90.
4. Resource center: ethanol at 12%, gloves at 18%, and 5 pending purchases; pending; energy 60.
5. Energy management: 284 kWh used today, device consumption at 38%, and grade A energy saving; completed; energy 85.

Relationships form a connected operational chain while retaining the original five-node orbital geometry. The relationship metadata does not change the physical node positions.

## Page Integration

`DashboardView.vue` becomes a focused smart laboratory operations-center page and renders the radial component with the five local node records. The current metric cards, trend chart, pending timeline, dashboard API loading, and report-export action are removed from this page because they would duplicate or compete with the new center visualization.

The surrounding application shell, route, permission, sidebar entry, and backend API contracts remain unchanged.

## Interaction and Visual Invariants

The Vue component preserves these source behaviors:

- Nodes are distributed around the same circular orbital structure.
- The orbital group rotates automatically when no node is actively expanded.
- Node orientation remains readable while the orbit rotates.
- Hover and active-node states trigger the existing pulse and emphasis effects.
- Relationship lines are drawn between related nodes.
- Clicking a node expands its detail card and establishes it as the active node.
- Clicking the active node again collapses it.
- Container interaction follows the source component's active-state behavior.
- Component teardown removes timers, animation frames, and listeners.

### Motion Correction

The center hub has a visible breathing cycle of approximately 2.8 seconds. The hub scales subtly while its surrounding glow and halo expand and fade. Reduced-motion preferences disable this cycle.

All five node containers visibly orbit the center at a calm but observable rate of approximately one revolution per 55 to 60 seconds. Node labels and detail content remain upright through counter-rotation.

Selecting a node rotates the complete node plane along the shortest angular path until the selected node reaches the 12 o'clock position. This alignment transition lasts approximately 700 milliseconds with an ease-in-out curve. The selected node's detail card opens as it aligns, and automatic rotation remains paused while the card is expanded. Closing the active node or clicking the background resumes automatic rotation from the aligned angle.

Responsive styling may scale the complete visualization to fit the existing dashboard content area, but it must not rearrange the orbit into a grid or list.

## Error Handling and Accessibility

The component tolerates an empty item array without throwing. Relationship IDs that do not resolve to a node are ignored. Energy values are visually clamped to the 0-100 range.

Nodes use semantic buttons or equivalent keyboard-operable controls. Active and expanded state is exposed through accessible attributes. Motion-reduction preferences disable or minimize continuous rotation while preserving node expansion.

## Verification

Tests cover:

- Rendering the five required operational nodes.
- Rendering the supplied multiline content and energy values.
- Expanding and collapsing a node through user interaction.
- Applying the three status states.
- Safely handling unresolved relationship IDs where practical.
- Exposing the center breathing effect and disabling it for reduced motion.
- Advancing the node-plane angle during automatic rotation.
- Aligning a selected node to the 12 o'clock position along the shortest path.
- Resuming automatic rotation after the active node closes.

Run the focused Dashboard and radial-component tests, followed by the frontend production build. The implementation is complete only when both tests and TypeScript/Vite compilation pass.

## Out of Scope

- Backend changes or new dashboard endpoints.
- Live polling or replacement of the supplied static node values.
- Changes to the main application shell, routing, or permissions.
- Redesigning orbital geometry, animation timing, node expansion, or relationship effects.
- Installing React, shadcn, Tailwind, or lucide-react.
