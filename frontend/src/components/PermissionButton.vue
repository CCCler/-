<script setup lang="ts">
import { useAuthStore } from '../stores/auth'

defineProps<{
  permission?: string
  type?: 'primary' | 'success' | 'warning' | 'danger' | 'info'
}>()

const auth = useAuthStore()
</script>

<template>
  <el-button v-if="!permission || auth.can(permission)" :type="type">
    <slot />
  </el-button>
</template>
