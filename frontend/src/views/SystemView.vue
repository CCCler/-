<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { systemApi } from '../api/modules'

const users = ref<Record<string, unknown>[]>([])
const roles = ref<Record<string, unknown>[]>([])
const permissions = ref<Record<string, unknown>[]>([])
const apiLogs = ref<Record<string, unknown>[]>([])
const health = ref<Record<string, unknown>>({})

onMounted(async () => {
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
})
</script>

<template>
  <div>
    <div class="lab-page-header">
      <div>
        <h1>系统管理</h1>
        <p>用户、角色、权限、接口日志和系统健康信息。</p>
      </div>
      <el-button type="primary">导入用户</el-button>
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
  </div>
</template>
