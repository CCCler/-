<script setup lang="ts">
import { reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const form = reactive({ username: 'admin', password: 'demo', captcha: '2026' })

async function submit() {
  await auth.login({ username: form.username, password: form.password })
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
  await router.push(redirect)
}
</script>

<template>
  <div class="lab-login">
    <section class="lab-login__brand">
      <div>
        <p class="lab-login__eyebrow">LAB MANAGEMENT</p>
        <h1>智慧实验室运行及管理平台</h1>
      </div>
      <p>设备、场地、环境、安全、教学、耗材与效能一体化管理。</p>
    </section>
    <section class="lab-login__panel">
      <el-card class="lab-login__card" shadow="never">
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
          <el-button class="lab-login__submit" type="primary" native-type="submit" @click="submit">登录</el-button>
        </el-form>
      </el-card>
    </section>
  </div>
</template>
