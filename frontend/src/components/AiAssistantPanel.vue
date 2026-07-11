<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, nextTick, ref } from 'vue'
import { ApiBusinessError } from '../api/client'
import { aiApi } from '../api/modules'
import type { AiChatMessage, AiPageContext } from '../types/api'

const props = defineProps<{
  pageContext: AiPageContext
}>()

type UiMessage = AiChatMessage & {
  id: number
}

const open = ref(false)
const input = ref('')
const loading = ref(false)
const error = ref('')
const messages = ref<UiMessage[]>([
  {
    id: 1,
    role: 'assistant',
    content: '你好，我可以结合当前页面帮你梳理流程、解释数据含义，或起草报修、审批、纪要等文本。',
  },
])
const listRef = ref<HTMLElement | null>(null)

const canSend = computed(() => input.value.trim().length > 0 && !loading.value)

async function sendMessage() {
  const content = input.value.trim()
  if (!content || loading.value) return

  const userMessage: UiMessage = { id: Date.now(), role: 'user', content }
  messages.value.push(userMessage)
  input.value = ''
  error.value = ''
  loading.value = true
  await scrollToBottom()

  try {
    const response = await aiApi.chat({
      message: content,
      history: messages.value
        .filter((item) => item.id !== userMessage.id)
        .slice(-8)
        .map(({ role, content }) => ({ role, content })),
      pageContext: props.pageContext,
    })
    messages.value.push({ id: Date.now() + 1, role: 'assistant', content: response.content })
  } catch (exception) {
    error.value =
      exception instanceof ApiBusinessError
        ? exception.message
        : 'AI 服务暂不可用，请稍后重试。'
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}
</script>

<template>
  <div class="ai-assistant" :class="{ 'is-open': open }">
    <section v-if="open" class="ai-assistant__panel" data-test="ai-panel">
      <header class="ai-assistant__header">
        <div>
          <strong>实验室 AI 助手</strong>
          <span>{{ pageContext.title }}</span>
        </div>
        <button type="button" aria-label="收起 AI 助手" @click="open = false">
          <el-icon><Icons.Close /></el-icon>
        </button>
      </header>

      <div ref="listRef" class="ai-assistant__messages">
        <article v-for="message in messages" :key="message.id" class="ai-assistant__message" :class="`is-${message.role}`">
          {{ message.content }}
        </article>
        <article v-if="loading" class="ai-assistant__message is-assistant">正在整理当前页面信息...</article>
      </div>

      <p v-if="error" class="ai-assistant__error" data-test="ai-error">{{ error }}</p>

      <form class="ai-assistant__form" @submit.prevent="sendMessage">
        <textarea
          v-model="input"
          rows="2"
          maxlength="2000"
          placeholder="问问当前页面流程、风险或让它起草说明"
          data-test="ai-input"
        />
        <button type="submit" :disabled="!canSend" data-test="ai-send" aria-label="发送给 AI 助手">
          <el-icon><Icons.Promotion /></el-icon>
        </button>
      </form>
    </section>

    <button class="ai-assistant__trigger" type="button" data-test="ai-trigger" aria-label="打开 AI 助手" @click="open = !open">
      <el-icon><Icons.Service /></el-icon>
      <span>AI</span>
    </button>
  </div>
</template>

<style scoped>
.ai-assistant {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 40;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 12px;
}

.ai-assistant__panel {
  width: min(380px, calc(100vw - 32px));
  height: min(560px, calc(100vh - 112px));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgba(36, 65, 59, 0.14);
  border-radius: 8px;
  background: #fbfefa;
  box-shadow: 0 18px 42px rgba(20, 45, 39, 0.18);
}

.ai-assistant__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  background: #24413b;
  color: #fff;
}

.ai-assistant__header strong,
.ai-assistant__header span {
  display: block;
}

.ai-assistant__header span {
  margin-top: 3px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
}

.ai-assistant__header button,
.ai-assistant__trigger,
.ai-assistant__form button {
  border: 0;
  cursor: pointer;
}

.ai-assistant__header button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
}

.ai-assistant__messages {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
  overflow-y: auto;
  padding: 16px;
}

.ai-assistant__message {
  max-width: 86%;
  padding: 10px 12px;
  border-radius: 8px;
  color: #24413b;
  font-size: 14px;
  line-height: 1.55;
  white-space: pre-wrap;
}

.ai-assistant__message.is-assistant {
  align-self: flex-start;
  background: #edf5f0;
}

.ai-assistant__message.is-user {
  align-self: flex-end;
  background: #d8efe4;
}

.ai-assistant__error {
  margin: 0 16px 10px;
  color: #b42318;
  font-size: 13px;
}

.ai-assistant__form {
  display: flex;
  gap: 8px;
  padding: 12px;
  border-top: 1px solid rgba(36, 65, 59, 0.12);
  background: #fff;
}

.ai-assistant__form textarea {
  flex: 1;
  min-height: 44px;
  max-height: 96px;
  resize: vertical;
  border: 1px solid rgba(36, 65, 59, 0.18);
  border-radius: 8px;
  padding: 9px 10px;
  color: #24413b;
  font: inherit;
  outline: none;
}

.ai-assistant__form button {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  background: #2f6f5e;
  color: #fff;
}

.ai-assistant__form button:disabled {
  cursor: not-allowed;
  background: #a8bbb4;
}

.ai-assistant__trigger {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 64px;
  height: 44px;
  border-radius: 999px;
  background: #2f6f5e;
  color: #fff;
  box-shadow: 0 12px 24px rgba(20, 45, 39, 0.22);
  font-weight: 700;
}

@media (max-width: 720px) {
  .ai-assistant {
    right: 16px;
    bottom: 16px;
  }

  .ai-assistant__panel {
    height: min(520px, calc(100vh - 96px));
  }
}
</style>
