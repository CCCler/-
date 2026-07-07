# Frontend Visual Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refresh the Vue frontend into a left-navigation smart-lab management console with a light academic research tone and selective operations-monitor panels.

**Architecture:** Keep the current Vue 3, Element Plus, Pinia, and router structure. Update presentation through global CSS, the shell layout, dashboard composition, and small reusable component changes while preserving route and API contracts.

**Tech Stack:** Vue 3, TypeScript, Vite, Element Plus, Pinia, Vue Router, ECharts, Vitest.

---

## File Structure

- Modify `frontend/src/styles/theme.css`: global visual tokens, shell layout, Element Plus overrides, dashboard and monitoring classes.
- Modify `frontend/src/layouts/MainLayout.vue`: grouped left navigation, refined sidebar brand, topbar utility layout.
- Modify `frontend/src/views/DashboardView.vue`: dashboard structure and class names.
- Modify `frontend/src/components/MetricCard.vue`: metric card visual structure.
- Modify `frontend/src/components/TrendChart.vue`: chart palette tuned to the new theme.
- Modify `frontend/src/views/DashboardView.test.ts`: assert the refreshed dashboard sections.
- Add `frontend/src/layouts/MainLayout.test.ts`: assert left navigation grouping and shell labels.

### Task 1: Shell Layout Tests

- [ ] Add `frontend/src/layouts/MainLayout.test.ts` to verify the left navigation groups render.
- [ ] Run `npm test -- MainLayout.test.ts` and confirm it fails before implementation because groups do not exist.
- [ ] Implement grouped navigation in `MainLayout.vue`.
- [ ] Re-run `npm test -- MainLayout.test.ts` and confirm it passes.

### Task 2: Dashboard Structure Tests

- [ ] Update `frontend/src/views/DashboardView.test.ts` to require the new summary, operations, trend, and pending-work sections.
- [ ] Run `npm test -- DashboardView.test.ts` and confirm it fails before implementation because the new section labels do not exist.
- [ ] Implement the refreshed dashboard markup and metric card structure.
- [ ] Re-run `npm test -- DashboardView.test.ts` and confirm it passes.

### Task 3: Visual Theme

- [ ] Update `frontend/src/styles/theme.css` with the new font stack, colors, sidebar, topbar, cards, tables, dashboard, and monitor-panel styling.
- [ ] Run `npm test` to confirm behavior remains stable.
- [ ] Run `npm run build` to confirm TypeScript and production build pass.

### Task 4: Browser Verification

- [ ] Open the local app in the browser.
- [ ] Verify the login flow still reaches the dashboard.
- [ ] Inspect dashboard, business list, IoT, efficiency, extensions, and system routes for layout breakage.
- [ ] Adjust CSS if text overlaps, cards shift, or mobile layout collapses poorly.
