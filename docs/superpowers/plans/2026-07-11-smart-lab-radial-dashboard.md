# Smart Lab Radial Dashboard Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the existing dashboard with a Vue 3 radial orbital operations center containing the five specified smart-laboratory nodes while preserving the reference component's orbital layout and interactions.

**Architecture:** A self-contained Vue component owns orbital geometry, animation state, node interaction, relationship-line rendering, responsiveness, and accessibility. The dashboard view owns the domain data and passes it into the component, with no backend dependency for this static operational snapshot.

**Tech Stack:** Vue 3 composition API, TypeScript, Element Plus icons, scoped CSS, Vitest, Vue Test Utils, Vite

---

## File Structure

- Create `frontend/src/components/RadialOrbitalTimeline.vue`: typed orbital visualization, state, animation, relationship lines, responsive layout, and node detail cards.
- Create `frontend/src/components/RadialOrbitalTimeline.test.ts`: component rendering, status, energy, relationship tolerance, and expansion tests.
- Modify `frontend/src/views/DashboardView.vue`: define the five smart-laboratory records and render the orbital component.
- Modify `frontend/src/views/DashboardView.test.ts`: assert page-level node data and removal of the legacy dashboard composition.

### Task 1: Define the Radial Component Contract Through Tests

**Files:**
- Create: `frontend/src/components/RadialOrbitalTimeline.test.ts`
- Create: `frontend/src/components/RadialOrbitalTimeline.vue`

- [ ] **Step 1: Write the failing component tests**

Create test data with three representative statuses and one unresolved relation. Mount the component and assert visible titles, category labels, energy values, active state, multiline content after click, and collapse after a second click:

```ts
const items: OrbitalItem[] = [
  {
    id: 1,
    title: '环境感知',
    category: 'Environment',
    content: '温度:23.5℃\n湿度:46%',
    icon: Monitor,
    relatedIds: [2, 999],
    status: 'completed',
    energy: 95,
  },
  {
    id: 2,
    title: '安全态势',
    category: 'Safety',
    content: '高风险事件:2',
    icon: Warning,
    relatedIds: [1, 3],
    status: 'in-progress',
    energy: 80,
  },
  {
    id: 3,
    title: '资源中心',
    category: 'Resource',
    content: '待采购:5项',
    icon: Box,
    relatedIds: [2],
    status: 'pending',
    energy: 60,
  },
]

expect(wrapper.text()).toContain('环境感知')
expect(wrapper.find('[data-node-id="1"]').attributes('data-status')).toBe('completed')
expect(wrapper.text()).toContain('95%')
await wrapper.get('[data-node-id="1"] button').trigger('click')
expect(wrapper.get('[data-node-id="1"] button').attributes('aria-expanded')).toBe('true')
expect(wrapper.text()).toContain('温度:23.5℃')
await wrapper.get('[data-node-id="1"] button').trigger('click')
expect(wrapper.get('[data-node-id="1"] button').attributes('aria-expanded')).toBe('false')
```

- [ ] **Step 2: Run the focused test and verify failure**

Run: `npm test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: FAIL because `RadialOrbitalTimeline.vue` and its exported `OrbitalItem` type do not exist.

- [ ] **Step 3: Add the minimal typed component shell**

Create `RadialOrbitalTimeline.vue` with the exported domain-neutral contract and a temporary static render sufficient for the first rendering assertions:

```ts
export type OrbitalStatus = 'completed' | 'in-progress' | 'pending'

export interface OrbitalItem {
  id: number
  title: string
  category: string
  content: string
  icon: Component
  relatedIds: number[]
  status: OrbitalStatus
  energy: number
}

const props = defineProps<{ items: OrbitalItem[] }>()
const activeNodeId = ref<number | null>(null)
const toggleNode = (id: number) => {
  activeNodeId.value = activeNodeId.value === id ? null : id
}
```

Render each item with `data-node-id`, `data-status`, a keyboard-operable button, `aria-expanded`, and a conditional detail region that preserves line breaks with `white-space: pre-line`.

- [ ] **Step 4: Run the focused test and verify the contract passes**

Run: `npm test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: PASS for rendering and expansion behavior.

- [ ] **Step 5: Commit the contract and tests**

```powershell
git add frontend/src/components/RadialOrbitalTimeline.vue frontend/src/components/RadialOrbitalTimeline.test.ts
git commit -m "test(frontend): define radial dashboard component contract"
```

### Task 2: Implement Orbital Geometry and Reference Interactions

**Files:**
- Modify: `frontend/src/components/RadialOrbitalTimeline.vue`
- Modify: `frontend/src/components/RadialOrbitalTimeline.test.ts`

- [ ] **Step 1: Extend tests for orbital behavior**

Add assertions that the component exposes an orbit, positions each node with a rotation transform, renders only resolvable relationship paths, pauses automatic rotation while a node is active, and closes the active node from the background control:

```ts
expect(wrapper.get('[data-testid="orbital-stage"]').exists()).toBe(true)
expect(wrapper.findAll('[data-orbit-node]')).toHaveLength(items.length)
expect(wrapper.findAll('[data-relation-line]')).toHaveLength(2)
await wrapper.get('[data-node-id="1"] button').trigger('click')
expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-auto-rotate')).toBe('false')
await wrapper.get('[data-testid="orbital-background"]').trigger('click')
expect(wrapper.get('[data-node-id="1"] button').attributes('aria-expanded')).toBe('false')
```

