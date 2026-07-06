<script setup lang="ts">
import { ref } from 'vue'

defineProps<{ modelValue: boolean; title: string }>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submit: [payload: { approved: boolean; comment: string }]
}>()

const comment = ref('')
</script>

<template>
  <el-dialog :model-value="modelValue" :title="title" @update:model-value="emit('update:modelValue', $event)">
    <el-input v-model="comment" type="textarea" placeholder="审批意见" />
    <template #footer>
      <el-button data-test="reject" @click="emit('submit', { approved: false, comment })">驳回</el-button>
      <el-button data-test="approve" type="primary" @click="emit('submit', { approved: true, comment })">
        通过
      </el-button>
    </template>
  </el-dialog>
</template>
