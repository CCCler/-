<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { http } from '../api/client'

const route = useRoute()
const loading = ref(true)
const sample = ref<any>(null)

onMounted(async () => {
  try {
    const sampleNo = route.params.sampleNo as string
    const res = await http.get('/samples/' + encodeURIComponent(sampleNo) + '/full-detail')
    if (res.data?.code === 0) {
      sample.value = res.data.data
    }
  } catch (e) {
    console.error('加载样品信息失败', e)
  } finally {
    loading.value = false
  }
})

function previewImage(path: string) {
  window.open('/api/eln/files/' + encodeURIComponent(path.trim()), '_blank')
}
</script>

<template>
  <div style="max-width: 680px; margin: 0 auto; padding: 20px 16px 40px;">
    <div v-if="loading" style="text-align: center; padding: 60px 0;">
      <p>加载中...</p>
    </div>

    <template v-else-if="sample">
      <h2 style="margin: 0 0 4px;">样品详情</h2>
      <p style="margin: 0 0 20px; color: #909399; font-size: 14px;">{{ sample.sampleNo }}</p>

      <div style="background: #f5f7fa; border-radius: 10px; padding: 16px; margin-bottom: 16px;">
        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px; font-size: 14px;">
          <div><span style="color: #909399;">样品名称</span><br/><strong>{{ sample.sampleName }}</strong></div>
          <div><span style="color: #909399;">样品类型</span><br/><strong>{{ (sample.sampleType || '').replaceAll(' > ', ' - ') }}</strong></div>
          <div><span style="color: #909399;">送检项目</span><br/><strong>{{ sample.inspectionItem || '-' }}</strong></div>
          <div><span style="color: #909399;">危险等级</span><br/><strong>{{ sample.dangerLevel || '-' }}</strong></div>
          <div style="grid-column: span 2;"><span style="color: #909399;">保存条件</span><br/><strong>{{ (sample.storageCondition || '').replaceAll(' > ', ' - ') || '-' }}</strong></div>
          <div><span style="color: #909399;">所属实验</span><br/><strong>{{ sample.experiment || '-' }}</strong></div>
          <div><span style="color: #909399;">实验人员</span><br/><strong>{{ sample.experimentPersonnel || sample.ownerName || '-' }}</strong></div>
          <div><span style="color: #909399;">实验室</span><br/><strong>{{ sample.labRoom || '-' }}</strong></div>
          <div><span style="color: #909399;">实验日期</span><br/><strong>{{ sample.experimentDate || '-' }}</strong></div>
          <div><span style="color: #909399;">提交人</span><br/><strong>{{ sample.ownerName || '-' }}</strong></div>
          <div><span style="color: #909399;">登记时间</span><br/><strong>{{ sample.createdAt || '-' }}</strong></div>
          <div v-if="sample.imageUrl" style="grid-column: span 2;">
            <span style="color: #909399;">样品图片</span>
            <div style="display: flex; flex-wrap: wrap; gap: 8px; margin-top: 6px;">
              <img
                v-for="(img, idx) in sample.imageUrl.split(',').filter(Boolean)"
                :key="idx"
                :src="'/api/eln/files/' + encodeURIComponent(img.trim())"
                :alt="img.trim()"
                style="width: 120px; height: 90px; object-fit: cover; border-radius: 6px; border: 1px solid #e4e7ed; cursor: pointer;"
                @click="previewImage(img)"
              />
            </div>
          </div>
        </div>
      </div>

      <div v-if="sample.applications?.length">
        <h4 style="margin: 16px 0 8px;">送检申请</h4>
        <div v-for="(a, i) in sample.applications" :key="i"
             style="background: #f5f7fa; border-radius: 8px; padding: 12px; margin-bottom: 8px; font-size: 13px;">
          <div><span style="color: #909399;">申请编号：</span>{{ a.applicationNo }}</div>
          <div><span style="color: #909399;">检测项目：</span>{{ a.inspectionItem }}</div>
          <div><span style="color: #909399;">申请时间：</span>{{ a.createdAt }}</div>
        </div>
      </div>

      <div v-if="sample.tasks?.length">
        <h4 style="margin: 16px 0 8px;">检测任务</h4>
        <div v-for="(t, i) in sample.tasks" :key="i"
             style="background: #f5f7fa; border-radius: 8px; padding: 12px; margin-bottom: 8px; font-size: 13px;">
          <div><span style="color: #909399;">任务编号：</span>{{ t.taskNo }}</div>
          <div><span style="color: #909399;">状态：</span>{{ t.status === 'pending' ? '待分派' : t.status === 'assigned' ? '已分派' : t.status === 'completed' ? '已完成' : t.status }}</div>
          <div><span style="color: #909399;">检测人员：</span>{{ t.assignee || '-' }}</div>
          <div><span style="color: #909399;">排期日期：</span>{{ t.scheduleDate || '-' }}</div>
        </div>
      </div>

      <div v-if="sample.reports?.length">
        <h4 style="margin: 16px 0 8px;">检测报告</h4>
        <div v-for="(r, i) in sample.reports" :key="i"
             style="background: #f5f7fa; border-radius: 8px; padding: 12px; margin-bottom: 8px; font-size: 13px;">
          <div><span style="color: #909399;">报告编号：</span>{{ r.reportNo }}</div>
          <div><span style="color: #909399;">检测结论：</span>{{ r.conclusion }}</div>
          <div v-if="r.attachmentUrl">
            <span style="color: #909399;">附件：</span>
            <span v-for="(file, idx) in r.attachmentUrl.split(',').filter(Boolean)" :key="idx">
              <a href="#" @click.prevent="previewImage(file)" style="color: #409eff; text-decoration: none;">{{ file.trim() }}</a>
              <span v-if="idx < r.attachmentUrl.split(',').filter(Boolean).length - 1">, </span>
            </span>
          </div>
          <div><span style="color: #909399;">归档时间：</span>{{ r.archivedAt }}</div>
        </div>
      </div>
    </template>

    <div v-else style="text-align: center; padding: 60px 0; color: #909399;">
      <p>未找到样品信息</p>
    </div>
  </div>
</template>
