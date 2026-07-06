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
      <h2 v-if="!app.sidebarCollapsed" class="lab-sidebar__title">智慧实验室</h2>
      <el-menu
        :collapse="app.sidebarCollapsed"
        router
        background-color="#17342d"
        text-color="#dce8e2"
        active-text-color="#f0b85a"
      >
        <el-menu-item v-for="menu in auth.menus" :key="menu.path" :index="menu.path">
          <el-icon>
            <component :is="iconMap[menu.icon] ?? Icons.Menu" />
          </el-icon>
          <template #title>{{ menu.title }}</template>
        </el-menu-item>
      </el-menu>
    </aside>
    <main class="lab-main">
      <header class="lab-topbar">
        <div class="lab-topbar__left">
          <el-button text :icon="Icons.Fold" aria-label="切换侧边栏" @click="app.toggleSidebar" />
          <strong class="lab-topbar__title">{{ title }}</strong>
        </div>
        <div class="lab-topbar__right">
          <span class="lab-topbar__user">{{ auth.user?.realName }}</span>
          <el-button text @click="logout">退出</el-button>
        </div>
      </header>
      <section class="lab-content">
        <RouterView />
      </section>
    </main>
  </div>
</template>
