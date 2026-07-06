# Vue Frontend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Vue 3 frontend for the Smart Laboratory Operation and Management Platform with mock-backed pages that follow the approved design spec.

**Architecture:** Scaffold a Vite + Vue + TypeScript app under `frontend`, then build from the shared API, mock, store, router, layout, and reusable component layers upward into page modules. All page data flows through typed API modules so mock mode can later be replaced by the real `/api` backend.

**Tech Stack:** Vue 3, Vite, TypeScript, Vue Router, Pinia, Axios, Element Plus, ECharts, Vitest, Vue Test Utils.

---

## File Structure

Create or replace the current skeleton frontend with this structure:

- `frontend/package.json`: scripts and dependencies.
- `frontend/index.html`: Vite HTML entry.
- `frontend/vite.config.ts`: Vite, Vue plugin, Vitest, and dev proxy config.
- `frontend/tsconfig.json`, `frontend/tsconfig.node.json`: TypeScript config.
- `frontend/src/main.ts`: app bootstrap.
- `frontend/src/App.vue`: route outlet.
- `frontend/src/styles/theme.css`: global theme, layout, Element Plus overrides, dark monitor panels.
- `frontend/src/types/api.ts`: response, pagination, auth, status, menu, and domain types.
- `frontend/src/mock/data.ts`: mock users, menus, metrics, lists, and page records.
- `frontend/src/api/client.ts`: Axios wrapper and mock switch.
- `frontend/src/api/modules.ts`: typed API functions by business domain.
- `frontend/src/stores/auth.ts`: token, user, permissions, login, logout.
- `frontend/src/stores/app.ts`: sidebar collapse and global UI state.
- `frontend/src/router/index.ts`: route tree and auth guard.
- `frontend/src/layouts/MainLayout.vue`: authenticated layout.
- `frontend/src/components/*.vue`: reusable search, table, status, metrics, charts, dialogs, drawer, permission button.
- `frontend/src/views/**/*.vue`: route-level pages for login, dashboard, P0/P1 modules, extensions, and system management.
- `frontend/src/test/setup.ts`: Vitest setup.
- `frontend/src/**/*.test.ts`: behavior tests.

Existing files:

- Keep `frontend/README.md` unless it becomes misleading, then update it after the app is created.
- Replace `frontend/src/README.md` with actual source files.

---

### Task 1: Scaffold Vue App Shell

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/index.html`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.json`
- Create: `frontend/tsconfig.node.json`
- Create: `frontend/src/main.ts`
- Create: `frontend/src/App.vue`
- Create: `frontend/src/test/setup.ts`
- Modify: `frontend/README.md`
- Delete: `frontend/src/README.md`

- [ ] **Step 1: Write the failing smoke test**

Create `frontend/src/App.test.ts`:

```ts
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import App from './App.vue'

describe('App shell', () => {
  it('renders the route outlet shell', () => {
    const wrapper = mount(App, {
      global: {
        stubs: {
          RouterView: { template: '<main data-test="router-view" />' },
        },
      },
    })

    expect(wrapper.find('[data-test="router-view"]').exists()).toBe(true)
  })
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd frontend
npm test -- src/App.test.ts
```

Expected: FAIL because `package.json`, Vitest, or `src/App.vue` does not exist yet.

- [ ] **Step 3: Create minimal Vite project files**

Create `frontend/package.json`:

```json
{
  "name": "lab-management-platform-frontend",
  "version": "0.1.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite --host 0.0.0.0",
    "build": "vue-tsc --noEmit && vite build",
    "preview": "vite preview --host 0.0.0.0",
    "test": "vitest run",
    "test:watch": "vitest"
  },
  "dependencies": {
    "@element-plus/icons-vue": "^2.3.1",
    "@vueuse/core": "^12.0.0",
    "axios": "^1.7.9",
    "echarts": "^5.5.1",
    "element-plus": "^2.9.1",
    "pinia": "^2.3.0",
    "vue": "^3.5.13",
    "vue-router": "^4.5.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.2.1",
    "@vue/test-utils": "^2.4.6",
    "jsdom": "^25.0.1",
    "typescript": "^5.7.2",
    "vite": "^6.0.3",
    "vitest": "^2.1.8",
    "vue-tsc": "^2.1.10"
  }
}
```

Create `frontend/index.html`:

```html
<!doctype html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>智慧实验室运行及管理平台</title>
  </head>
  <body>
    <div id="app"></div>
    <script type="module" src="/src/main.ts"></script>
  </body>
</html>
```

Create `frontend/vite.config.ts`:

```ts
import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.ts',
  },
})
```

Create `frontend/tsconfig.json`:

```json
{
  "compilerOptions": {
    "target": "ES2022",
    "useDefineForClassFields": true,
    "module": "ESNext",
    "moduleResolution": "Bundler",
    "strict": true,
    "jsx": "preserve",
    "resolveJsonModule": true,
    "isolatedModules": true,
    "esModuleInterop": true,
    "lib": ["ES2022", "DOM", "DOM.Iterable"],
    "types": ["vitest/globals"],
    "skipLibCheck": true
  },
  "include": ["src/**/*.ts", "src/**/*.vue"],
  "references": [{ "path": "./tsconfig.node.json" }]
}
```

Create `frontend/tsconfig.node.json`:

```json
{
  "compilerOptions": {
    "composite": true,
    "module": "ESNext",
    "moduleResolution": "Bundler",
    "allowSyntheticDefaultImports": true
  },
  "include": ["vite.config.ts"]
}
```

Create `frontend/src/App.vue`:

