# frontend

Vue 3 + Vite frontend for the Smart Laboratory Operation and Management Platform.

## Scripts

- `npm install`
- `npm run dev`
- `npm test`
- `npm run build`

## Backend API

The frontend now calls the real backend API only. Start the Spring Boot backend on `http://localhost:8080`, then start Vite. Development requests to `/api` are proxied by `vite.config.ts`.

No mock-mode environment variables are required. If `frontend/.env.local` still contains old `VITE_USE_MOCK` or `VITE_REAL_API_MODULES` values, remove them because they are no longer read by the application.
