<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import { systemApi } from '../api/modules'

const users = ref<Record<string, unknown>[]>([])
const roles = ref<Record<string, unknown>[]>([])
const permissions = ref<Record<string, unknown>[]>([])
const apiLogs = ref<Record<string, unknown>[]>([])
const health = ref<Record<string, unknown>>({})
const createVisible = ref(false)
const actionLoading = ref(false)

const userForm = reactive({
  username: '',
  realName: '',
  dept: '',
  phone: '',
  email: '',
  userType: 'teacher',
})

async function loadSystemData() {
  const [nextUsers, nextRoles, nextPermissions, nextApiLogs, nextHealth] = await Promise.all([
    systemApi.users(),
    systemApi.roles(),
    systemApi.permissions(),
    systemApi.apiLogs(),
    systemApi.health(),
  ])
  users.value = nextUsers
  roles.value = nextRoles
  permissions.value = nextPermissions
  apiLogs.value = nextApiLogs
  health.value = nextHealth
}

function openCreateUser() {
  userForm.username = ''
  userForm.realName = ''
  userForm.dept = ''
  userForm.phone = ''
  userForm.email = ''
  userForm.userType = 'teacher'
  createVisible.value = true
}

async function submitCreateUser() {
  actionLoading.value = true
  try {
    await systemApi.createUser({ ...userForm })
    ElMessage.success('用户已新增，默认密码为 123456')
    createVisible.value = false
    users.value = await systemApi.users()
  } finally {
    actionLoading.value = false
  }
}

onMounted(loadSystemData)
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>系统管理</h1>
        <p>用户、角色、权限、接口日志和系统健康信息。</p>
      </div>
      <el-button class="system-create-user" type="primary" @click="openCreateUser">新增用户</el-button>
    </div>

    <el-tabs>
      <el-tab-pane label="用户管理">
        <el-table :data="users">
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="realName" label="姓名" />
          <el-table-column prop="dept" label="部门" />
          <el-table-column prop="status" label="状态" />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="角色权限">
        <div class="lab-grid" style="grid-template-columns: repeat(2, minmax(0, 1fr))">
          <el-table :data="roles">
            <el-table-column prop="roleCode" label="角色编码" />
            <el-table-column prop="roleName" label="角色名称" />
          </el-table>
          <el-table :data="permissions">
            <el-table-column prop="permissionCode" label="权限编码" />
            <el-table-column prop="permissionName" label="权限名称" />
          </el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="接口日志">
        <el-table :data="apiLogs">
          <el-table-column prop="method" label="方法" />
          <el-table-column prop="path" label="路径" />
          <el-table-column prop="status" label="状态码" />
          <el-table-column prop="operator" label="操作人" />
          <el-table-column prop="createdAt" label="时间" />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="系统健康">
        <el-descriptions :column="1" border>
          <el-descriptions-item v-for="(value, key) in health" :key="key" :label="String(key)">
            {{ value }}
          </el-descriptions-item>
        </el-descriptions>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="createVisible" class="system-user-dialog" title="新增用户" width="520px">
      <el-form label-width="90px">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" placeholder="teacher_new" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="userForm.realName" placeholder="新教师" />
        </el-form-item>
        <el-form-item label="部门">
          <el-input v-model="userForm.dept" placeholder="实验中心" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="userForm.phone" placeholder="可选" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="userForm.email" placeholder="可选" />
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="userForm.userType" style="width: 100%">
            <el-option label="教师" value="teacher" />
            <el-option label="学生" value="student" />
            <el-option label="管理员" value="admin" />
            <el-option label="实验室管理员" value="manager" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button class="system-user-submit" type="primary" :loading="actionLoading" @click="submitCreateUser">
          提交
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>
