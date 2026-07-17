<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import PermissionButton from '../../components/PermissionButton.vue'
import SubmissionStatusTag from '../../components/teaching/SubmissionStatusTag.vue'
import { teachingApi } from '../../api/teaching'
import { saveBlobAsFile } from '../../utils/download'
import { useAuthStore } from '../../stores/auth'
import type { ReviewDetail, SubmissionFile, TeachingSubmissionDetail } from '../../types/teaching'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const submissionId = Number(route.params.id)

const loading = ref(false)
const actionLoading = ref(false)
const error = ref('')
const submission = ref<TeachingSubmissionDetail>()
const review = ref<ReviewDetail>()
const form = reactive({ score: 0, comment: '', reason: '' })

const canManage = computed(() => auth.can('teaching:review:manage'))
const isReviewed = computed(() => submission.value?.status === 'reviewed')
const canSubmitReview = computed(() =>
  canManage.value && ['submitted', 'resubmitted', 'late_submitted', 'reviewing', 'reviewed'].includes(submission.value?.status || ''),
)
const submitButtonText = computed(() => (isReviewed.value ? '修改评分' : '提交评分'))
const submissionStatusLabels: Record<string, string> = {
  not_submitted: '未提交',
  draft: '草稿',
  submitted: '已提交',
  returned: '已退回',
  resubmitted: '重新提交',
  reviewing: '批阅中',
  reviewed: '已批阅',
  late_submitted: '迟交',
  withdrawn: '已撤回',
}
const submissionStatusLabel = (status: string) => submissionStatusLabels[status] ?? status

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [submissionResult, reviewResult] = await Promise.allSettled([
      teachingApi.getSubmission(submissionId),
      teachingApi.getReview(submissionId),
    ])
    if (submissionResult.status === 'fulfilled') submission.value = submissionResult.value
    if (reviewResult.status === 'fulfilled') {
      review.value = reviewResult.value
      form.score = review.value.score ?? 0
      form.comment = review.value.comment ?? ''
      form.reason = ''
    }
    if (!submission.value && !review.value) throw new Error('无法访问该提交记录')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '批阅工作台加载失败'
  } finally {
    loading.value = false
  }
}

async function submitReview() {
  if (actionLoading.value) return
  if (!review.value || form.score < 0 || form.score > review.value.totalScore) {
    return ElMessage.warning(`分数范围应为 0-${review.value?.totalScore ?? 0}`)
  }
  if (!canSubmitReview.value) return ElMessage.warning('当前提交状态不允许评分')
  if (isReviewed.value && !form.reason.trim()) return ElMessage.warning('修改已批阅成绩时必须填写修改理由')

  actionLoading.value = true
  try {
    review.value = await teachingApi.completeReview(submissionId, {
      score: form.score,
      comment: form.comment,
      reason: form.reason,
      items: [],
    })
    ElMessage.success(isReviewed.value ? '评分已修改' : '评分已提交')
    await load()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '提交评分失败')
  } finally {
    actionLoading.value = false
  }
}

async function downloadAttachment(file: SubmissionFile) {
  try {
    const blob = await teachingApi.downloadSubmissionFile(submissionId, file.fileId)
    saveBlobAsFile(blob, file.fileName)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '附件下载失败')
  }
}

onMounted(load)
</script>

<template>
  <section class="teaching-page review-page" data-test="teaching-review-page">
    <header class="lab-page-header">
      <div>
        <p class="teaching-page__eyebrow">Review Station / {{ submissionId }}</p>
        <h1>{{ isReviewed ? '修改实验报告评分' : '教师评分工作台' }}</h1>
        <p>{{ submission?.taskTitle || review?.taskTitle }} · {{ submission?.studentName || review?.studentName }}</p>
      </div>
      <el-button @click="router.back()">返回</el-button>
    </header>

    <div v-if="error" class="teaching-error">
      {{ error }}
      <el-button link @click="load">重试</el-button>
    </div>

    <div v-loading="loading" class="review-layout">
      <main class="teaching-panel">
        <div class="teaching-panel__head">
          <h2>实验报告</h2>
          <SubmissionStatusTag v-if="submission" :status="submission.status" :late="submission.late" />
        </div>
        <div class="report-sheet">{{ submission?.content || '暂无报告正文' }}</div>
        <el-divider>附件</el-divider>
        <div class="file-list">
          <div v-for="file in submission?.files" :key="file.id" class="review-file-item">
            <span>{{ file.fileName }}</span>
            <el-button link type="primary" data-test="download-submission-file" @click="downloadAttachment(file)">下载</el-button>
          </div>
          <span v-if="!submission?.files.length" class="teaching-muted">暂无附件</span>
        </div>
        <el-divider>历史版本</el-divider>
        <el-timeline>
          <el-timeline-item v-for="item in submission?.history" :key="item.id" :timestamp="item.submittedAt">
            V{{ item.versionNo }} · {{ submissionStatusLabel(item.status) }}
          </el-timeline-item>
        </el-timeline>
      </main>

      <aside class="teaching-panel score-panel">
        <div class="teaching-panel__head">
          <h2>评分与评价</h2>
          <span class="teaching-muted">满分 {{ review?.totalScore ?? '--' }}</span>
        </div>
        <div class="score-panel__body">
          <el-alert
            v-if="isReviewed"
            class="review-alert"
            type="warning"
            :closable="false"
            title="该报告已完成评分。再次提交会作为成绩修改记录，必须填写修改理由。"
          />
          <el-form label-position="top">
            <el-form-item label="得分">
              <el-input-number v-model="form.score" :min="0" :max="review?.totalScore || 100" :precision="1" style="width: 100%" />
            </el-form-item>
            <el-form-item label="评价">
              <el-input v-model="form.comment" type="textarea" :rows="7" maxlength="1000" show-word-limit />
            </el-form-item>
            <el-form-item :label="isReviewed ? '修改理由' : '备注'" :required="isReviewed">
              <el-input v-model="form.reason" :placeholder="isReviewed ? '修改已批阅成绩时必填' : '可选'" />
            </el-form-item>
          </el-form>
          <div class="teaching-actions">
            <PermissionButton
              v-if="canSubmitReview"
              permission="teaching:review:manage"
              :type="isReviewed ? 'warning' : 'success'"
              :loading="actionLoading"
              data-test="complete-review"
              @click="submitReview"
            >
              {{ submitButtonText }}
            </PermissionButton>
          </div>
          <p v-if="!canManage" class="teaching-muted">当前账号仅可查看评分结果。</p>
        </div>
      </aside>
    </div>
  </section>
</template>

<style scoped>
@import '../../styles/teaching.css';
.review-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(320px, 0.7fr);
  gap: 18px;
  align-items: start;
}
.report-sheet {
  min-height: 280px;
  padding: 28px;
  white-space: pre-wrap;
  line-height: 1.9;
  color: #2f4941;
}
.file-list {
  padding: 0 20px 16px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.review-file-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border: 1px solid rgba(43, 118, 98, 0.2);
  border-radius: 8px;
  color: #2f4941;
}
.score-panel {
  position: sticky;
  top: 16px;
}
.score-panel__body {
  padding: 20px;
}
.review-alert {
  margin-bottom: 14px;
}
@media (max-width: 960px) {
  .review-layout {
    grid-template-columns: 1fr;
  }
  .score-panel {
    position: static;
  }
}
</style>
