<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { useAuthStore } from '../../stores/auth'
import type { ReviewDetail, TeachingSubmissionDetail } from '../../types/teaching'

const route = useRoute(); const router = useRouter(); const auth = useAuthStore(); const submissionId = Number(route.params.id)
const loading = ref(false); const error = ref(''); const submission = ref<TeachingSubmissionDetail>(); const review = ref<ReviewDetail>()
const form = reactive({ score: 0, comment: '', reason: '' }); const canManage = computed(() => auth.can('teaching:review:manage'))
async function load() {
  loading.value = true; error.value = ''
  try {
    const [submissionResult, reviewResult] = await Promise.allSettled([teachingApi.getSubmission(submissionId), teachingApi.getReview(submissionId)])
    if (submissionResult.status === 'fulfilled') submission.value = submissionResult.value
    if (reviewResult.status === 'fulfilled') { review.value = reviewResult.value; form.score = review.value.score ?? 0; form.comment = review.value.comment ?? '' }
    if (!submission.value && !review.value) throw new Error('无法访问该提交记录')
  } catch (e) { error.value = e instanceof Error ? e.message : '批阅工作台加载失败' } finally { loading.value = false }
}
async function start() {
  if (!submission.value) return
  try { review.value = await teachingApi.startReview(submissionId, submission.value.currentVersion); ElMessage.success('已进入批阅'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '开始批阅失败') }
}
async function complete() {
  if (!review.value || form.score < 0 || form.score > review.value.totalScore) return ElMessage.warning(`分数范围应为 0-${review.value?.totalScore ?? 0}`)
  try { review.value = await teachingApi.completeReview(submissionId, { score: form.score, comment: form.comment, reason: form.reason, items: [] }); ElMessage.success('批阅已完成'); await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '完成批阅失败') }
}
onMounted(load)
</script>

<template>
  <section class="teaching-page review-page" data-test="teaching-review-page">
    <header class="lab-page-header"><div><p class="teaching-page__eyebrow">Review Station / {{ submissionId }}</p><h1>教师批阅工作台</h1><p>{{ submission?.taskTitle || review?.taskTitle }} · {{ submission?.studentName || review?.studentName }}</p></div><el-button @click="router.back()">返回</el-button></header>
    <div v-if="error" class="teaching-error">{{ error }} <el-button link @click="load">重试</el-button></div>
    <div v-loading="loading" class="review-layout">
      <main class="teaching-panel"><div class="teaching-panel__head"><h2>实验报告</h2><SubmissionStatusTag v-if="submission" :status="submission.status" :late="submission.late" /></div><div class="report-sheet">{{ submission?.content || '暂无报告正文' }}</div><el-divider>附件</el-divider><div class="file-list"><el-tag v-for="file in submission?.files" :key="file.id" effect="plain">{{ file.fileName }}</el-tag><span v-if="!submission?.files.length" class="teaching-muted">暂无附件</span></div><el-divider>历史版本</el-divider><el-timeline><el-timeline-item v-for="item in submission?.history" :key="item.id" :timestamp="item.submittedAt">V{{ item.versionNo }} · {{ item.status }}</el-timeline-item></el-timeline></main>
      <aside class="teaching-panel score-panel"><div class="teaching-panel__head"><h2>评分与评价</h2><span class="teaching-muted">满分 {{ review?.totalScore ?? '--' }}</span></div><div class="score-panel__body"><el-form label-position="top"><el-form-item label="得分"><el-input-number v-model="form.score" :min="0" :max="review?.totalScore || 100" :precision="1" style="width:100%" /></el-form-item><el-form-item label="评价"><el-input v-model="form.comment" type="textarea" :rows="7" maxlength="1000" show-word-limit /></el-form-item><el-form-item label="成绩变更原因"><el-input v-model="form.reason" placeholder="再次批阅或改分时填写" /></el-form-item></el-form><div class="teaching-actions"><PermissionButton v-if="canManage && ['submitted','resubmitted'].includes(submission?.status || '')" permission="teaching:review:manage" type="primary" data-test="start-review" @click="start">开始批阅</PermissionButton><PermissionButton v-if="canManage && ['reviewing','reviewed'].includes(submission?.status || '')" permission="teaching:review:manage" type="success" data-test="complete-review" @click="complete">完成批阅</PermissionButton></div><p v-if="!canManage" class="teaching-muted">当前账号仅可查看批阅结果。</p></div></aside>
    </div>
  </section>
</template>

<style scoped>@import '../../styles/teaching.css';.review-layout{display:grid;grid-template-columns:minmax(0,1.6fr) minmax(320px,.7fr);gap:18px;align-items:start}.report-sheet{min-height:280px;padding:28px;white-space:pre-wrap;line-height:1.9;color:#2f4941}.file-list{padding:0 20px 16px;display:flex;gap:8px;flex-wrap:wrap}.score-panel{position:sticky;top:16px}.score-panel__body{padding:20px}@media(max-width:960px){.review-layout{grid-template-columns:1fr}.score-panel{position:static}}</style>
