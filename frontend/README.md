# frontend

Vue 3 + Vite frontend for the Smart Laboratory Operation and Management Platform.

## Scripts

- `npm install`
- `npm run dev`
- `npm test`
- `npm run build`

## Mock And Real API Switch

The frontend uses mock data by default, so pages remain visible while backend modules are still incomplete.

Create `frontend/.env.local` when you want to test real backend APIs.

Keep all modules mocked:

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=
```

Switch only completed modules to the real backend:

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=auth,dashboard,equipment,rooms,safety,materials,iot,teaching,efficiency
```

Test member A system-management APIs:

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=auth,system
```

Test member C display and extension APIs:

```env
VITE_USE_MOCK=true
VITE_REAL_API_MODULES=auth,dashboard,safety,materials,iot,teaching,efficiency
```

Switch every implemented API wrapper to the real backend:

```env
VITE_USE_MOCK=false
```

Available module names:

- `auth`
- `dashboard`
- `equipment`
- `rooms`
- `safety`
- `materials`
- `system`
- `iot`
- `teaching`
- `efficiency`

After changing `.env.local`, restart the Vite dev server.