```vue
<template>
  <RouterView />
</template>
```

Create `frontend/src/main.ts`:

```ts
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import { createPinia } from 'pinia'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './styles/theme.css'

createApp(App).use(createPinia()).use(router).use(ElementPlus).mount('#app')
```

Create `frontend/src/test/setup.ts`:

```ts
import { config } from '@vue/test-utils'

config.global.renderStubDefaultSlot = true
```

Update `frontend/README.md`:

```md
# frontend

Vue 3 + Vite frontend for the Smart Laboratory Operation and Management Platform.

## Scripts

- `npm install`
- `npm run dev`
- `npm test`
- `npm run build`
```

- [ ] **Step 4: Install dependencies and verify test passes**

Run:

```bash
cd frontend
npm install
npm test -- src/App.test.ts
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add frontend
git commit -m "feat(frontend): scaffold vue app shell"
```

---

### Task 2: API Types, Mock Data, And Client

**Files:**
- Create: `frontend/src/types/api.ts`
- Create: `frontend/src/mock/data.ts`
- Create: `frontend/src/api/client.ts`
- Create: `frontend/src/api/modules.ts`
- Test: `frontend/src/api/client.test.ts`

- [ ] **Step 1: Write failing API client tests**

Create `frontend/src/api/client.test.ts`:

```ts
import { describe, expect, it, vi } from 'vitest'
import { unwrapApiResponse, makeMockResponse, ApiBusinessError } from './client'

describe('api client helpers', () => {
  it('unwraps successful standard responses', () => {
    const result = unwrapApiResponse(makeMockResponse({ value: 7 }))

    expect(result).toEqual({ value: 7 })
  })

  it('throws business errors with message and traceId', () => {
    expect(() =>
      unwrapApiResponse({
        code: 403,
        message: '无权限',
        data: null,
        traceId: 'trace-403',
      }),
    ).toThrow(ApiBusinessError)
  })

  it('mock requests resolve asynchronously', async () => {
    vi.useFakeTimers()
    const promise = import('./modules').then((m) => m.authApi.login({ username: 'admin', password: 'demo' }))
    await vi.runAllTimersAsync()
    const response = await promise
    expect(response.user.username).toBe('admin')
    vi.useRealTimers()
  })
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd frontend
npm test -- src/api/client.test.ts
```

Expected: FAIL because `client.ts` and `modules.ts` are missing.

- [ ] **Step 3: Implement shared types**

Create `frontend/src/types/api.ts`:

```ts
export type UserType = 'admin' | 'manager' | 'teacher' | 'student' | 'safety' | 'leader' | 'researcher'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  user: CurrentUser
  permissions: string[]
  menus: MenuItem[]
}

export interface CurrentUser {
  id: number
  username: string
  realName: string
  userType: UserType
  dept: string
  status: 'enabled' | 'disabled'
}

export interface MenuItem {
  path: string
  title: string
  icon: string
  permission?: string
}

export interface BusinessRecord {
  id: number
  code: string
  name: string
  status: string
  owner: string
  updatedAt: string
}

export interface Metric {
  label: string
  value: string | number
  delta: string
  tone: 'good' | 'warn' | 'risk' | 'neutral'
}

export interface TrendPoint {
  label: string
  value: number
}
```

- [ ] **Step 4: Implement mock data**

Create `frontend/src/mock/data.ts`:

