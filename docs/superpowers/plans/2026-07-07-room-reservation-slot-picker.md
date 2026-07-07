# Room Reservation Slot Picker Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace manual room reservation start/end time entry with month, day, and fixed time slot selectors.

**Architecture:** Keep the backend payload unchanged by deriving `startTime` and `endTime` from selected date and slot before submitting `POST /api/reservations`. Put date/slot calculation in a small utility so it can be tested independently from Element Plus rendering.

**Tech Stack:** Vue 3, TypeScript, Element Plus, Vitest.

---

### Task 1: Reservation Time Utility

**Files:**
- Create: `frontend/src/utils/reservationTime.ts`
- Create: `frontend/src/utils/reservationTime.test.ts`

- [ ] **Step 1: Write the failing tests**

Test fixed slot conversion and past-date filtering:

```ts
import { describe, expect, it } from 'vitest'
import { buildReservationRange, getReservationDayOptions, reservationTimeSlots } from './reservationTime'

describe('reservationTime', () => {
  it('builds backend start and end times from a selected date and slot', () => {
    expect(buildReservationRange(2026, 7, 12, reservationTimeSlots[0])).toEqual({
      startTime: '2026-07-12T08:00:00',
      endTime: '2026-07-12T09:40:00',
    })
  })

  it('only returns today and later days for the current month', () => {
    const days = getReservationDayOptions(2026, 7, new Date(2026, 6, 12, 9, 0, 0))

    expect(days[0]).toEqual({ label: '12日', value: 12 })
    expect(days.some((day) => day.value === 11)).toBe(false)
  })
})
```

- [ ] **Step 2: Run the tests and verify RED**

Run: `npm run test -- src/utils/reservationTime.test.ts`

Expected: FAIL because `reservationTime.ts` does not exist yet.

- [ ] **Step 3: Implement the utility**

Create fixed slots, zero-padding, range conversion, and month/day option helpers.

- [ ] **Step 4: Run the tests and verify GREEN**

Run: `npm run test -- src/utils/reservationTime.test.ts`

Expected: PASS.

### Task 2: Room Reservation Form

**Files:**
- Modify: `frontend/src/views/BusinessListView.vue`
- Modify: `frontend/src/views/BusinessListView.test.ts`

- [ ] **Step 1: Add a failing component test**

Mount the rooms module and assert the dialog contains date selectors and slot buttons instead of manual start/end inputs.

- [ ] **Step 2: Run the component test and verify RED**

Run: `npm run test -- src/views/BusinessListView.test.ts`

Expected: FAIL until the form is updated.

- [ ] **Step 3: Implement the room form**

Replace room `startTime`/`endTime` inputs with month select, day select, and fixed slot radio buttons. Build `startTime/endTime` in `submitCreate`.

- [ ] **Step 4: Run tests and build**

Run:

```bash
npm run test -- src/utils/reservationTime.test.ts src/views/BusinessListView.test.ts
npm run build
```

Expected: tests pass and TypeScript build succeeds.
