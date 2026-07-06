# Vue Frontend Design

## Context

The project is the Smart Laboratory Operation and Management Platform. The frontend must follow the existing project documents and use Vue 3, Vite, Element Plus, Pinia, Axios, and ECharts. The backend is not implemented yet, but the documented REST interface contract is stable enough for frontend scaffolding and mock-driven development.

Relevant source documents:

- `README.md`
- `frontend/README.md`
- `docs/02_requirements/智慧实验室运行及管理平台-需求与设计说明书.md`
- `docs/03_design/05_系统架构设计说明书.md`
- `docs/03_design/08_界面设计说明书.md`
- `docs/03_design/07_测试设计说明书.md`

## Goal

Build a Vue frontend that independently demonstrates the documented P0/P1 management workflows, reserves P2 module entrances, and can later switch from local mock data to the real `/api` backend without rewriting pages.

## Scope

The selected scope is the document coverage version.

Implemented as full working frontend modules:

- Authentication and permission-aware layout
- Dashboard
- Equipment management
- Room reservation
- IoT environment monitoring
- Safety management
- Teaching management
- Material and reagent management
- Efficiency dashboard
- System management

Implemented as lightweight extension entrances:

- Sample inspection
- Electronic lab notebook
- Research activities
- Panorama display
- Data integration
- Deployment support

The P2 modules should have list-style pages, visible statuses, and representative actions, but they should not attempt full workflow depth in this frontend phase.

## Visual Direction

Use the "高校科研管理台" direction as the global style:

- Light, rational, work-focused management interface.
- Deep green and ink colors for structure and identity.
- Amber and rust accents for risk, warning, and workflow attention.
- Dense but readable layouts suitable for repeated operational use.
- No marketing landing page.
- No generic purple gradient or decorative orb treatment.

Use local dark monitoring panels for:

- IoT realtime environment pages.
- Efficiency and leadership dashboard chart areas.

This gives the system a memorable control-room quality where it matters while keeping form-heavy pages comfortable.

## Frontend Architecture

Use Vue 3 with Vite and TypeScript.

Core libraries:

- Vue Router for route definitions and guards.
- Pinia for authentication, menus, dictionaries, and global UI state.
- Axios for REST API calls and interceptors.
- Element Plus for tables, forms, dialogs, drawers, menus, date pickers, upload controls, and feedback.
- ECharts for trends, utilization charts, alarm statistics, and efficiency dashboards.
- Element Plus Icons or lucide icons for action buttons and menus.

The app should be structured around stable boundaries:

- `api`: typed API modules and mock adapter.
- `stores`: auth, permission, dictionary, and app-level state.
- `router`: static routes plus permission-aware filtering.
- `layouts`: authenticated management layout.
- `components`: reusable search, table, status, chart, approval, upload, and detail UI.
- `views`: page-level route components.
- `mock`: local demo data matching the documented interface shapes.

## Routes And Navigation

Top-level routes:

- `/login`
- `/dashboard`
- `/equipment`
- `/rooms`
- `/iot`
- `/safety`
- `/teaching`
- `/materials`
- `/efficiency`
- `/extensions`
- `/system`

The authenticated layout has:

- Top bar with system name, menu collapse, notification entry, user profile, and logout.
- Left sidebar generated from route metadata and current role permissions.
- Breadcrumb based on matched routes.
- Main content area with page header, filters, tables, charts, dialogs, and drawers.

Role-aware menu behavior:

- Administrator sees system, users, roles, dictionaries, API logs, and all operational modules.
- Lab manager sees equipment, rooms, materials, panorama, and approval work.
- Teacher sees teaching, tasks, submissions, and application pages.
- Student sees personal reservations, tasks, submissions, and material applications.
- Safety officer sees IoT alerts, safety events, rectification, and review.
- Researcher sees sample inspection, research activity, and resource application entrances.
- Leader sees efficiency, reports, safety posture, and resource utilization.

Frontend menu filtering is for user experience only. Backend authorization remains authoritative.

## Pages

### Login

Fields:

- Username
- Password
- Verification code field stub for the documented login UI; it validates only when the backend later exposes captcha rules.

Behavior:

- Validate required username and password.
- Call `POST /api/auth/login` through the auth API module.
- Store token, user, roles, permissions, and menus in Pinia.
- Redirect to the role's dashboard.
- Use local mock login while backend is absent.

### Dashboard

Show:

- Pending borrow approvals.
- Pending room reservations.
- Open safety events.
- Low-stock alerts.
- Equipment count and availability.
- Today reservations.
- Environment summary.
- Recent alarm trend.

### Equipment Management

Show:

- Search by equipment name, asset number, type, room, and status.
- Table with asset number, name, type, room, status, manager, purchase date, and high-value flag.
- Actions: view, edit, borrow, maintenance, scrap.
- Dialogs or drawers for equipment form, borrow application, and maintenance order.

API contract references:

- `GET /api/equipment`
- `POST /api/equipment/borrow`
- `PUT /api/equipment/{id}/status`
- `POST /api/maintenance-orders`

### Room Reservation

Show:

- Room list with room code, name, location, capacity, risk level, manager, and open status.
- Available room query.
- Reservation application form.
- Approval dialog.
- Calendar-like reservation overview.

API contract references:

