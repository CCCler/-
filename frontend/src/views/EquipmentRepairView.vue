<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { equipmentApi } from '../api/modules'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const form = reactive({
  faultDesc: '',
  priority: 'normal' as 'normal' | 'urgent' | 'high',
  images: [] as string[],
})

async function submit() {
  const id = Number(route.params.id)
  if (!id) {
    ElMessage.error('设备编号无效')
    return
  }
  if (!form.faultDesc.trim()) {
    ElMessage.warning('请填写故障描述')
    return
  }

  loading.value = true
  try {
    await equipmentApi.createRepair(id, {
      faultDesc: form.faultDesc.trim(),
      priority: form.priority,
      images: form.images,
    })
    ElMessage.success('报修提交成功，请等待管理员处理。')
    router.back()
  } catch (error) {
    const message = error instanceof Error ? error.message : '报修提交失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="equipment-repair">
    <section class="equipment-repair__card">
      <div class="equipment-repair__header">
        <el-button circle :icon="Icons.ArrowLeft" @click="router.back()" />
        <div>
          <p>智慧实验室</p>
          <h1>设备报修</h1>
        </div>
      </div>

      <el-alert
        class="equipment-repair__notice"
        title="提交后会生成维修工单，设备状态将进入维保流程。"
        type="info"
        :closable="false"
        show-icon
      />

      <el-form label-position="top">
        <el-form-item label="故障描述" required>
          <el-input
            v-model="form.faultDesc"
            type="textarea"
            :rows="6"
            maxlength="500"
            show-word-limit
            placeholder="请描述故障现象、发生时间和影响范围"
          />
        </el-form-item>

        <el-form-item label="故障等级">
          <el-segmented
            v-model="form.priority"
            :options="[
              { label: '普通', value: 'normal' },
              { label: '高', value: 'high' },
              { label: '紧急', value: 'urgent' },
            ]"
          />
        </el-form-item>

        <el-form-item label="故障图片">
          <el-upload action="#" list-type="picture-card" :auto-upload="false">
            <el-icon><Icons.Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-button class="equipment-repair__submit" type="primary" size="large" :loading="loading" @click="submit">
          提交报修
        </el-button>
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.equipment-repair {
  min-height: 100vh;
  padding: 18px;
  background:
    radial-gradient(circle at 18% 0%, rgba(14, 165, 233, 0.16), transparent 30%),
    linear-gradient(180deg, #f0f9ff 0%, #f8fbff 48%, #eef2f7 100%);
}

.equipment-repair__card {
  width: min(100%, 520px);
  margin: 0 auto;
  padding: 20px;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 22px 50px rgba(15, 23, 42, 0.1);
  backdrop-filter: blur(16px);
}

.equipment-repair__header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}

.equipment-repair__header p {
  margin: 0 0 4px;
  color: #2563eb;
  font-size: 12px;
  font-weight: 900;
}

.equipment-repair__header h1 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
}

.equipment-repair__notice {
  margin-bottom: 16px;
}

.equipment-repair__submit {
  width: 100%;
  min-height: 46px;
  margin-top: 8px;
  font-weight: 800;
}
</style>
