<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const form = reactive({ username: '', password: '' })
const loading = ref(false)

async function submit() {
  if (loading.value) return
  loading.value = true
  try {
    await auth.login({ username: form.username, password: form.password })
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.push(redirect)
  } catch (error) {
    const message = error instanceof Error ? error.message : '登录失败，请检查账号密码和后端服务'
    ElMessage.error(message || '登录失败，请检查账号密码和后端服务')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="lab-login">
    <div class="lab-login__motion" aria-hidden="true">
      <span class="lab-login__line lab-login__line--one" />
      <span class="lab-login__line lab-login__line--two" />
      <span class="lab-login__line lab-login__line--three" />
    </div>
    <section class="lab-login__brand">
      <div class="lab-login__brand-main">
        <div class="lab-login__mark">HD</div>
        <p class="lab-login__eyebrow">LAB MANAGEMENT</p>
        <h1>智慧实验室运行及管理平台</h1>
      </div>
      <p class="lab-login__brand-copy">设备、场地、环境、安全、教学、耗材与效能一体化管理。</p>
    </section>
    <section class="lab-login__panel">
      <el-card class="lab-login__card" shadow="never">
        <template #header>
          <div class="lab-login__card-head">
            <p>Welcome back</p>
            <strong>账号登录</strong>
          </div>
        </template>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="Icons.User" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" placeholder="密码" type="password" show-password :prefix-icon="Icons.Lock" />
          </el-form-item>
          <el-button class="lab-login__submit" type="primary" native-type="submit" :loading="loading" :icon="Icons.Right">
            登录
          </el-button>
        </el-form>
      </el-card>
    </section>
  </div>
</template>
