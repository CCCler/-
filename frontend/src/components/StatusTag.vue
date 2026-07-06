<script setup lang="ts">
const props = defineProps<{ status: string }>()

type TagType = 'success' | 'warning' | 'danger' | 'info' | 'primary'

const statusMap: Record<string, { label: string; type: TagType }> = {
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

const item = statusMap[props.status] ?? { label: props.status, type: 'info' as const }
</script>

<template>
  <el-tag :type="item.type" effect="light">{{ item.label }}</el-tag>
</template>