```ts
import type { BusinessRecord, CurrentUser, MenuItem, Metric, TrendPoint, UserType } from '../types/api'

export const users: Record<string, CurrentUser> = {
  admin: { id: 1, username: 'admin', realName: '系统管理员', userType: 'admin', dept: '计算机学院', status: 'enabled' },
  lab_manager: { id: 2, username: 'lab_manager', realName: '实验室管理员', userType: 'manager', dept: '实验中心', status: 'enabled' },
  teacher01: { id: 3, username: 'teacher01', realName: '任课教师', userType: 'teacher', dept: '软件工程系', status: 'enabled' },
  student01: { id: 4, username: 'student01', realName: '学生张三', userType: 'student', dept: '软件工程2401', status: 'enabled' },
  safety01: { id: 5, username: 'safety01', realName: '安全员', userType: 'safety', dept: '实验中心', status: 'enabled' },
  leader01: { id: 6, username: 'leader01', realName: '学院领导', userType: 'leader', dept: '计算机学院', status: 'enabled' },
  researcher01: { id: 7, username: 'researcher01', realName: '科研人员', userType: 'researcher', dept: '人工智能研究所', status: 'enabled' },
}

export const menuItems: MenuItem[] = [
  { path: '/dashboard', title: '工作台', icon: 'DataBoard', permission: 'dashboard:view' },
  { path: '/equipment', title: '设备管理', icon: 'Cpu', permission: 'equipment:view' },
  { path: '/rooms', title: '场地预约', icon: 'OfficeBuilding', permission: 'room:view' },
  { path: '/iot', title: '环境监测', icon: 'Monitor', permission: 'iot:view' },
  { path: '/safety', title: '安全管理', icon: 'Warning', permission: 'safety:view' },
  { path: '/teaching', title: '教学管理', icon: 'Reading', permission: 'teaching:view' },
  { path: '/materials', title: '耗材药剂', icon: 'Box', permission: 'material:view' },
  { path: '/efficiency', title: '效能管理', icon: 'TrendCharts', permission: 'efficiency:view' },
  { path: '/extensions', title: '扩展模块', icon: 'Connection' },
  { path: '/system', title: '系统管理', icon: 'Setting', permission: 'system:view' },
]

export const permissionsByType: Record<UserType, string[]> = {
  admin: ['dashboard:view', 'equipment:view', 'equipment:approve', 'room:view', 'room:approve', 'iot:view', 'safety:view', 'teaching:view', 'material:view', 'efficiency:view', 'system:view'],
  manager: ['dashboard:view', 'equipment:view', 'equipment:approve', 'room:view', 'room:approve', 'iot:view', 'safety:view', 'material:view', 'efficiency:view'],
  teacher: ['dashboard:view', 'equipment:view', 'room:view', 'teaching:view', 'material:view'],
  student: ['dashboard:view', 'equipment:view', 'room:view', 'teaching:view', 'material:view'],
  safety: ['dashboard:view', 'iot:view', 'safety:view'],
  leader: ['dashboard:view', 'iot:view', 'safety:view', 'efficiency:view'],
  researcher: ['dashboard:view', 'equipment:view', 'room:view'],
}

export const dashboardMetrics: Metric[] = [
  { label: '设备可用率', value: '86%', delta: '+4.2%', tone: 'good' },
  { label: '今日预约', value: 18, delta: '6 待审批', tone: 'neutral' },
  { label: '环境告警', value: 3, delta: '2 高风险', tone: 'risk' },
  { label: '低库存', value: 5, delta: '1 危化品', tone: 'warn' },
]

export const trend: TrendPoint[] = [
  { label: '07-01', value: 12 },
  { label: '07-02', value: 18 },
  { label: '07-03', value: 15 },
  { label: '07-04', value: 22 },
  { label: '07-05', value: 19 },
  { label: '07-06', value: 26 },
]

export const records: Record<string, BusinessRecord[]> = {
  equipment: [
    { id: 1, code: 'EQ-A301-001', name: '边缘计算实验箱', status: 'available', owner: '实验室管理员', updatedAt: '2026-07-06 09:20' },
    { id: 2, code: 'EQ-B402-002', name: '物联网安全网关', status: 'borrowed', owner: '任课教师', updatedAt: '2026-07-06 10:12' },
  ],
  rooms: [
    { id: 1, code: 'LAB-A301', name: '软件工程实验室A301', status: 'open', owner: '实验室管理员', updatedAt: '2026-07-06 08:30' },
    { id: 2, code: 'LAB-B402', name: '物联网安全实验室B402', status: 'open', owner: '实验室管理员', updatedAt: '2026-07-06 08:45' },
  ],
  safety: [
    { id: 1, code: 'SAFE-20260706-01', name: 'B402 VOC 超阈值', status: 'assigned', owner: '安全员', updatedAt: '2026-07-06 11:05' },
  ],
  materials: [
    { id: 1, code: 'MAT-001', name: '无水乙醇', status: 'warning', owner: '实验中心', updatedAt: '2026-07-06 09:00' },
  ],
}
```

- [ ] **Step 5: Implement API client and modules**

Create `frontend/src/api/client.ts`:

```ts
import axios from 'axios'
import type { ApiResponse } from '../types/api'

export class ApiBusinessError extends Error {
  constructor(
    message: string,
    public readonly code: number,
    public readonly traceId: string,
  ) {
    super(message)
    this.name = 'ApiBusinessError'
  }
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export function makeMockResponse<T>(data: T): ApiResponse<T> {
  return {
    code: 0,
    message: 'ok',
    data,
    traceId: `mock-${Date.now()}`,
  }
}

export function unwrapApiResponse<T>(response: ApiResponse<T>): T {
  if (response.code !== 0) {
    throw new ApiBusinessError(response.message, response.code, response.traceId)
  }
  return response.data
}

export async function mockDelay<T>(data: T, delay = 80): Promise<T> {
  return new Promise((resolve) => {
    window.setTimeout(() => resolve(data), delay)
  })
}
```

Create `frontend/src/api/modules.ts`:

```ts
import { makeMockResponse, mockDelay, unwrapApiResponse } from './client'
import { dashboardMetrics, menuItems, permissionsByType, records, trend, users } from '../mock/data'
import type { BusinessRecord, LoginRequest, LoginResult, Metric, PageResult, TrendPoint } from '../types/api'

function page<T>(items: T[], pageNumber = 1, size = 10): PageResult<T> {
  return { records: items, total: items.length, page: pageNumber, size }
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    const user = users[request.username] ?? users.admin
    const permissions = permissionsByType[user.userType]
    return mockDelay(
      unwrapApiResponse(
        makeMockResponse({
          token: `mock-token-${user.username}`,
          user,
          permissions,
          menus: menuItems.filter((item) => !item.permission || permissions.includes(item.permission)),
        }),
      ),
    )
  },
}

export const dashboardApi = {
  async metrics(): Promise<Metric[]> {
    return mockDelay(unwrapApiResponse(makeMockResponse(dashboardMetrics)))
  },
  async trend(): Promise<TrendPoint[]> {
    return mockDelay(unwrapApiResponse(makeMockResponse(trend)))
  },
}

export const businessApi = {
  async list(module: keyof typeof records): Promise<PageResult<BusinessRecord>> {
    return mockDelay(unwrapApiResponse(makeMockResponse(page(records[module] ?? []))))
  },
}
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```bash
cd frontend
npm test -- src/api/client.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add frontend/src/types frontend/src/mock frontend/src/api
git commit -m "feat(frontend): add api mock layer"
```

---

### Task 3: Auth Store And Router Guard

**Files:**
- Create: `frontend/src/stores/auth.ts`
- Create: `frontend/src/stores/app.ts`
- Create: `frontend/src/router/index.ts`
- Test: `frontend/src/stores/auth.test.ts`
- Test: `frontend/src/router/router.test.ts`

- [ ] **Step 1: Write failing auth store test**

Create `frontend/src/stores/auth.test.ts`:

```ts
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { useAuthStore } from './auth'

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('stores token, user, permissions, and menus after login', async () => {
    const auth = useAuthStore()

    await auth.login({ username: 'admin', password: 'demo' })

    expect(auth.token).toContain('mock-token-admin')
    expect(auth.user?.username).toBe('admin')
    expect(auth.permissions).toContain('system:view')
    expect(auth.menus.some((menu) => menu.path === '/system')).toBe(true)
  })

  it('clears session on logout', async () => {
    const auth = useAuthStore()
    await auth.login({ username: 'admin', password: 'demo' })

    auth.logout()

    expect(auth.token).toBe('')
    expect(auth.user).toBeNull()
  })
})
```

- [ ] **Step 2: Write failing router guard test**

Create `frontend/src/router/router.test.ts`:

```ts
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import router from './index'

