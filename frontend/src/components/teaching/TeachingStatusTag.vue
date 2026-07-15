<script setup lang="ts">
const props = defineProps<{ status: string }>()

type TagTone = 'success' | 'warning' | 'danger' | 'info' | 'primary'
const map: Record<string, { label: string; type: TagTone }> = {
  draft: { label: '草稿', type: 'info' }, published: { label: '已发布', type: 'primary' },
  in_progress: { label: '进行中', type: 'warning' }, closed: { label: '已关闭', type: 'danger' },
  archived: { label: '已归档', type: 'info' }, cancelled: { label: '已取消', type: 'info' },
  pending: { label: '待审批', type: 'warning' }, approved: { label: '已通过', type: 'success' },
  in_use: { label: '使用中', type: 'primary' }, completed: { label: '已完成', type: 'success' },
  not_started: { label: '未开始', type: 'info' }, planned: { label: '待开始', type: 'info' },
  ready: { label: '已就绪', type: 'primary' }, running: { label: '进行中', type: 'warning' },
  suspended: { label: '已暂停', type: 'warning' }, interrupted: { label: '已中断', type: 'danger' },
  terminated: { label: '已终止', type: 'danger' },
  rejected: { label: '已驳回', type: 'danger' },
}
const item = map[props.status.toLowerCase()] ?? { label: props.status, type: 'info' as const }
</script>

<template><el-tag :type="item.type" effect="light">{{ item.label }}</el-tag></template>
