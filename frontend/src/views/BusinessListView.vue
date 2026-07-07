<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { businessApi } from '../api/modules'
import PermissionButton from '../components/PermissionButton.vue'
import SearchPanel from '../components/SearchPanel.vue'
import StatusTag from '../components/StatusTag.vue'
import type { BusinessRecord, PageResult } from '../types/api'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'

const route = useRoute()
const loading = ref(false)
const page = ref<PageResult<BusinessRecord>>({ records: [], total: 0, page: 1, size: 10 })
const moduleName = computed(() => (route.meta.module as BusinessModule | undefined) ?? 'equipment')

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
        <el-table-column label="操作" fixed="right" width="260">
          <template #default>
            <div class="business-actions">
              <el-button plain size="small" type="primary" :icon="Icons.View">查看</el-button>
              <el-button plain size="small" type="primary" :icon="Icons.EditPen">编辑</el-button>
              <el-button plain size="small" type="warning" :icon="Icons.Finished">审批</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>