describe('router guard', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('redirects unauthenticated protected routes to login', async () => {
    await router.push('/dashboard')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/login')
  })
})
```

- [ ] **Step 3: Run tests to verify they fail**

Run:

```bash
cd frontend
npm test -- src/stores/auth.test.ts src/router/router.test.ts
```

Expected: FAIL because stores and router are missing.

- [ ] **Step 4: Implement stores**

Create `frontend/src/stores/auth.ts`:

```ts
import { defineStore } from 'pinia'
import { authApi } from '../api/modules'
import type { CurrentUser, LoginRequest, MenuItem } from '../types/api'

const TOKEN_KEY = 'lab-platform-token'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) ?? '',
    user: null as CurrentUser | null,
    permissions: [] as string[],
    menus: [] as MenuItem[],
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    can: (state) => (permission: string) => state.permissions.includes(permission),
  },
  actions: {
    async login(request: LoginRequest) {
      const result = await authApi.login(request)
      this.token = result.token
      this.user = result.user
      this.permissions = result.permissions
      this.menus = result.menus
      localStorage.setItem(TOKEN_KEY, result.token)
    },
    logout() {
      this.token = ''
      this.user = null
      this.permissions = []
      this.menus = []
      localStorage.removeItem(TOKEN_KEY)
    },
  },
})
```

Create `frontend/src/stores/app.ts`:

```ts
import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: false,
  }),
  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
    },
  },
})
```

- [ ] **Step 5: Implement router**

Create `frontend/src/router/index.ts`:

```ts
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

export const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/dashboard' },
  { path: '/login', component: () => import('../views/LoginView.vue'), meta: { public: true, title: '登录' } },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      { path: 'dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: '工作台', permission: 'dashboard:view' } },
      { path: 'equipment', component: () => import('../views/BusinessListView.vue'), meta: { title: '设备管理', module: 'equipment', permission: 'equipment:view' } },
      { path: 'rooms', component: () => import('../views/BusinessListView.vue'), meta: { title: '场地预约', module: 'rooms', permission: 'room:view' } },
      { path: 'iot', component: () => import('../views/IotView.vue'), meta: { title: '环境监测', permission: 'iot:view' } },
      { path: 'safety', component: () => import('../views/BusinessListView.vue'), meta: { title: '安全管理', module: 'safety', permission: 'safety:view' } },
      { path: 'teaching', component: () => import('../views/TeachingView.vue'), meta: { title: '教学管理', permission: 'teaching:view' } },
      { path: 'materials', component: () => import('../views/BusinessListView.vue'), meta: { title: '耗材药剂', module: 'materials', permission: 'material:view' } },
      { path: 'efficiency', component: () => import('../views/EfficiencyView.vue'), meta: { title: '效能管理', permission: 'efficiency:view' } },
      { path: 'extensions', component: () => import('../views/ExtensionsView.vue'), meta: { title: '扩展模块' } },
      { path: 'system', component: () => import('../views/SystemView.vue'), meta: { title: '系统管理', permission: 'system:view' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const permission = to.meta.permission as string | undefined
  if (permission && !auth.can(permission)) {
    return { path: '/dashboard' }
  }
  return true
})

export default router
```

- [ ] **Step 6: Run tests to verify they pass**

Run:

```bash
cd frontend
npm test -- src/stores/auth.test.ts src/router/router.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add frontend/src/stores frontend/src/router
git commit -m "feat(frontend): add auth store and guarded routes"
```

---

### Task 4: Theme, Layout, And Login

**Files:**
- Create: `frontend/src/styles/theme.css`
- Create: `frontend/src/layouts/MainLayout.vue`
- Create: `frontend/src/views/LoginView.vue`
- Test: `frontend/src/views/LoginView.test.ts`

- [ ] **Step 1: Write failing login test**

Create `frontend/src/views/LoginView.test.ts`:

```ts
import { createPinia, setActivePinia } from 'pinia'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it } from 'vitest'
import LoginView from './LoginView.vue'

