<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import LoginCharacterStage from '../components/LoginCharacterStage.vue'
import { authApi } from '../api/modules'
import type { RegisterPayload } from '../types/api'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive<RegisterPayload>({
  username: '',
  realName: '',
  phone: '',
  email: '',
  password: '',
  confirmPassword: '',
})

const rules: FormRules<RegisterPayload> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [
    {
      pattern: /^$|^1[3-9]\d{9}$/,
      message: '请输入正确的手机号',
      trigger: 'blur',
    },
  ],
  email: [
    {
      type: 'email',
      message: '请输入正确的邮箱',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

async function submit() {
  if (loading.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await authApi.register({
      ...form,
      username: form.username.trim(),
      realName: form.realName.trim(),
      phone: form.phone?.trim() || undefined,
      email: form.email?.trim() || undefined,
    })
    ElMessage.success('注册成功，请登录')
    await router.push('/login')
  } catch (error) {
    const message = error instanceof Error ? error.message : '注册失败，请稍后重试'
    ElMessage.error(message || '注册失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="lab-login">
    <section class="lab-login__brand">
      <div class="lab-login__brand-main">
        <div class="lab-login__mark">HD</div>
        <p class="lab-login__eyebrow">ACCOUNT REGISTER</p>
        <h1>智慧实验室运行及管理平台</h1>
      </div>
      <LoginCharacterStage />
      <p class="lab-login__brand-copy">注册账号默认为学生账号，教师、管理员、安全员等角色需由系统管理员分配。</p>
    </section>

    <section class="lab-login__panel">
      <el-card class="lab-login__card lab-register__card lab-auth-border-trail" shadow="never">
        <template #header>
          <div class="lab-login__card-head">
            <p>Create account</p>
            <strong>用户注册</strong>
          </div>
        </template>

        <el-alert
          class="lab-register__notice"
          title="注册账号默认为学生账号，教师、管理员、安全员等角色需由系统管理员分配。"
          type="info"
          :closable="false"
        />

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="Icons.User" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" placeholder="请输入真实姓名" :prefix-icon="Icons.Postcard" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="可选" :prefix-icon="Icons.Iphone" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" placeholder="可选" :prefix-icon="Icons.Message" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" placeholder="至少 6 位" type="password" show-password :prefix-icon="Icons.Lock" />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" placeholder="请再次输入密码" type="password" show-password :prefix-icon="Icons.Lock" />
          </el-form-item>
          <el-button class="lab-login__submit" type="primary" native-type="submit" :loading="loading" :icon="Icons.Right">
            注册
          </el-button>
          <div class="lab-auth-switch">
            <span>已有账号？</span>
            <router-link to="/login">返回登录</router-link>
          </div>
        </el-form>
      </el-card>
    </section>
  </div>
</template>

