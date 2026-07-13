<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LoginCharacterStage from '../components/LoginCharacterStage.vue'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const focusTarget = ref<'username' | 'password' | null>(null)
const isPeekingPassword = ref(false)
const loginMood = ref<'idle' | 'success' | 'error'>('idle')
let passwordPeekTimer: ReturnType<typeof window.setTimeout> | undefined
let moodTimer: ReturnType<typeof window.setTimeout> | undefined

function clearPasswordPeekTimer() {
  if (!passwordPeekTimer) return
  window.clearTimeout(passwordPeekTimer)
  passwordPeekTimer = undefined
}

function clearMoodTimer() {
  if (!moodTimer) return
  window.clearTimeout(moodTimer)
  moodTimer = undefined
}

function resetFocus(target: 'username' | 'password') {
  if (focusTarget.value === target) {
    focusTarget.value = null
  }
}

function setTransientMood(mood: 'success' | 'error', duration = 900) {
  clearMoodTimer()
  loginMood.value = mood
  moodTimer = window.setTimeout(() => {
    loginMood.value = 'idle'
    moodTimer = undefined
  }, duration)
}

function triggerPasswordPeek() {
  clearPasswordPeekTimer()
  isPeekingPassword.value = true
  passwordPeekTimer = window.setTimeout(() => {
    isPeekingPassword.value = false
    passwordPeekTimer = undefined
  }, 720)
}

function handlePasswordPointerDown(event: PointerEvent) {
  const target = event.target instanceof Element ? event.target : null
  if (!target?.closest('.el-input__password, .el-input__suffix')) return
  triggerPasswordPeek()
}

function waitForSuccessMood() {
  return new Promise((resolve) => {
    window.setTimeout(resolve, 320)
  })
}

async function submit() {
  if (loading.value) return
  loading.value = true
  clearMoodTimer()
  loginMood.value = 'idle'
  try {
    const result = await auth.login({ username: form.username, password: form.password })
    if (result.requiresFaceVerification) {
      await router.push('/face-verify')
      return
    }
    setTransientMood('success', 700)
    await waitForSuccessMood()
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.push(redirect)
  } catch (error) {
    setTransientMood('error')
    const message = error instanceof Error ? error.message : '登录失败，请检查账号密码和后端服务'
    ElMessage.error(message || '登录失败，请检查账号密码和后端服务')
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  clearPasswordPeekTimer()
  clearMoodTimer()
})
</script>

<template>
  <div class="lab-login">
    <section class="lab-login__brand">
      <div class="lab-login__brand-main">
        <div class="lab-login__mark">HD</div>
        <p class="lab-login__eyebrow">LAB MANAGEMENT</p>
        <h1>智慧实验室运行及管理平台</h1>
      </div>
      <LoginCharacterStage
        :focus-target="focusTarget"
        :is-peeking-password="isPeekingPassword"
        :login-mood="loginMood"
      />
      <p class="lab-login__brand-copy">设备、场地、环境、安全、教学、耗材与效能一体化管理。</p>
    </section>
    <section class="lab-login__panel">
      <el-card class="lab-login__card lab-auth-border-trail" shadow="never">
        <template #header>
          <div class="lab-login__card-head">
            <p>Welcome back</p>
            <strong>账号登录</strong>
          </div>
        </template>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <div class="lab-login__input-field" @focusin="focusTarget = 'username'" @focusout="resetFocus('username')">
              <el-input v-model="form.username" placeholder="用户名" :prefix-icon="Icons.User" />
            </div>
          </el-form-item>
          <el-form-item label="密码">
            <div
              class="lab-login__input-field lab-login__password-field"
              @focusin="focusTarget = 'password'"
              @focusout="resetFocus('password')"
              @pointerdown.capture="handlePasswordPointerDown"
            >
              <el-input
                v-model="form.password"
                placeholder="密码"
                type="password"
                show-password
                :prefix-icon="Icons.Lock"
              />
            </div>
          </el-form-item>
          <el-button class="lab-login__submit" type="primary" native-type="submit" :loading="loading" :icon="Icons.Right">
            登录
          </el-button>
          <div class="lab-auth-switch">
            <span>还没有账号？</span>
            <router-link to="/register">立即注册</router-link>
          </div>
        </el-form>
      </el-card>
    </section>
  </div>
</template>
