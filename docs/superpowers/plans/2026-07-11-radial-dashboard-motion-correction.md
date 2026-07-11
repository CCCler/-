# Radial Dashboard Motion Correction Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the center hub breathe, make all five nodes visibly orbit, and align a selected node to 12 o'clock before holding its expanded state.

**Architecture:** Keep all behavior inside `RadialOrbitalTimeline.vue`. Extract pure angle helpers for deterministic shortest-path alignment, while the existing animation frame advances either free rotation or a time-bounded alignment transition.

**Tech Stack:** Vue 3, TypeScript, scoped CSS animation, Vitest, Vue Test Utils

---

### Task 1: Specify Angle Alignment and Rotation State

**Files:**
- Modify: `frontend/src/components/RadialOrbitalTimeline.test.ts`
- Modify: `frontend/src/components/RadialOrbitalTimeline.vue`

- [ ] **Step 1: Write failing tests**

Use fake timers and a controlled `requestAnimationFrame` callback. Assert that the center exposes `data-breathing`, automatic frames advance `data-rotation-angle`, selecting node 2 sets an alignment target that places its base angle at `-90`, and closing restores `data-auto-rotate="true"`.

```ts
expect(wrapper.get('[data-testid="orbital-center"]').attributes('data-breathing')).toBe('true')
expect(Number(wrapper.get('[data-testid="orbital-stage"]').attributes('data-rotation-angle'))).toBeGreaterThan(0)
await wrapper.get('[data-node-id="2"] button').trigger('click')
expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-target-angle')).toBe('-72')
await wrapper.get('[data-testid="orbital-background"]').trigger('click')
expect(wrapper.get('[data-testid="orbital-stage"]').attributes('data-auto-rotate')).toBe('true')
```

- [ ] **Step 2: Run the focused test and verify failure**

Run: `npm.cmd test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: FAIL because breathing, rotation angle, and target-angle observability are absent.

- [ ] **Step 3: Implement pure angle helpers**

Add:

```ts
function normalizeAngle(angle: number) {
  return ((angle % 360) + 360) % 360
}

function shortestAngleDelta(from: number, to: number) {
  return ((to - from + 540) % 360) - 180
}
```

For a selected node with base angle `index * (360 / count) - 90`, calculate target plane rotation as `normalizeAngle(-90 - baseAngle)`. Store the unwrapped target as `current + shortestAngleDelta(current, normalizedTarget)`.

- [ ] **Step 4: Implement a 700ms eased alignment transition**

Store alignment start angle, target angle, and start time. During animation frames, use `1 - Math.pow(1 - progress, 3)` to interpolate until progress reaches one. While aligning or expanded, free auto-rotation is disabled. Closing clears alignment and resumes free rotation from the current angle.

- [ ] **Step 5: Verify focused tests pass**

Run: `npm.cmd test -- src/components/RadialOrbitalTimeline.test.ts`

Expected: PASS.

### Task 2: Make Motion Visually Explicit

**Files:**
- Modify: `frontend/src/components/RadialOrbitalTimeline.vue`

- [ ] **Step 1: Set the orbit rate**

Advance free rotation at `360 / 58000` degrees per millisecond, producing one revolution in 58 seconds.

- [ ] **Step 2: Add center breathing layers**

Add `data-testid="orbital-center"` and `data-breathing`. Animate the center hub scale, box shadow, and a halo pseudo-element over 2.8 seconds. Preserve the existing rotating inner ring.

- [ ] **Step 3: Preserve upright nodes and reduced motion**

Continue setting counter rotation to the negative plane angle. Under `prefers-reduced-motion`, disable breathing and continuous free rotation but keep immediate node selection and expansion functional.

- [ ] **Step 4: Run focused and full verification**

Run: `npm.cmd test -- src/components/RadialOrbitalTimeline.test.ts src/views/DashboardView.test.ts`

Expected: 6 tests pass.

Run: `npm.cmd test`

Expected: all frontend tests pass.

Run: `npm.cmd run build`

Expected: TypeScript and Vite build pass.

- [ ] **Step 5: Commit only scoped frontend files**

```powershell
git add frontend/src/components/RadialOrbitalTimeline.vue frontend/src/components/RadialOrbitalTimeline.test.ts
git commit -m "fix(frontend): restore radial dashboard motion behavior" -- frontend/src/components/RadialOrbitalTimeline.vue frontend/src/components/RadialOrbitalTimeline.test.ts
```