- `GET /api/rooms/available`
- `POST /api/reservations`
- `PUT /api/reservations/{id}/approve`
- `GET /api/rooms/{id}/calendar`

### IoT Environment Monitoring

Show:

- Dark realtime monitoring panel.
- Room selector.
- Cards for temperature, humidity, smoke, PM2.5, VOC, and power.
- 24-hour trend chart.
- Alarm list.
- Sensor management table.
- Threshold rule table and form.

API contract references:

- `POST /api/iot/readings`
- `GET /api/iot/realtime`
- `POST /api/iot/rules`
- `GET /api/iot/history`

### Safety Management

Show:

- Safety event list with event number, room, type, level, source, status, and reported time.
- Event report form.
- Assignment dialog.
- Rectification task drawer.
- Timeline for event lifecycle.
- Dashboard summary for open, overdue, reviewing, and closed events.

API contract references:

- `POST /api/safety/events`
- `PUT /api/safety/events/{id}/assign`
- `POST /api/safety/rectifications`
- `GET /api/safety/dashboard`

### Teaching Management

Show:

- Course list.
- Experiment task list and publish action.
- Student submission list.
- Grade and comment form.

API contract references:

- `POST /api/courses`
- `POST /api/experiment-tasks`
- `POST /api/attendance/check-in`
- `PUT /api/grades/{id}`
- `POST /api/experiment-submissions`

### Material And Reagent Management

Show:

- Material ledger with code, name, category, danger level, unit, stock, warning stock, and status.
- Batch inventory list.
- Application form.
- Approval dialog.
- Low-stock and expiry warning page.

API contract references:

- `GET /api/materials`
- `POST /api/material-applications`
- `PUT /api/material-applications/{id}/approve`
- `GET /api/materials/alerts`

### Efficiency Dashboard

Show:

- Period filter.
- Dark chart panels for equipment utilization, room utilization, safety closure rate, and inventory warnings.
- Rankings for high-utilization equipment, popular labs, and risk rooms.
- Report export dialog.

API contract references:

- `GET /api/efficiency/overview`
- `GET /api/efficiency/equipment`
- `GET /api/efficiency/rooms`
- `POST /api/reports/export`

### Extensions

Show lightweight route entries and representative lists for:

- Sample inspection
- ELN entries
- Research projects and activities
- Panorama scenes
- Data integration clients and API logs
- Deployment support health, logs, and backups

### System Management

Show:

- User list.
- Role and permission overview.
- Data dictionary list.
- API log list.
- File resource list.

API contract references:

- `GET /api/users`
- `POST /api/users/import`
- `PUT /api/users/{id}/roles`
- `GET /api/api-logs`
- `GET /api/system/health`
- `GET /api/system/logs`
- `POST /api/system/backups`
- `GET /api/system/nodes`

## API And Mock Strategy

All business calls go through typed API modules.

The Axios client must:

- Use `/api` as the default base URL for real backend mode.
- Attach `Authorization: Bearer <token>` when a token exists.
- Parse the documented response shape `{ code, message, data, traceId }`.
- Surface validation, authorization, and business errors through Element Plus messages or page states.

Mock mode:

- Enabled by default while backend code is absent.
- Uses local mock data and async functions that mimic API latency.
- Returns data in the same shape expected from the backend.
- Can be disabled by an environment variable when the backend is ready.

## Components

Reusable components:

- `SearchPanel`: compact filter form with reset and submit actions.
- `DataTable`: table wrapper with loading, empty state, and pagination.
- `StatusTag`: maps documented enum values to labels and colors.
- `MetricCard`: dashboard metrics.
- `TrendChart`: ECharts wrapper with resize behavior.
- `ApprovalDialog`: approve or reject with comment.
- `DetailDrawer`: right-side details and timelines.
- `UploadBox`: upload integration shell compatible with later `POST /api/files`.
- `PageHeader`: title, description, and action area.
- `PermissionButton`: hides or disables buttons based on permission codes.

## Error And Empty States

Required states:

- Loading state for lists and chart panels.
- Empty state with a relevant action when the user has permission.
- Field-level validation errors in forms.
- Global message on save, submit, approval, and export results.
- No-permission page for blocked routes.
- Login redirect on missing or expired token.
- Export progress state for report generation.

## Testing Strategy

Use Vitest and Vue Test Utils.

Test first for important frontend behavior:

- Auth store saves token and user from login result.
- Router guard redirects unauthenticated users to `/login`.
- Permission filtering hides unauthorized routes or actions.
- API client unwraps `{ code, message, data, traceId }` success responses.
- API client rejects non-success business responses with message and traceId.
- Status tag maps key documented status values correctly.
- Search panel emits query and reset actions.

Run build and tests before completion:

- `npm test`
- `npm run build`

## Acceptance Criteria

- The frontend runs locally with `npm run dev`.
- The app opens on login and can enter the management layout with mock accounts.
- The left navigation covers the 10 documented main menus.
- P0/P1 pages support visible search, list, form, workflow action, and status display patterns.
- IoT and efficiency pages include ECharts visualizations.
- P2 modules have clear lightweight entrances.
- All API access is centralized and aligned with the documented `/api` contract.
- Mock mode can be replaced by real backend calls without rewriting page components.
- `.superpowers/` is ignored by Git.