describe('LoginView', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('renders username and password fields', () => {
    const wrapper = mount(LoginView, {
      global: {
        stubs: ['RouterLink'],
      },
    })

    expect(wrapper.text()).toContain('智慧实验室运行及管理平台')
    expect(wrapper.find('input[placeholder="用户名"]').exists()).toBe(true)
    expect(wrapper.find('input[placeholder="密码"]').exists()).toBe(true)
  })
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd frontend
npm test -- src/views/LoginView.test.ts
```

Expected: FAIL because `LoginView.vue` is missing.

- [ ] **Step 3: Implement global theme**

Create `frontend/src/styles/theme.css`:

```css
:root {
  --lab-bg: #f6f8f4;
  --lab-surface: #ffffff;
  --lab-ink: #17342d;
  --lab-muted: #61736d;
  --lab-line: #d8e0dc;
  --lab-green: #2f7d68;
  --lab-amber: #f0b85a;
  --lab-rust: #b65f28;
  --lab-danger: #b54332;
  --lab-monitor: #111615;
  --lab-monitor-line: #2a3a35;
}

* {
  box-sizing: border-box;
}

body {
  margin: 0;
  background: var(--lab-bg);
  color: var(--lab-ink);
  font-family: "Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC", sans-serif;
}

.lab-login {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(360px, 520px) 1fr;
}

.lab-login__brand {
  background: var(--lab-ink);
  color: #fff;
  padding: 56px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.lab-login__panel {
  display: grid;
  place-items: center;
  padding: 48px;
}

.lab-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 248px 1fr;
}

.lab-shell.is-collapsed {
  grid-template-columns: 76px 1fr;
}

.lab-sidebar {
  background: var(--lab-ink);
  color: #fff;
  padding: 18px 12px;
}

.lab-main {
  min-width: 0;
}

.lab-topbar {
  height: 64px;
  background: var(--lab-surface);
  border-bottom: 1px solid var(--lab-line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.lab-content {
  padding: 22px;
}

.lab-page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
}

.lab-monitor-panel {
  background: var(--lab-monitor);
  color: #eaf5ee;
  border: 1px solid var(--lab-monitor-line);
  padding: 18px;
}

.lab-grid {
  display: grid;
  gap: 16px;
}
```

- [ ] **Step 4: Implement login and layout**

Create `frontend/src/views/LoginView.vue`:

```vue
<script setup lang="ts">
import { reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const form = reactive({ username: 'admin', password: 'demo', captcha: '2026' })

async function submit() {
  await auth.login({ username: form.username, password: form.password })
  await router.push('/dashboard')
}
</script>

<template>
  <div class="lab-login">
    <section class="lab-login__brand">
      <div>
        <p>LAB MANAGEMENT</p>
        <h1>智慧实验室运行及管理平台</h1>
      </div>
      <p>设备、场地、环境、安全、教学、耗材与效能一体化管理。</p>
    </section>
    <section class="lab-login__panel">
      <el-card style="width: 420px" shadow="never">
        <template #header>账号登录</template>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input v-model="form.username" placeholder="用户名" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" placeholder="密码" type="password" show-password />
          </el-form-item>
          <el-form-item label="验证码">
            <el-input v-model="form.captcha" placeholder="验证码" />
          </el-form-item>
          <el-button type="primary" native-type="submit" style="width: 100%">登录</el-button>
        </el-form>
      </el-card>
    </section>
  </div>
</template>
```

Create `frontend/src/layouts/MainLayout.vue`:

```vue
<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import { useAppStore } from '../stores/app'
import { useAuthStore } from '../stores/auth'

const app = useAppStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const iconMap = Icons as Record<string, unknown>
const title = computed(() => route.meta.title ?? '工作台')

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<template>
  <div class="lab-shell" :class="{ 'is-collapsed': app.sidebarCollapsed }">
    <aside class="lab-sidebar">
      <h2 v-if="!app.sidebarCollapsed">智慧实验室</h2>
      <el-menu :collapse="app.sidebarCollapsed" router background-color="#17342d" text-color="#dce8e2" active-text-color="#f0b85a">
        <el-menu-item v-for="menu in auth.menus" :key="menu.path" :index="menu.path">
          <el-icon><component :is="iconMap[menu.icon] ?? Icons.Menu" /></el-icon>
          <template #title>{{ menu.title }}</template>
        </el-menu-item>
      </el-menu>
    </aside>
    <main class="lab-main">
      <header class="lab-topbar">
        <div>
          <el-button text :icon="Icons.Fold" @click="app.toggleSidebar" />
          <strong>{{ title }}</strong>
        </div>
        <div>
          <span>{{ auth.user?.realName }}</span>
          <el-button text @click="logout">退出</el-button>
        </div>
      </header>
      <section class="lab-content">
        <RouterView />
      </section>
    </main>
  </div>
</template>
```

- [ ] **Step 5: Run test to verify it passes**

Run:

```bash
cd frontend
npm test -- src/views/LoginView.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/styles frontend/src/layouts frontend/src/views/LoginView.vue frontend/src/views/LoginView.test.ts
git commit -m "feat(frontend): add themed layout and login"
```

---

### Task 5: Reusable Components

**Files:**
- Create: `frontend/src/components/SearchPanel.vue`
- Create: `frontend/src/components/StatusTag.vue`
- Create: `frontend/src/components/MetricCard.vue`
- Create: `frontend/src/components/TrendChart.vue`
- Create: `frontend/src/components/ApprovalDialog.vue`
- Create: `frontend/src/components/PermissionButton.vue`
- Test: `frontend/src/components/StatusTag.test.ts`
- Test: `frontend/src/components/SearchPanel.test.ts`

- [ ] **Step 1: Write failing component tests**

Create `frontend/src/components/StatusTag.test.ts`:

```ts
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import StatusTag from './StatusTag.vue'

describe('StatusTag', () => {
  it('renders known status labels', () => {
    expect(mount(StatusTag, { props: { status: 'available' } }).text()).toContain('可用')
    expect(mount(StatusTag, { props: { status: 'warning' } }).text()).toContain('预警')
  })
})
```

Create `frontend/src/components/SearchPanel.test.ts`:

```ts
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import SearchPanel from './SearchPanel.vue'

describe('SearchPanel', () => {
  it('emits search and reset actions', async () => {
    const wrapper = mount(SearchPanel)

    await wrapper.get('[data-test="search"]').trigger('click')
    await wrapper.get('[data-test="reset"]').trigger('click')

    expect(wrapper.emitted('search')).toBeTruthy()
    expect(wrapper.emitted('reset')).toBeTruthy()
  })
})
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```bash
cd frontend
npm test -- src/components/StatusTag.test.ts src/components/SearchPanel.test.ts
```

Expected: FAIL because components are missing.

- [ ] **Step 3: Implement tested components**

Create `frontend/src/components/StatusTag.vue`:

```vue
<script setup lang="ts">
const props = defineProps<{ status: string }>()

const map: Record<string, { label: string; type: 'success' | 'warning' | 'danger' | 'info' | 'primary' }> = {
  available: { label: '可用', type: 'success' },
  borrowed: { label: '借用中', type: 'warning' },
  maintenance: { label: '维保', type: 'info' },
  pending: { label: '待审批', type: 'warning' },
  approved: { label: '已通过', type: 'success' },
  rejected: { label: '已驳回', type: 'danger' },
  assigned: { label: '已分派', type: 'primary' },
  warning: { label: '预警', type: 'danger' },
  open: { label: '开放', type: 'success' },
}

const item = map[props.status] ?? { label: props.status, type: 'info' as const }
</script>

<template>
  <el-tag :type="item.type" effect="light">{{ item.label }}</el-tag>
</template>
```

Create `frontend/src/components/SearchPanel.vue`:

```vue
<template>
  <el-card shadow="never" style="margin-bottom: 16px">
    <el-form inline>
      <slot />
      <el-form-item>
        <el-button data-test="search" type="primary" @click="$emit('search')">查询</el-button>
        <el-button data-test="reset" @click="$emit('reset')">重置</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>
```

- [ ] **Step 4: Implement supporting components**

Create `frontend/src/components/MetricCard.vue`:

```vue
<script setup lang="ts">
import type { Metric } from '../types/api'

defineProps<{ metric: Metric }>()
</script>

<template>
  <el-card class="metric-card" shadow="never">
    <p>{{ metric.label }}</p>
    <strong>{{ metric.value }}</strong>
    <span :class="`tone-${metric.tone}`">{{ metric.delta }}</span>
  </el-card>
</template>
```

Create `frontend/src/components/TrendChart.vue`:

```vue
<script setup lang="ts">
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { TrendPoint } from '../types/api'

const props = defineProps<{ data: TrendPoint[]; dark?: boolean }>()
const el = ref<HTMLElement>()
let chart: echarts.ECharts | null = null

function render() {
  if (!el.value) return
  chart ??= echarts.init(el.value)
  chart.setOption({
    backgroundColor: 'transparent',
    xAxis: { type: 'category', data: props.data.map((item) => item.label) },
    yAxis: { type: 'value' },
    series: [{ type: 'line', smooth: true, data: props.data.map((item) => item.value), areaStyle: {} }],
    grid: { left: 32, right: 16, top: 20, bottom: 28 },
  })
}

onMounted(render)
watch(() => props.data, render, { deep: true })
onBeforeUnmount(() => chart?.dispose())
</script>

<template>
  <div ref="el" style="height: 260px; width: 100%" />
</template>
```

Create `frontend/src/components/ApprovalDialog.vue`:

```vue
<script setup lang="ts">
import { ref } from 'vue'

defineProps<{ modelValue: boolean; title: string }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; submit: [payload: { approved: boolean; comment: string }] }>()
const comment = ref('')
</script>

<template>
  <el-dialog :model-value="modelValue" :title="title" @update:model-value="emit('update:modelValue', $event)">
    <el-input v-model="comment" type="textarea" placeholder="审批意见" />
    <template #footer>
      <el-button @click="emit('submit', { approved: false, comment })">驳回</el-button>
      <el-button type="primary" @click="emit('submit', { approved: true, comment })">通过</el-button>
    </template>
  </el-dialog>
</template>
```

Create `frontend/src/components/PermissionButton.vue`:

```vue
<script setup lang="ts">
import { useAuthStore } from '../stores/auth'

defineProps<{ permission?: string; type?: 'primary' | 'success' | 'warning' | 'danger' | 'info' }>()
const auth = useAuthStore()
</script>

<template>
  <el-button v-if="!permission || auth.can(permission)" :type="type">
    <slot />
  </el-button>
</template>
```

- [ ] **Step 5: Run tests to verify they pass**

Run:

```bash
cd frontend
npm test -- src/components/StatusTag.test.ts src/components/SearchPanel.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/components
git commit -m "feat(frontend): add reusable management components"
```

---

### Task 6: Dashboard And Generic Business Pages

**Files:**
- Create: `frontend/src/views/DashboardView.vue`
- Create: `frontend/src/views/BusinessListView.vue`
- Test: `frontend/src/views/DashboardView.test.ts`

- [ ] **Step 1: Write failing dashboard test**

Create `frontend/src/views/DashboardView.test.ts`:

```ts
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import DashboardView from './DashboardView.vue'

describe('DashboardView', () => {
  it('renders dashboard title and operational sections', async () => {
    const wrapper = mount(DashboardView, {
      global: {
        stubs: ['MetricCard', 'TrendChart'],
      },
    })

    expect(wrapper.text()).toContain('运行工作台')
    expect(wrapper.text()).toContain('待办事项')
  })
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd frontend
npm test -- src/views/DashboardView.test.ts
```

Expected: FAIL because `DashboardView.vue` is missing.

- [ ] **Step 3: Implement dashboard**

Create `frontend/src/views/DashboardView.vue`:

```vue
<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { dashboardApi } from '../api/modules'
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
import type { Metric, TrendPoint } from '../types/api'

const metrics = ref<Metric[]>([])
const trend = ref<TrendPoint[]>([])

onMounted(async () => {
  metrics.value = await dashboardApi.metrics()
  trend.value = await dashboardApi.trend()
})
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>运行工作台</h1>
        <p>设备、场地、安全、耗材与环境态势总览</p>
      </div>
    </div>
    <div class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in metrics" :key="metric.label" :metric="metric" />
    </div>
    <div class="lab-grid" style="grid-template-columns: 2fr 1fr; margin-top: 16px">
      <el-card shadow="never">
        <template #header>近 7 日预约与告警趋势</template>
        <TrendChart :data="trend" />
      </el-card>
      <el-card shadow="never">
        <template #header>待办事项</template>
        <el-timeline>
          <el-timeline-item timestamp="09:30">设备借用审批 6 项</el-timeline-item>
          <el-timeline-item timestamp="10:10">场地预约审批 4 项</el-timeline-item>
          <el-timeline-item timestamp="11:05">安全整改复核 2 项</el-timeline-item>
        </el-timeline>
      </el-card>
    </div>
  </div>
</template>
```

- [ ] **Step 4: Implement generic business list page**

Create `frontend/src/views/BusinessListView.vue`:

```vue
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { businessApi } from '../api/modules'
import SearchPanel from '../components/SearchPanel.vue'
import StatusTag from '../components/StatusTag.vue'
import type { BusinessRecord, PageResult } from '../types/api'

const route = useRoute()
const loading = ref(false)
const page = ref<PageResult<BusinessRecord>>({ records: [], total: 0, page: 1, size: 10 })
const moduleName = computed(() => (route.meta.module as 'equipment' | 'rooms' | 'safety' | 'materials') ?? 'equipment')

async function load() {
  loading.value = true
  page.value = await businessApi.list(moduleName.value)
  loading.value = false
}

onMounted(load)
watch(moduleName, load)
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>{{ route.meta.title }}</h1>
        <p>支持查询、状态查看、业务操作与审批入口。</p>
      </div>
      <PermissionButton type="primary">新增</PermissionButton>
    </div>
    <SearchPanel @search="load" @reset="load">
      <el-form-item label="关键词">
        <el-input placeholder="编号 / 名称 / 负责人" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select placeholder="全部" style="width: 140px">
          <el-option label="全部" value="" />
          <el-option label="可用" value="available" />
          <el-option label="待审批" value="pending" />
          <el-option label="预警" value="warning" />
        </el-select>
      </el-form-item>
    </SearchPanel>
    <el-card shadow="never">
      <el-table v-loading="loading" :data="page.records">
        <el-table-column prop="code" label="编号" min-width="150" />
        <el-table-column prop="name" label="名称" min-width="180" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="owner" label="负责人" width="140" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" fixed="right" width="220">
          <template #default>
            <el-button text>查看</el-button>
            <el-button text>编辑</el-button>
            <el-button text>审批</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>
```

- [ ] **Step 5: Run tests to verify they pass**

Run:

```bash
cd frontend
npm test -- src/views/DashboardView.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/views/DashboardView.vue frontend/src/views/BusinessListView.vue frontend/src/views/DashboardView.test.ts
git commit -m "feat(frontend): add dashboard and business list pages"
```

---

### Task 7: IoT, Efficiency, Teaching, Extensions, And System Pages

**Files:**
- Create: `frontend/src/views/IotView.vue`
- Create: `frontend/src/views/EfficiencyView.vue`
- Create: `frontend/src/views/TeachingView.vue`
- Create: `frontend/src/views/ExtensionsView.vue`
- Create: `frontend/src/views/SystemView.vue`
- Test: `frontend/src/views/IotView.test.ts`

- [ ] **Step 1: Write failing IoT view test**

Create `frontend/src/views/IotView.test.ts`:

```ts
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import IotView from './IotView.vue'

describe('IotView', () => {
  it('renders realtime monitoring metrics', () => {
    const wrapper = mount(IotView, {
      global: {
        stubs: ['TrendChart'],
      },
    })

    expect(wrapper.text()).toContain('实时环境看板')
    expect(wrapper.text()).toContain('PM2.5')
    expect(wrapper.text()).toContain('VOC')
  })
})
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
cd frontend
npm test -- src/views/IotView.test.ts
```

Expected: FAIL because `IotView.vue` is missing.

- [ ] **Step 3: Implement IoT page**

Create `frontend/src/views/IotView.vue`:

```vue
<script setup lang="ts">
import { trend } from '../mock/data'
import TrendChart from '../components/TrendChart.vue'

const metrics = [
  ['温度', '24.8°C'],
  ['湿度', '47%'],
  ['烟雾', '正常'],
  ['PM2.5', '37'],
  ['VOC', '预警'],
  ['用电', '12.4kW'],
]
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>实时环境看板</h1>
        <p>温湿度、烟雾、PM2.5、VOC 与用电趋势监测。</p>
      </div>
      <el-select model-value="LAB-B402" style="width: 180px">
        <el-option label="物联网安全实验室B402" value="LAB-B402" />
      </el-select>
    </div>
    <section class="lab-monitor-panel">
      <div class="lab-grid" style="grid-template-columns: repeat(6, minmax(0, 1fr))">
        <div v-for="[label, value] in metrics" :key="label">
          <p>{{ label }}</p>
          <strong>{{ value }}</strong>
        </div>
      </div>
      <TrendChart :data="trend" dark />
    </section>
  </div>
</template>
```

- [ ] **Step 4: Implement remaining route pages**

Create `frontend/src/views/EfficiencyView.vue`:

```vue
<script setup lang="ts">
import { dashboardMetrics, trend } from '../mock/data'
import MetricCard from '../components/MetricCard.vue'
import TrendChart from '../components/TrendChart.vue'
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>效能管理</h1>
        <p>设备利用率、场地利用率、安全闭环率与库存预警。</p>
      </div>
      <el-button type="primary">导出报表</el-button>
    </div>
    <div class="lab-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr))">
      <MetricCard v-for="metric in dashboardMetrics" :key="metric.label" :metric="metric" />
    </div>
    <div class="lab-monitor-panel" style="margin-top: 16px">
      <TrendChart :data="trend" dark />
    </div>
  </div>
</template>
```

Create `frontend/src/views/TeachingView.vue`:

```vue
<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>教学管理</h1>
        <p>课程、实验任务、学生提交和成绩评阅。</p>
      </div>
      <el-button type="primary">发布实验任务</el-button>
    </div>
    <el-card shadow="never">
      <el-table :data="[{ code: 'EXP-001', title: '物联网传感器采集实验', course: '软件工程实践', status: '进行中' }]">
        <el-table-column prop="code" label="任务编号" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="course" label="课程" />
        <el-table-column prop="status" label="状态" />
      </el-table>
    </el-card>
  </div>
</template>
```

Create `frontend/src/views/ExtensionsView.vue`:

```vue
<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>扩展模块</h1>
        <p>样品送检、电子记录本、科研活动、全景展示、数据对接与部署支撑。</p>
      </div>
    </div>
    <div class="lab-grid" style="grid-template-columns: repeat(3, minmax(0, 1fr))">
      <el-card v-for="item in ['样品送检', '电子记录本', '科研活动', '全景展示', '数据对接', '部署支撑']" :key="item" shadow="never">
        <h3>{{ item }}</h3>
        <p>轻量入口与代表性列表，保留后续扩展边界。</p>
      </el-card>
    </div>
  </div>
</template>
```

Create `frontend/src/views/SystemView.vue`:

```vue
<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>系统管理</h1>
        <p>用户、角色、字典、接口日志和文件资源。</p>
      </div>
      <el-button type="primary">导入用户</el-button>
    </div>
    <el-tabs>
      <el-tab-pane label="用户管理">用户列表与角色分配</el-tab-pane>
      <el-tab-pane label="角色权限">RBAC 权限概览</el-tab-pane>
      <el-tab-pane label="接口日志">开放接口调用记录</el-tab-pane>
      <el-tab-pane label="系统健康">服务节点、日志和备份记录</el-tab-pane>
    </el-tabs>
  </div>
</template>
```

- [ ] **Step 5: Run test to verify it passes**

Run:

```bash
cd frontend
npm test -- src/views/IotView.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/views/IotView.vue frontend/src/views/EfficiencyView.vue frontend/src/views/TeachingView.vue frontend/src/views/ExtensionsView.vue frontend/src/views/SystemView.vue frontend/src/views/IotView.test.ts
git commit -m "feat(frontend): add monitoring and remaining module pages"
```

---

### Task 8: Final Verification And Browser QA

**Files:**
- Modify: `frontend/src/styles/theme.css`
- Modify only files needed to fix test, build, or visual QA issues.

- [ ] **Step 1: Run full tests**

Run:

```bash
cd frontend
npm test
```

Expected: all tests PASS.

- [ ] **Step 2: Run production build**

Run:

```bash
cd frontend
npm run build
```

Expected: build completes with no TypeScript or Vite errors.

- [ ] **Step 3: Start local dev server**

Run:

```bash
cd frontend
npm run dev
```

Expected: Vite starts and prints a local URL, normally `http://localhost:5173/`.

- [ ] **Step 4: Browser QA**

Open the local URL and verify:

- Login page renders without overflow at 1366x768 and 1920x1080.
- Mock login with `admin` / `demo` enters the management layout.
- Sidebar contains the 10 documented main menu entries.
- Dashboard metric cards and trend chart render.
- Equipment, rooms, safety, and materials pages show tables and status tags.
- IoT page uses the dark monitoring panel and shows PM2.5 and VOC.
- Efficiency page includes report export entry and chart panel.
- Extensions page shows six P2 entrances.
- System page shows tabs for users, roles, logs, and health.

- [ ] **Step 5: Fix any QA defects with test-first discipline**

For each defect:

1. Add or adjust a focused failing test.
2. Run it and confirm the expected failure.
3. Make the smallest code change.
4. Run the focused test.
5. Run `npm test` and `npm run build`.

- [ ] **Step 6: Commit**

```bash
git add frontend
git commit -m "test(frontend): verify vue frontend build"
```

---

## Self-Review Notes

- Spec coverage: the plan covers app scaffold, API/mock layer, auth, route guards, layout, reusable components, dashboard, P0/P1 list pages, IoT, efficiency, teaching, P2 extensions, system management, tests, build, and browser QA.
- No unresolved open items: all tasks name concrete files, commands, expected results, and code to start from.
- Type consistency: API response, login result, menu, metric, trend, and business record types are defined before use.
- TDD order: each functional layer starts with a failing test, then minimal implementation, then verification and commit.
