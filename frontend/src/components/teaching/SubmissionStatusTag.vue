<script setup lang="ts">
const props = defineProps<{ status: string; late?: boolean }>()
type TagTone = 'success' | 'warning' | 'danger' | 'info' | 'primary'
const map: Record<string, { label: string; type: TagTone }> = {
  not_submitted: { label: '未提交', type: 'info' }, draft: { label: '草稿', type: 'info' },
  submitted: { label: '已提交', type: 'primary' }, returned: { label: '已退回', type: 'danger' },
  resubmitted: { label: '已重新提交', type: 'warning' }, reviewing: { label: '批阅中', type: 'warning' },
  reviewed: { label: '已批阅', type: 'success' }, late_submitted: { label: '迟交', type: 'danger' },
  withdrawn: { label: '已撤回', type: 'info' },
}
const item = map[props.status.toLowerCase()] ?? { label: props.status, type: 'info' as const }
</script>

<template>
  <span class="submission-status"><el-tag :type="item.type" effect="light">{{ item.label }}</el-tag><el-tag v-if="late && status !== 'late_submitted'" type="danger" effect="plain">迟交</el-tag></span>
</template>

<style scoped>.submission-status{display:inline-flex;gap:6px;align-items:center}</style>