- [ ] **Step 2: Run the focused test and verify failure**

Run: `npm test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: FAIL because geometry, relationships, and background interaction are not implemented.

- [ ] **Step 3: Implement geometry, rotation, lines, and cleanup**

Use a normalized 600 by 600 stage with center `(300, 300)` and radius `190`. Derive each angle with `index * (360 / items.length) - 90`. Render an SVG beneath the nodes and only include a relationship when both endpoints exist and the source ID is lower than the target ID, preventing duplicate lines.

Maintain `rotationAngle`, `activeNodeId`, hover pulse state, and an animation-frame handle. Increment rotation while no node is active and reduced motion is not requested. Counter-rotate node contents so labels remain upright. Cancel the frame and remove the media-query listener in `onBeforeUnmount`.

Clamp displayed energy with:

```ts
const energyPercent = (energy: number) => Math.min(100, Math.max(0, energy))
```

Add source-equivalent concentric orbit rings, rotating particles, status-colored node borders, pulse layers, active relationship emphasis, energy bar, and the expanded detail card. Keep all styles scoped and use CSS custom properties for node coordinates and status colors.

- [ ] **Step 4: Add reduced-motion and responsive behavior**

Add `@media (prefers-reduced-motion: reduce)` rules that disable continuous CSS animation and transitions. Add breakpoints that scale the complete 600 by 600 stage within its container without switching to a grid or list.

- [ ] **Step 5: Run component tests and build**

Run: `npm test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: PASS.

Run: `npm run build`

Expected: PASS with `vue-tsc --noEmit` and Vite production output.

- [ ] **Step 6: Commit the completed visualization**

```powershell
git add frontend/src/components/RadialOrbitalTimeline.vue frontend/src/components/RadialOrbitalTimeline.test.ts
git commit -m "feat(frontend): add Vue radial orbital visualization"
```

### Task 3: Replace the Dashboard With Smart-Lab Data

**Files:**
- Modify: `frontend/src/views/DashboardView.test.ts`
- Modify: `frontend/src/views/DashboardView.vue`

- [ ] **Step 1: Replace the dashboard test with the new page contract**

Stub `RadialOrbitalTimeline` with a component that prints received item titles and content. Assert the page heading and all five domains, plus the exact operational values:

```ts
expect(wrapper.text()).toContain('智慧实验室运行中心')
expect(wrapper.text()).toContain('环境感知')
expect(wrapper.text()).toContain('安全态势')
expect(wrapper.text()).toContain('设备生命')
expect(wrapper.text()).toContain('资源中心')
expect(wrapper.text()).toContain('能源管理')
expect(wrapper.text()).toContain('23.5℃')
expect(wrapper.text()).toContain('12/14')
expect(wrapper.text()).toContain('284kWh')
```

Also assert that legacy dashboard child components and API mocks are no longer required.

- [ ] **Step 2: Run the dashboard test and verify failure**

Run: `npm test -- src/views/DashboardView.test.ts`

Expected: FAIL because the existing page still renders metric, trend, and pending-work sections.

- [ ] **Step 3: Implement the five dashboard nodes**

Replace the existing script with imports for `RadialOrbitalTimeline`, `OrbitalItem`, and five Element Plus icons. Define a local `const operations: OrbitalItem[]` containing exactly the supplied titles, categories, multiline content, statuses, and energy values. Use chain relationships `[2]`, `[1, 3]`, `[2, 4]`, `[3, 5]`, and `[4]` so every node participates without changing geometry.

Replace the template with a page header and:

```vue
<RadialOrbitalTimeline :items="operations" />
```

Remove dashboard API calls, report export, `MetricCard`, `TrendChart`, and Element Plus timeline markup from this route.

- [ ] **Step 4: Run dashboard and component tests**

Run: `npm test -- src/views/DashboardView.test.ts src/components/RadialOrbitalTimeline.test.ts`

Expected: PASS.

- [ ] **Step 5: Commit the dashboard replacement**

```powershell
git add frontend/src/views/DashboardView.vue frontend/src/views/DashboardView.test.ts
git commit -m "feat(frontend): replace dashboard with smart lab operations center"
```

### Task 4: Final Regression and Production Verification

**Files:**
- Modify only files required by failures within the radial dashboard scope.

- [ ] **Step 1: Run the complete frontend test suite**

Run: `npm test`

Expected: all Vitest suites pass.

- [ ] **Step 2: Run the production build**

Run: `npm run build`

Expected: `vue-tsc --noEmit` passes and Vite produces `dist` without errors.

- [ ] **Step 3: Check scope and formatting**

Run: `git diff --check`

Expected: no whitespace errors.

Run: `git status --short`

Expected: only intentional radial-dashboard files are changed; the pre-existing `backend/src/main/resources/application.yml` modification remains unstaged and untouched.

- [ ] **Step 4: Commit any verification-driven fixes**

If and only if verification required scoped fixes:

```powershell
git add frontend/src/components/RadialOrbitalTimeline.vue frontend/src/components/RadialOrbitalTimeline.test.ts frontend/src/views/DashboardView.vue frontend/src/views/DashboardView.test.ts
git commit -m "fix(frontend): stabilize radial dashboard integration"
```
