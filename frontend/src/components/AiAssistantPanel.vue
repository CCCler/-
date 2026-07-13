<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch, type CSSProperties } from 'vue'
import { ApiBusinessError } from '../api/client'
import { aiApi, businessApi, memberCApi } from '../api/modules'
import { useAiDraftStore } from '../stores/aiDraft'
import type { AiActionPreview, AiActionType, AiAnalysis, AiCapabilityAction, AiChatMessage, AiIntent, AiPageContext, AiDraft, AiWorkflow, AiWorkflowStep, BusinessRecord } from '../types/api'

const props = defineProps<{
  pageContext: AiPageContext
}>()

type UiMessage = AiChatMessage & {
  id: number
  draft?: AiDraft
  analysis?: AiAnalysis
}

type ApprovalDraftRequest = {
  prompt: string
  onComplete?: () => void
}

type TargetedDraftRequest = {
  intent: AiIntent
  prompt: string
}

type AssistantPosition = {
  x: number
  y: number
}

type InlinePart = {
  type: 'text' | 'code' | 'strong'
  content: string
}

type MessageBlock = {
  type: 'heading' | 'paragraph' | 'quote' | 'unordered-list' | 'ordered-list' | 'code' | 'table'
  content?: string
  items?: string[]
  rows?: string[][]
}

const POSITION_STORAGE_KEY = 'ai-assistant-panel-position-v5'
const VIEWPORT_GUTTER = 16
let lastMessageId = 0

function createMessageId() {
  lastMessageId = Math.max(Date.now(), lastMessageId + 1)
  return lastMessageId
}

function welcomeMessage(): UiMessage {
  return {
    id: createMessageId(),
    role: 'assistant',
    content: `你好，我可以结合当前${props.pageContext.title}页面帮你梳理流程、解释数据含义，或起草相关说明。`,
  }
}

const open = ref(false)
const input = ref('')
const loading = ref(false)
const error = ref('')
const capabilitiesError = ref('')
const capabilities = ref<AiCapabilityAction[]>([])
const capabilitiesLoaded = ref(false)
const draftStore = useAiDraftStore()
const workflow = ref<AiWorkflow | null>(null)
const workflowSummaries = ref<Array<Pick<AiWorkflow, 'id' | 'workflowNo' | 'title' | 'status' | 'currentStep'>>>([])
const workflowLoading = ref(false)
const resourceLoading = ref(false)
const actionPreview = ref<AiActionPreview | null>(null)
const directActionOpen = ref(false)
const directActionPreview = ref<AiActionPreview | null>(null)
const workflowResources = reactive({
  rooms: [] as BusinessRecord[],
  equipment: [] as BusinessRecord[],
  materials: [] as BusinessRecord[],
})
const workflowForm = reactive<Record<string, string | number>>({
  roomId: '', equipmentId: '', materialId: '', quantity: 1, purpose: '', startTime: '', endTime: '', participantCount: 1,
})
const directForm = reactive<Record<string, string | number>>({
  roomId: '', equipmentId: '', materialId: '', quantity: 1, purpose: '', startTime: '', endTime: '', participantCount: 1,
})
const messages = ref<UiMessage[]>([welcomeMessage()])
const listRef = ref<HTMLElement | null>(null)
const panelRef = ref<HTMLElement | null>(null)
const position = ref<AssistantPosition | null>(null)
const dragging = ref(false)
const viewportWidth = ref(typeof window === 'undefined' ? 1024 : window.innerWidth)
let dragStart: { pointerX: number; pointerY: number; panelX: number; panelY: number } | null = null

const canSend = computed(() => input.value.trim().length > 0 && !loading.value)
const hasConversation = computed(() => messages.value.some((message) => message.role === 'user'))
const isMobileViewport = computed(() => viewportWidth.value <= 720)
const panelStyle = computed<CSSProperties>(() => {
  if (!position.value || isMobileViewport.value) return {}
  return { position: 'fixed', left: `${position.value.x}px`, top: `${position.value.y}px`, right: 'auto', bottom: 'auto' }
})
const quickActions = computed(() => capabilities.value
  .filter((action) => {
    if (action.intent === 'draft_approval') return ['equipment', 'rooms', 'materials'].includes(props.pageContext.module ?? '')
    return !action.module || action.module === props.pageContext.module || (action.intent === 'draft_reservation' && props.pageContext.module === 'equipment')
  })
  .map((action) => {
    if (action.intent === 'analyze_operations' && props.pageContext.module) {
      return { ...action, label: '分析本模块数据', prompt: `请分析当前${props.pageContext.title}模块的运营数据。` }
    }
    if (action.intent === 'draft_reservation' && props.pageContext.module === 'equipment') {
      return { ...action, label: '生成借用用途', prompt: '请根据当前设备信息起草设备借用用途。' }
    }
    return action
  }))
const workflowStep = computed(() => workflow.value?.steps.find((step) => step.stepKey === workflow.value?.currentStep) ?? null)
const directActionType = computed<AiActionType | null>(() => ({
  equipment: 'equipment_borrow',
  rooms: 'room_reservation',
  materials: 'material_application',
}[props.pageContext.module ?? ''] as AiActionType | undefined) ?? null)
const directActionLabels: Record<string, string> = {
  equipment_borrow: '设备借用',
  room_reservation: '场地预约',
  material_application: '耗材申请',
}
const directActionLabel = computed(() => directActionLabels[directActionType.value ?? ''] ?? '业务申请')

watch(open, async (visible) => {
  if (!visible) return
  await nextTick()
  clampPositionToViewport()
  if (capabilitiesLoaded.value) return
  try {
    capabilities.value = (await aiApi.capabilities()).actions ?? []
    capabilitiesLoaded.value = true
  } catch {
    capabilities.value = []
    capabilitiesError.value = '快捷能力加载失败，请确认后端已重启并加载 AI 助手 V2。'
  }
  try {
    workflowSummaries.value = await aiApi.workflows()
  } catch {
    workflowSummaries.value = []
  }
  await loadWorkflowResources()
  await nextTick()
  clampPositionToViewport()
})

watch(
  () => props.pageContext.route,
  () => {
    messages.value = [welcomeMessage()]
    input.value = ''
    error.value = ''
  },
)

async function sendMessage(intent: AiIntent = 'explain_page', presetContent?: string) {
  const content = (presetContent ?? input.value).trim()
  if (!content || loading.value) return

  const userMessage: UiMessage = { id: createMessageId(), role: 'user', content }
  messages.value.push(userMessage)
  input.value = ''
  error.value = ''
  loading.value = true
  await scrollToBottom()

  try {
    const response = await aiApi.chat({
      message: content,
      intent,
      history: messages.value
        .filter((item) => item.id !== userMessage.id)
        .slice(-8)
        .map(({ role, content }) => ({ role, content })),
      pageContext: enrichedPageContext(),
    })
    messages.value.push({ id: createMessageId(), role: 'assistant', content: response.content, draft: response.draft, analysis: response.analysis })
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

function requestApprovalDraft(event: Event) {
  const detail = (event as CustomEvent<ApprovalDraftRequest>).detail
  if (!detail?.prompt) return
  void sendMessage('draft_approval', detail.prompt).then(() => {
    const latestMessage = messages.value.at(-1)
    if (latestMessage?.role === 'assistant' && latestMessage.draft) applyDraft(latestMessage)
  }).finally(() => detail.onComplete?.())
}

function requestTargetedDraft(event: Event) {
  const detail = (event as CustomEvent<TargetedDraftRequest>).detail
  if (!detail?.prompt) return
  void sendMessage(detail.intent, detail.prompt).then(() => {
    const latestMessage = messages.value.at(-1)
    if (latestMessage?.role === 'assistant' && latestMessage.draft) applyDraft(latestMessage)
  })
}

onMounted(() => {
  window.addEventListener('ai-approval-draft-request', requestApprovalDraft)
  window.addEventListener('ai-targeted-draft-request', requestTargetedDraft)
  restorePosition()
  window.addEventListener('resize', handleViewportResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('ai-approval-draft-request', requestApprovalDraft)
  window.removeEventListener('ai-targeted-draft-request', requestTargetedDraft)
  window.removeEventListener('resize', handleViewportResize)
  window.removeEventListener('pointermove', movePanel)
  window.removeEventListener('pointerup', stopDragging)
})

function formatMessage(content: string): MessageBlock[] {
  const lines = content.replace(/\r\n/g, '\n').split('\n')
  const blocks: MessageBlock[] = []
  let paragraph: string[] = []
  let codeLines: string[] = []
  let inCodeBlock = false

  const flushParagraph = () => {
    if (!paragraph.length) return
    blocks.push({ type: 'paragraph', content: paragraph.join(' ') })
    paragraph = []
  }

  const flushCode = () => {
    blocks.push({ type: 'code', content: codeLines.join('\n') })
    codeLines = []
  }

  for (let index = 0; index < lines.length; index += 1) {
    const line = lines[index]
    if (line.startsWith('```')) {
      flushParagraph()
      if (inCodeBlock) flushCode()
      inCodeBlock = !inCodeBlock
      continue
    }
    if (inCodeBlock) {
      codeLines.push(line)
      continue
    }
    if (!line.trim()) {
      flushParagraph()
      continue
    }

    const heading = line.match(/^(#{1,3})\s+(.+)$/)
    if (heading) {
      flushParagraph()
      blocks.push({ type: 'heading', content: heading[2] })
      continue
    }
    const tableRow = splitTableRow(line)
    if (tableRow) {
      flushParagraph()
      const rows = [tableRow]
      while (index + 1 < lines.length) {
        const nextRow = splitTableRow(lines[index + 1])
        if (!nextRow) break
        rows.push(nextRow)
        index += 1
      }
      const dataRows = rows.filter((row) => !isTableDivider(row))
      if (dataRows.length) blocks.push({ type: 'table', rows: dataRows })
      continue
    }
    const quote = line.match(/^>\s?(.+)$/)
    if (quote) {
      flushParagraph()
      blocks.push({ type: 'quote', content: quote[1] })
      continue
    }
    const unordered = line.match(/^[-*+]\s+(.+)$/)
    const ordered = line.match(/^\d+[.)]\s+(.+)$/)
    if (unordered || ordered) {
      flushParagraph()
      const type = unordered ? 'unordered-list' : 'ordered-list'
      const items = [unordered?.[1] ?? ordered?.[1] ?? '']
      while (index + 1 < lines.length) {
        const nextLine = lines[index + 1]
        const nextMatch = type === 'unordered-list'
          ? nextLine.match(/^[-*+]\s+(.+)$/)
          : nextLine.match(/^\d+[.)]\s+(.+)$/)
        if (!nextMatch) break
        items.push(nextMatch[1])
        index += 1
      }
      blocks.push({ type, items })
      continue
    }
    paragraph.push(line.trim())
  }

  if (inCodeBlock) flushCode()
  flushParagraph()
  return blocks.length ? blocks : [{ type: 'paragraph', content }]
}

function formatInline(content: string): InlinePart[] {
  const parts: InlinePart[] = []
  const segments = content.split(/(`[^`]*`|\*\*[^*]+\*\*)/g)
  segments.forEach((segment) => {
    if (!segment) return
    if (segment.startsWith('`') && segment.endsWith('`')) {
      parts.push({ type: 'code', content: segment.slice(1, -1) })
      return
    }
    if (segment.startsWith('**') && segment.endsWith('**')) {
      parts.push({ type: 'strong', content: segment.slice(2, -2) })
      return
    }
    parts.push({ type: 'text', content: segment })
  })
  return parts
}

function splitTableRow(line: string): string[] | null {
  const trimmed = line.trim()
  if (!trimmed.includes('|')) return null
  const cells = trimmed.replace(/^\|/, '').replace(/\|$/, '').split('|').map((cell) => cell.trim())
  return cells.length >= 2 && cells.some(Boolean) ? cells : null
}

function isTableDivider(row: string[]) {
  return row.every((cell) => /^:?-{3,}:?$/.test(cell.replace(/\s/g, '')))
}

function readStoredPosition(): AssistantPosition | null {
  try {
    const value = window.localStorage.getItem(POSITION_STORAGE_KEY)
    if (!value) return null
    const parsed = JSON.parse(value) as Partial<AssistantPosition>
    return Number.isFinite(parsed.x) && Number.isFinite(parsed.y)
      ? { x: Number(parsed.x), y: Number(parsed.y) }
      : null
  } catch {
    return null
  }
}

function savePosition() {
  if (!position.value) return
  window.localStorage.setItem(POSITION_STORAGE_KEY, JSON.stringify(position.value))
}

function restorePosition() {
  position.value = readStoredPosition()
  void nextTick().then(() => clampPositionToViewport())
}

function clampPositionToViewport() {
  if (!position.value || isMobileViewport.value || !panelRef.value) return
  const bounds = panelRef.value.getBoundingClientRect()
  const width = bounds.width || 64
  const height = bounds.height || 56
  const maxX = Math.max(VIEWPORT_GUTTER, window.innerWidth - width - VIEWPORT_GUTTER)
  const maxY = Math.max(VIEWPORT_GUTTER, window.innerHeight - height - VIEWPORT_GUTTER)
  const nextPosition = {
    x: Math.min(Math.max(position.value.x, VIEWPORT_GUTTER), maxX),
    y: Math.min(Math.max(position.value.y, VIEWPORT_GUTTER), maxY),
  }
  if (nextPosition.x !== position.value.x || nextPosition.y !== position.value.y) {
    position.value = nextPosition
    savePosition()
  }
}

function startDragging(event: PointerEvent) {
  if (isMobileViewport.value || event.button !== 0 || !panelRef.value) return
  if ((event.target as HTMLElement).closest('button')) return
  const bounds = panelRef.value.getBoundingClientRect()
  position.value = { x: bounds.left, y: bounds.top }
  dragStart = { pointerX: event.clientX, pointerY: event.clientY, panelX: bounds.left, panelY: bounds.top }
  dragging.value = true
  window.addEventListener('pointermove', movePanel)
  window.addEventListener('pointerup', stopDragging)
  event.preventDefault()
}

function movePanel(event: PointerEvent) {
  if (!dragStart || !panelRef.value) return
  const bounds = panelRef.value.getBoundingClientRect()
  const maxX = Math.max(VIEWPORT_GUTTER, window.innerWidth - (bounds.width || 64) - VIEWPORT_GUTTER)
  const maxY = Math.max(VIEWPORT_GUTTER, window.innerHeight - (bounds.height || 56) - VIEWPORT_GUTTER)
  position.value = {
    x: Math.min(Math.max(dragStart.panelX + event.clientX - dragStart.pointerX, VIEWPORT_GUTTER), maxX),
    y: Math.min(Math.max(dragStart.panelY + event.clientY - dragStart.pointerY, VIEWPORT_GUTTER), maxY),
  }
}

function stopDragging() {
  if (dragging.value) savePosition()
  dragging.value = false
  dragStart = null
  window.removeEventListener('pointermove', movePanel)
  window.removeEventListener('pointerup', stopDragging)
}

function resetPosition() {
  position.value = null
  window.localStorage.removeItem(POSITION_STORAGE_KEY)
}

function handleViewportResize() {
  viewportWidth.value = window.innerWidth
  void nextTick().then(() => clampPositionToViewport())
}

function enrichedPageContext(): AiPageContext {
  const resources = props.pageContext.module === 'equipment'
    ? workflowResources.equipment
    : props.pageContext.module === 'rooms'
      ? workflowResources.rooms
      : props.pageContext.module === 'materials'
        ? workflowResources.materials
        : []
  return {
    ...props.pageContext,
    recordSummary: {
      ...props.pageContext.recordSummary,
      visibleResources: resources.slice(0, 20).map(({ id, code, name, status }) => ({ id, code, name, status })),
    },
  }
}

function applyDraft(message: UiMessage) {
  if (!message.draft || !message.draft.fields || !Object.keys(message.draft.fields).length) return
  draftStore.apply({
    intent: (message.draft.type || 'explain_page') as AiIntent,
    module: props.pageContext.module,
    content: message.draft.content,
    fields: message.draft.fields,
  })
}

function requestQuickAction(action: AiCapabilityAction) {
  if (['draft_repair', 'draft_reservation', 'draft_safety', 'draft_material', 'draft_approval'].includes(action.intent)) {
    window.dispatchEvent(new CustomEvent('ai-target-select-request', { detail: { intent: action.intent, prompt: action.prompt } }))
    return
  }
  void sendMessage(action.intent, action.prompt)
}

const stepLabels: Record<AiWorkflowStep['stepKey'], string> = {
  room_reservation: '场地预约',
  equipment_borrow: '设备借用',
  material_application: '耗材申请',
  safety_check: '安全检查',
}

const stepStatusLabels: Record<string, string> = {
  completed: '已完成',
  in_progress: '进行中',
  awaiting_confirmation: '待确认',
  locked: '未开始',
  failed: '需处理',
  cancelled: '已取消',
}

function stepStatusLabel(status: string) {
  return stepStatusLabels[status] ?? status
}

function syncWorkflowForm(step: AiWorkflowStep | null) {
  Object.assign(workflowForm, { roomId: '', equipmentId: '', materialId: '', quantity: 1, purpose: '', startTime: '', endTime: '', participantCount: 1 }, step?.draft ?? {})
}

const statusLabels: Record<string, string> = {
  available: '可用',
  open: '开放',
  enabled: '可申领',
}

function resourceLabel(item: BusinessRecord) {
  const status = statusLabels[item.status] ?? item.status
  return `${item.code} / ${item.name}${status ? `（${status}）` : ''}`
}

async function loadWorkflowResources() {
  if (resourceLoading.value || (workflowResources.rooms.length && workflowResources.equipment.length && workflowResources.materials.length)) return
  resourceLoading.value = true
  try {
    const [rooms, equipment, materials] = await Promise.all([
      businessApi.list('rooms', { page: 1, size: 100 }),
      businessApi.list('equipment', { page: 1, size: 100 }),
      memberCApi.materialItems({ page: 1, size: 100 }),
    ])
    workflowResources.rooms = rooms.records.filter((item) => item.status === 'open')
    workflowResources.equipment = equipment.records.filter((item) => item.status === 'available')
    workflowResources.materials = materials.records.filter((item) => item.status !== 'disabled')
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '资源选项加载失败，请刷新后重试。'
  } finally {
    resourceLoading.value = false
  }
}

function resetDirectForm() {
  Object.assign(directForm, { roomId: '', equipmentId: '', materialId: '', quantity: 1, purpose: '', startTime: '', endTime: '', participantCount: 1 })
}

async function openDirectAction() {
  directActionOpen.value = true
  directActionPreview.value = null
  resetDirectForm()
  await loadWorkflowResources()
}

function directActionFields() {
  if (directActionType.value === 'equipment_borrow') {
    return { equipmentId: directForm.equipmentId, startTime: directForm.startTime, endTime: directForm.endTime, purpose: directForm.purpose }
  }
  if (directActionType.value === 'room_reservation') {
    return { roomId: directForm.roomId, startTime: directForm.startTime, endTime: directForm.endTime, participantCount: directForm.participantCount, purpose: directForm.purpose }
  }
  return { materialId: directForm.materialId, quantity: directForm.quantity, purpose: directForm.purpose }
}

async function previewDirectAction() {
  if (!directActionType.value) return
  workflowLoading.value = true
  error.value = ''
  try {
    directActionPreview.value = await aiApi.previewAction({ actionType: directActionType.value, fields: directActionFields() })
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '生成执行预览失败，请检查填写内容。'
  } finally {
    workflowLoading.value = false
  }
}

async function confirmDirectAction() {
  if (!directActionPreview.value) return
  workflowLoading.value = true
  try {
    const result = await aiApi.confirmAction(directActionPreview.value.id)
    window.dispatchEvent(new CustomEvent('ai-action-completed', { detail: result }))
    directActionPreview.value = null
    directActionOpen.value = false
    resetDirectForm()
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '确认执行失败，请重新预览。'
    directActionPreview.value = null
  } finally {
    workflowLoading.value = false
  }
}

async function startWorkflow() {
  workflowLoading.value = true
  error.value = ''
  try {
    workflow.value = await aiApi.createWorkflow({ title: '实验活动筹备' })
    syncWorkflowForm(workflowStep.value)
    await loadWorkflowResources()
    actionPreview.value = null
    workflowSummaries.value = [{ id: workflow.value.id, workflowNo: workflow.value.workflowNo, title: workflow.value.title, status: workflow.value.status, currentStep: workflow.value.currentStep }, ...workflowSummaries.value]
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '创建筹备流程失败，请稍后重试。'
  } finally {
    workflowLoading.value = false
  }
}

async function resumeWorkflow(id: number) {
  workflowLoading.value = true
  try {
    workflow.value = await aiApi.workflow(id)
    syncWorkflowForm(workflowStep.value)
    await loadWorkflowResources()
    actionPreview.value = null
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '加载筹备流程失败，请稍后重试。'
  } finally {
    workflowLoading.value = false
  }
}

async function previewWorkflowStep() {
  if (!workflow.value || !workflowStep.value) return
  workflowLoading.value = true
  error.value = ''
  try {
    actionPreview.value = await aiApi.previewAction({
      actionType: workflowStep.value.stepKey as AiActionType,
      workflowId: workflow.value.id,
      stepKey: workflowStep.value.stepKey,
      fields: { ...workflowForm },
    })
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '生成执行预览失败，请检查当前步骤。'
  } finally {
    workflowLoading.value = false
  }
}

async function confirmWorkflowAction() {
  if (!actionPreview.value || !workflow.value) return
  workflowLoading.value = true
  try {
    const result = await aiApi.confirmAction(actionPreview.value.id)
    window.dispatchEvent(new CustomEvent('ai-action-completed', { detail: result }))
    workflow.value = await aiApi.workflow(workflow.value.id)
    syncWorkflowForm(workflowStep.value)
    actionPreview.value = null
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '确认执行失败，请重新预览。'
    actionPreview.value = null
    try {
      workflow.value = await aiApi.workflow(workflow.value.id)
      syncWorkflowForm(workflowStep.value)
    } catch {
      // 保留当前表单内容，用户仍可修改并重新预览。
    }
  } finally {
    workflowLoading.value = false
  }
}

async function confirmSafety() {
  if (!workflow.value) return
  workflowLoading.value = true
  try {
    workflow.value = await aiApi.confirmSafety(workflow.value.id)
    workflowSummaries.value = workflowSummaries.value.filter((item) => item.id !== workflow.value?.id)
    actionPreview.value = null
  } catch (exception) {
    error.value = exception instanceof ApiBusinessError ? exception.message : '安全检查未完成。'
  } finally {
    workflowLoading.value = false
  }
}

async function cancelWorkflow() {
  if (!workflow.value) return
  await aiApi.cancelWorkflow(workflow.value.id)
  workflow.value = null
  actionPreview.value = null
}

function closeWorkflow() {
  workflow.value = null
  actionPreview.value = null
}

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}
</script>

<template>
  <div class="ai-assistant" :class="{ 'is-open': open, 'is-dragging': dragging }">
    <section
      v-if="open"
      ref="panelRef"
      class="ai-assistant__panel"
      :style="panelStyle"
      data-test="ai-panel"
    >
      <header class="ai-assistant__header" data-test="ai-panel-header" @pointerdown="startDragging">
        <div>
          <strong>实验室 AI 助手</strong>
          <span>{{ pageContext.title }}</span>
        </div>
        <div class="ai-assistant__header-actions">
          <button
            v-if="!isMobileViewport"
            type="button"
            aria-label="恢复 AI 助手默认位置"
            title="恢复默认位置"
            @pointerdown.stop
            @click="resetPosition"
          >
            <el-icon><Icons.RefreshLeft /></el-icon>
          </button>
          <button type="button" aria-label="收起 AI 助手" @pointerdown.stop @click="open = false">
            <el-icon><Icons.Close /></el-icon>
          </button>
        </div>
      </header>

      <div ref="listRef" class="ai-assistant__messages" :class="{ 'is-welcome': !hasConversation }">
        <p v-if="capabilitiesError" class="ai-assistant__capabilities-error" data-test="ai-capabilities-error">
          {{ capabilitiesError }}
        </p>
        <section v-if="false" class="ai-direct-action" data-test="ai-direct-action">
          <div class="ai-direct-action__header">
            <strong>{{ directActionLabel }}</strong>
            <button v-if="!directActionOpen" type="button" :disabled="workflowLoading" @click="openDirectAction">发起申请</button>
            <button v-else type="button" :disabled="workflowLoading" @click="directActionOpen = false; directActionPreview = null">收起</button>
          </div>
          <div v-if="directActionOpen" class="ai-workflow__form">
            <template v-if="directActionType === 'equipment_borrow'">
              <select v-model="directForm.equipmentId" :disabled="resourceLoading" aria-label="选择借用设备">
                <option value="">请选择设备</option>
                <option v-for="equipment in workflowResources.equipment" :key="equipment.id" :value="equipment.id">{{ resourceLabel(equipment) }}</option>
              </select>
              <input v-model="directForm.startTime" type="datetime-local" aria-label="借用开始时间" />
              <input v-model="directForm.endTime" type="datetime-local" aria-label="借用结束时间" />
            </template>
            <template v-else-if="directActionType === 'room_reservation'">
              <select v-model="directForm.roomId" :disabled="resourceLoading" aria-label="选择预约场地">
                <option value="">请选择实验室</option>
                <option v-for="room in workflowResources.rooms" :key="room.id" :value="room.id">{{ resourceLabel(room) }}</option>
              </select>
              <input v-model="directForm.startTime" type="datetime-local" aria-label="预约开始时间" />
              <input v-model="directForm.endTime" type="datetime-local" aria-label="预约结束时间" />
              <input v-model="directForm.participantCount" type="number" min="1" placeholder="参与人数" />
            </template>
            <template v-else>
              <select v-model="directForm.materialId" :disabled="resourceLoading" aria-label="选择领用耗材">
                <option value="">请选择耗材</option>
                <option v-for="material in workflowResources.materials" :key="material.id" :value="material.id">{{ resourceLabel(material) }}</option>
              </select>
              <input v-model="directForm.quantity" type="number" min="0.01" step="0.01" placeholder="数量" />
            </template>
            <textarea v-model="directForm.purpose" rows="2" placeholder="填写申请用途" />
            <button v-if="!directActionPreview" type="button" :disabled="workflowLoading" @click="previewDirectAction">生成执行预览</button>
          </div>
          <div v-if="directActionPreview" class="ai-action-preview" data-test="ai-direct-action-preview">
            <strong>{{ directActionPreview?.summary }}</strong>
            <p v-for="warning in directActionPreview?.warnings ?? []" :key="warning">{{ warning }}</p>
            <button type="button" :disabled="workflowLoading" @click="directActionPreview = null">返回修改</button>
            <button type="button" :disabled="workflowLoading" @click="confirmDirectAction">确认执行</button>
          </div>
        </section>
        <section class="ai-workflow" data-test="ai-workflow">
          <div class="ai-workflow__header">
            <strong>实验活动筹备</strong>
            <button v-if="!workflow" type="button" :disabled="workflowLoading" @click="startWorkflow">新建</button>
            <button v-else-if="workflow.status === 'in_progress'" type="button" :disabled="workflowLoading" @click="cancelWorkflow">取消</button>
            <button v-else type="button" @click="closeWorkflow">关闭</button>
          </div>
          <div v-if="!workflow && workflowSummaries.length" class="ai-workflow__resume">
            <button v-for="item in workflowSummaries" :key="item.id" type="button" @click="resumeWorkflow(item.id)">
              继续：{{ item.title }}
            </button>
          </div>
          <template v-if="workflow">
            <div class="ai-workflow__steps">
              <span v-for="step in workflow.steps" :key="step.id" :class="`is-${step.status}`">
                {{ stepLabels[step.stepKey] }}（{{ stepStatusLabel(step.status) }}）
              </span>
            </div>
            <p v-if="workflowStep" class="ai-workflow__current">当前步骤：{{ stepLabels[workflowStep.stepKey] }}（{{ stepStatusLabel(workflowStep.status) }}）</p>
            <div v-if="workflowStep && workflowStep.stepKey !== 'safety_check'" class="ai-workflow__form">
              <template v-if="workflowStep.stepKey === 'room_reservation'">
                <select v-model="workflowForm.roomId" :disabled="resourceLoading" aria-label="选择实验室">
                  <option value="">请选择实验室</option>
                  <option v-for="room in workflowResources.rooms" :key="room.id" :value="room.id">{{ resourceLabel(room) }}</option>
                </select>
                <input v-model="workflowForm.startTime" type="datetime-local" aria-label="预约开始时间" />
                <input v-model="workflowForm.endTime" type="datetime-local" aria-label="预约结束时间" />
                <input v-model="workflowForm.participantCount" type="number" min="1" placeholder="参与人数" />
              </template>
              <template v-else-if="workflowStep.stepKey === 'equipment_borrow'">
                <select v-model="workflowForm.equipmentId" :disabled="resourceLoading" aria-label="选择设备">
                  <option value="">请选择设备</option>
                  <option v-for="equipment in workflowResources.equipment" :key="equipment.id" :value="equipment.id">{{ resourceLabel(equipment) }}</option>
                </select>
                <input v-model="workflowForm.startTime" type="datetime-local" aria-label="借用开始时间" />
                <input v-model="workflowForm.endTime" type="datetime-local" aria-label="借用结束时间" />
              </template>
              <template v-else>
                <select v-model="workflowForm.materialId" :disabled="resourceLoading" aria-label="选择耗材">
                  <option value="">请选择耗材</option>
                  <option v-for="material in workflowResources.materials" :key="material.id" :value="material.id">{{ resourceLabel(material) }}</option>
                </select>
                <input v-model="workflowForm.quantity" type="number" min="0.01" step="0.01" placeholder="数量" />
              </template>
              <textarea v-model="workflowForm.purpose" rows="2" placeholder="填写本步骤用途" />
              <button v-if="!actionPreview" type="button" :disabled="workflowLoading" @click="previewWorkflowStep">生成执行预览</button>
            </div>
            <div v-else-if="workflowStep?.stepKey === 'safety_check'" class="ai-workflow__safety">
              <p>请确认场地、设备、耗材与人员安全要求均已核对完成。</p>
              <button type="button" :disabled="workflowLoading" @click="confirmSafety">完成安全检查</button>
            </div>
            <div v-if="actionPreview" class="ai-action-preview" data-test="ai-action-preview">
              <strong>{{ actionPreview.summary }}</strong>
              <p v-for="warning in actionPreview.warnings" :key="warning">{{ warning }}</p>
              <button type="button" :disabled="workflowLoading" @click="actionPreview = null">返回修改</button>
              <button type="button" :disabled="workflowLoading" @click="confirmWorkflowAction">确认执行</button>
            </div>
            <p v-if="workflow.status === 'completed'" class="ai-workflow__completed">筹备流程已完成。</p>
          </template>
        </section>
        <article
          v-for="message in messages"
          :key="message.id"
          class="ai-assistant__message"
          :class="[`is-${message.role}`, { 'is-welcome': !hasConversation && message.role === 'assistant' }]"
        >
          <div v-if="message.role === 'assistant'" class="ai-assistant__message-content">
            <template v-for="(block, blockIndex) in formatMessage(message.content)" :key="`${message.id}-${blockIndex}`">
              <h4 v-if="block.type === 'heading'">{{ block.content }}</h4>
              <p v-else-if="block.type === 'paragraph'">
                <template v-for="(part, partIndex) in formatInline(block.content ?? '')" :key="partIndex">
                  <code v-if="part.type === 'code'">{{ part.content }}</code><strong v-else-if="part.type === 'strong'">{{ part.content }}</strong><span v-else>{{ part.content }}</span>
                </template>
              </p>
              <blockquote v-else-if="block.type === 'quote'">
                <template v-for="(part, partIndex) in formatInline(block.content ?? '')" :key="partIndex">
                  <code v-if="part.type === 'code'">{{ part.content }}</code><strong v-else-if="part.type === 'strong'">{{ part.content }}</strong><span v-else>{{ part.content }}</span>
                </template>
              </blockquote>
              <ul v-else-if="block.type === 'unordered-list'">
                <li v-for="(item, itemIndex) in block.items ?? []" :key="itemIndex">
                  <template v-for="(part, partIndex) in formatInline(item)" :key="partIndex">
                    <code v-if="part.type === 'code'">{{ part.content }}</code><strong v-else-if="part.type === 'strong'">{{ part.content }}</strong><span v-else>{{ part.content }}</span>
                  </template>
                </li>
              </ul>
              <ol v-else-if="block.type === 'ordered-list'">
                <li v-for="(item, itemIndex) in block.items ?? []" :key="itemIndex">
                  <template v-for="(part, partIndex) in formatInline(item)" :key="partIndex">
                    <code v-if="part.type === 'code'">{{ part.content }}</code><strong v-else-if="part.type === 'strong'">{{ part.content }}</strong><span v-else>{{ part.content }}</span>
                  </template>
                </li>
              </ol>
              <pre v-else-if="block.type === 'code'"><code>{{ block.content }}</code></pre>
              <div v-else-if="block.type === 'table'" class="ai-assistant__table-wrap">
                <table>
                  <thead>
                    <tr><th v-for="(cell, cellIndex) in block.rows?.[0] ?? []" :key="cellIndex">{{ cell }}</th></tr>
                  </thead>
                  <tbody>
                    <tr v-for="(row, rowIndex) in block.rows?.slice(1) ?? []" :key="rowIndex">
                      <td v-for="(cell, cellIndex) in row" :key="cellIndex">
                        <template v-for="(part, partIndex) in formatInline(cell)" :key="partIndex">
                          <code v-if="part.type === 'code'">{{ part.content }}</code><strong v-else-if="part.type === 'strong'">{{ part.content }}</strong><span v-else>{{ part.content }}</span>
                        </template>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </template>
          </div>
          <p v-else class="ai-assistant__user-content">{{ message.content }}</p>
          <section v-if="message.role === 'assistant' && message.analysis" class="ai-assistant__analysis" data-test="ai-analysis-card">
            <strong>结论</strong>
            <p>{{ message.analysis.conclusion }}</p>
            <small>{{ message.analysis.timeRange }}</small>
            <strong>数据依据</strong>
            <ul>
              <li v-for="metric in message.analysis.evidence" :key="metric.name">
                {{ metric.name }}：{{ metric.value }}（{{ metric.range }}）
              </li>
            </ul>
            <strong>风险/异常</strong>
            <ul><li v-for="risk in message.analysis.risks" :key="risk">{{ risk }}</li></ul>
            <strong>建议的下一步</strong>
            <ul><li v-for="suggestion in message.analysis.suggestions" :key="suggestion">{{ suggestion }}</li></ul>
          </section>
          <button
            v-if="message.role === 'assistant' && message.draft?.fields && Object.keys(message.draft.fields).length"
            class="ai-assistant__apply-draft"
            type="button"
            @click="applyDraft(message)"
          >
            填入当前表单
          </button>
        </article>
        <article v-if="loading" class="ai-assistant__message is-assistant">正在整理当前页面信息...</article>
      </div>

      <p v-if="error" class="ai-assistant__error" data-test="ai-error">{{ error }}</p>

      <div v-if="hasConversation && quickActions.length" class="ai-assistant__quick-actions ai-assistant__quick-actions--docked" data-test="ai-quick-actions">
        <button
          v-for="action in quickActions"
          :key="`${action.intent}-${action.label}`"
          type="button"
          :disabled="loading"
          @click="requestQuickAction(action)"
        >
          {{ action.label }}
        </button>
      </div>

      <form class="ai-assistant__form" @submit.prevent="sendMessage()">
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

      <div v-if="!hasConversation && quickActions.length" class="ai-assistant__quick-actions ai-assistant__quick-actions--welcome" data-test="ai-quick-actions">
        <span class="ai-assistant__quick-actions-label">{{ pageContext.title }} · 快捷提问</span>
        <div class="ai-assistant__quick-actions-list">
          <button
            v-for="action in quickActions"
            :key="`${action.intent}-${action.label}`"
            type="button"
            :disabled="loading"
            @click="requestQuickAction(action)"
          >
            {{ action.label }}
          </button>
        </div>
      </div>
    </section>

    <button class="ai-assistant__trigger" type="button" data-test="ai-trigger" aria-label="打开 AI 助手" @click="open = !open">
      <span class="ai-assistant__trigger-halo" aria-hidden="true" />
      <span class="ai-assistant__trigger-orbit" aria-hidden="true" />
      <span class="ai-assistant__trigger-core"><el-icon><Icons.Service /></el-icon></span>
      <span class="ai-assistant__trigger-tooltip">实验室 AI 助手</span>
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

.ai-assistant__quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.ai-assistant__capabilities-error {
  margin: 0;
  color: #9a6700;
  font-size: 12px;
  line-height: 1.5;
}

.ai-assistant__quick-actions button,
.ai-assistant__apply-draft {
  border: 1px solid rgba(47, 111, 94, 0.3);
  border-radius: 6px;
  background: #fff;
  color: #2f6f5e;
  cursor: pointer;
  font: inherit;
  font-size: 12px;
}

.ai-assistant__quick-actions button {
  padding: 5px 8px;
}

.ai-assistant__apply-draft {
  display: block;
  margin-top: 8px;
  padding: 5px 8px;
}

.ai-assistant__quick-actions button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.ai-workflow,
.ai-direct-action,
.ai-action-preview {
  border: 1px solid rgba(47, 111, 94, 0.22);
  border-radius: 8px;
  padding: 10px;
  background: #f6fbf8;
}

.ai-workflow__header,
.ai-direct-action__header,
.ai-workflow__steps,
.ai-workflow__resume,
.ai-action-preview {
  display: flex;
  align-items: center;
  gap: 6px;
}

.ai-workflow__header {
  justify-content: space-between;
}

.ai-direct-action__header {
  justify-content: space-between;
}

.ai-workflow button,
.ai-direct-action button,
.ai-workflow input,
.ai-direct-action input,
.ai-workflow select,
.ai-direct-action select,
.ai-workflow textarea,
.ai-direct-action textarea,
.ai-action-preview button {
  border: 1px solid rgba(47, 111, 94, 0.3);
  border-radius: 6px;
  background: #fff;
  color: #24413b;
  font: inherit;
  font-size: 12px;
}

.ai-workflow button,
.ai-direct-action button,
.ai-action-preview button {
  padding: 5px 8px;
  cursor: pointer;
}

.ai-workflow__resume {
  margin-top: 8px;
  flex-wrap: wrap;
}

.ai-workflow__steps {
  margin: 9px 0;
  flex-wrap: wrap;
}

.ai-workflow__steps span {
  color: #78857f;
  font-size: 11px;
}

.ai-workflow__steps .is-completed {
  color: #2f6f5e;
}

.ai-workflow__steps .is-in_progress,
.ai-workflow__steps .is-awaiting_confirmation {
  color: #9a6700;
  font-weight: 700;
}

.ai-workflow__form {
  display: grid;
  gap: 7px;
}

.ai-workflow input,
.ai-direct-action input,
.ai-workflow select,
.ai-direct-action select,
.ai-workflow textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 6px 8px;
}

.ai-workflow__safety p,
.ai-action-preview p,
.ai-workflow__completed,
.ai-workflow__current {
  margin: 8px 0;
  font-size: 12px;
  line-height: 1.5;
}

.ai-action-preview {
  margin-top: 9px;
  display: block;
}

.ai-action-preview button + button {
  margin-left: 6px;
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

.ai-assistant__analysis {
  display: grid;
  gap: 5px;
  margin-top: 10px;
  padding: 9px;
  border: 1px solid rgba(47, 111, 94, 0.22);
  border-radius: 7px;
  background: #fff;
  font-size: 12px;
}

.ai-assistant__analysis strong {
  color: #2f6f5e;
}

.ai-assistant__analysis p,
.ai-assistant__analysis ul {
  margin: 0;
}

.ai-assistant__analysis ul {
  padding-left: 18px;
}

.ai-assistant__analysis small {
  color: #6d7a75;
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

/* V5：实验室操作舱 */
.ai-assistant {
  display: block;
  z-index: 1000;
}

.ai-assistant.is-dragging,
.ai-assistant.is-dragging * {
  cursor: grabbing !important;
  user-select: none;
}

.ai-assistant__panel {
  position: absolute;
  right: 0;
  bottom: 66px;
  width: min(420px, calc(100vw - 32px));
  height: min(640px, calc(100vh - 64px));
  border: 1px solid rgba(36, 65, 59, 0.18);
  border-radius: 18px;
  background: #f8fbf8;
  box-shadow: 0 24px 60px rgba(16, 41, 34, 0.24), 0 2px 8px rgba(16, 41, 34, 0.08);
}

.ai-assistant__header {
  min-height: 62px;
  padding: 13px 16px;
  cursor: grab;
  background: #173f36;
  border-bottom: 1px solid rgba(190, 228, 204, 0.18);
}

.ai-assistant__header strong {
  letter-spacing: 0.02em;
}

.ai-assistant__header strong::before {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 7px;
  border-radius: 50%;
  background: #9fe0a9;
  box-shadow: 0 0 0 4px rgba(159, 224, 169, 0.12);
  content: '';
  vertical-align: 1px;
}

.ai-assistant__header span {
  color: rgba(236, 250, 241, 0.68);
}

.ai-assistant__header-actions {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.ai-assistant__header button {
  width: 30px;
  height: 30px;
  border: 1px solid rgba(232, 251, 239, 0.16);
  background: rgba(255, 255, 255, 0.08);
  transition: background 160ms ease, transform 160ms ease;
}

.ai-assistant__header button:hover {
  background: rgba(255, 255, 255, 0.18);
  transform: translateY(-1px);
}

.ai-assistant__messages {
  gap: 12px;
  padding: 16px;
  background: #f8fbf8;
}

.ai-assistant__messages.is-welcome {
  justify-content: center;
}

.ai-assistant__messages.is-welcome .ai-workflow {
  order: 2;
}

.ai-assistant__messages.is-welcome .ai-assistant__message.is-welcome {
  order: 1;
}

.ai-assistant__quick-actions {
  flex-wrap: nowrap;
  align-items: center;
  gap: 8px;
}

.ai-assistant__quick-actions button,
.ai-assistant__apply-draft {
  border-color: rgba(41, 108, 88, 0.25);
  border-radius: 999px;
  background: #fff;
  color: #215f4d;
  box-shadow: 0 1px 2px rgba(18, 49, 40, 0.04);
  font-weight: 600;
  transition: border-color 160ms ease, background 160ms ease, transform 160ms ease;
}

.ai-assistant__quick-actions button:hover:not(:disabled),
.ai-assistant__apply-draft:hover {
  border-color: rgba(41, 108, 88, 0.52);
  background: #edf8f0;
  transform: translateY(-1px);
}

.ai-assistant__quick-actions--docked {
  overflow-x: auto;
  padding: 9px 14px;
  border-top: 1px solid rgba(36, 65, 59, 0.1);
  background: #f0f6f1;
  scrollbar-width: thin;
}

.ai-assistant__quick-actions--docked button {
  flex: 0 0 auto;
  padding: 6px 10px;
}

.ai-assistant__quick-actions--welcome {
  display: grid;
  gap: 8px;
  padding: 0 16px 15px;
  background: #fff;
}

.ai-assistant__quick-actions-label {
  color: #70857c;
  font-size: 11px;
  letter-spacing: 0.03em;
}

.ai-assistant__quick-actions-list {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}

.ai-assistant__quick-actions--welcome button {
  padding: 7px 11px;
  background: #f5faf6;
}

.ai-workflow,
.ai-direct-action,
.ai-action-preview {
  border-color: rgba(47, 111, 94, 0.2);
  border-radius: 12px;
  background: #f3f9f4;
}

.ai-assistant__message {
  max-width: 90%;
  padding: 11px 13px;
  border-radius: 14px;
  color: #1e3f36;
  line-height: 1.68;
  white-space: normal;
}

.ai-assistant__message.is-assistant {
  border: 1px solid rgba(46, 108, 89, 0.1);
  background: #edf6ef;
}

.ai-assistant__message.is-user {
  border-bottom-right-radius: 4px;
  background: #d7eee0;
}

.ai-assistant__message.is-welcome {
  max-width: 100%;
  padding: 18px;
  border: 0;
  background: transparent;
  color: #2a4c42;
  font-size: 15px;
  text-align: center;
}

.ai-assistant__message-content > :first-child,
.ai-assistant__user-content {
  margin-top: 0;
}

.ai-assistant__message-content > :last-child,
.ai-assistant__user-content {
  margin-bottom: 0;
}

.ai-assistant__message-content h4 {
  margin: 2px 0 8px;
  color: #1f5848;
  font-size: 14px;
  line-height: 1.45;
}

.ai-assistant__message-content p {
  margin: 0 0 8px;
}

.ai-assistant__message-content ul,
.ai-assistant__message-content ol {
  margin: 5px 0 9px;
  padding-left: 20px;
}

.ai-assistant__message-content li + li {
  margin-top: 3px;
}

.ai-assistant__message-content blockquote {
  margin: 8px 0;
  padding: 5px 0 5px 10px;
  border-left: 3px solid #83b99b;
  color: #47645a;
}

.ai-assistant__message-content code {
  padding: 1px 4px;
  border-radius: 4px;
  background: rgba(31, 88, 72, 0.1);
  color: #155a46;
  font-family: Consolas, 'SFMono-Regular', monospace;
  font-size: 0.88em;
}

.ai-assistant__message-content pre {
  overflow-x: auto;
  margin: 9px 0;
  padding: 10px;
  border-radius: 8px;
  background: #173f36;
  color: #e8f7ed;
  line-height: 1.55;
}

.ai-assistant__message-content pre code {
  padding: 0;
  background: transparent;
  color: inherit;
}

.ai-assistant__user-content {
  white-space: pre-wrap;
}

.ai-assistant__analysis {
  gap: 6px;
  margin-top: 12px;
  padding: 11px;
  border-color: rgba(47, 111, 94, 0.2);
  border-radius: 10px;
  background: #fbfefb;
}

.ai-assistant__analysis strong {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #1f6a53;
}

.ai-assistant__analysis strong::before {
  width: 4px;
  height: 12px;
  border-radius: 4px;
  background: #76b88d;
  content: '';
}

.ai-assistant__form {
  gap: 9px;
  padding: 12px 14px;
  border-top-color: rgba(36, 65, 59, 0.1);
  background: #fff;
}

.ai-assistant__form textarea {
  min-height: 46px;
  border-radius: 12px;
  border-color: rgba(36, 65, 59, 0.16);
  background: #f6faf7;
  transition: border-color 160ms ease, box-shadow 160ms ease;
}

.ai-assistant__form textarea:focus {
  border-color: #4a9675;
  box-shadow: 0 0 0 3px rgba(74, 150, 117, 0.12);
}

.ai-assistant__form button {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: #246c56;
  box-shadow: 0 6px 14px rgba(36, 108, 86, 0.22);
  transition: background 160ms ease, transform 160ms ease;
}

.ai-assistant__form button:hover:not(:disabled) {
  background: #1b5b47;
  transform: translateY(-1px);
}

.ai-assistant__trigger {
  position: relative;
  isolation: isolate;
  width: 56px;
  height: 56px;
  overflow: visible;
  border-radius: 50%;
  background: #235f4d;
  box-shadow: 0 12px 28px rgba(20, 67, 53, 0.3);
  transition: transform 180ms ease, box-shadow 180ms ease;
}

.ai-assistant__trigger:hover {
  box-shadow: 0 16px 34px rgba(20, 67, 53, 0.38);
  transform: translateY(-3px) scale(1.04);
}

.ai-assistant__trigger-core {
  position: relative;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border: 1px solid rgba(225, 255, 235, 0.48);
  border-radius: 50%;
  background: #2f8066;
  color: #fff;
  font-size: 20px;
}

.ai-assistant__trigger-halo,
.ai-assistant__trigger-orbit {
  position: absolute;
  inset: -6px;
  z-index: -1;
  border: 1px solid rgba(129, 211, 156, 0.55);
  border-radius: 50%;
  animation: ai-energy-breathe 3.2s ease-in-out infinite;
}

.ai-assistant__trigger-orbit {
  inset: -10px;
  border-color: rgba(129, 211, 156, 0.24);
  animation-delay: 1.1s;
}

.ai-assistant__trigger-tooltip {
  position: absolute;
  right: 66px;
  bottom: 8px;
  width: max-content;
  padding: 6px 9px;
  border-radius: 7px;
  background: #173f36;
  color: #fff;
  font-size: 12px;
  font-weight: 500;
  opacity: 0;
  pointer-events: none;
  transform: translateX(5px);
  transition: opacity 160ms ease, transform 160ms ease;
}

.ai-assistant__trigger:hover .ai-assistant__trigger-tooltip,
.ai-assistant__trigger:focus-visible .ai-assistant__trigger-tooltip {
  opacity: 1;
  transform: translateX(0);
}

@keyframes ai-energy-breathe {
  0%, 100% { opacity: 0.28; transform: scale(0.9); }
  50% { opacity: 0.72; transform: scale(1.06); }
}

@media (max-width: 720px) {
  .ai-assistant {
    left: auto !important;
    top: auto !important;
    right: 16px !important;
    bottom: 16px !important;
  }

  .ai-assistant__panel {
    position: absolute !important;
    right: 0 !important;
    bottom: 66px !important;
    left: auto !important;
    top: auto !important;
    width: min(420px, calc(100vw - 32px));
    height: min(560px, calc(100vh - 92px));
  }

  .ai-assistant__quick-actions-list {
    justify-content: flex-start;
  }
}

@media (prefers-reduced-motion: reduce) {
  .ai-assistant__trigger,
  .ai-assistant__header button,
  .ai-assistant__quick-actions button,
  .ai-assistant__form button,
  .ai-assistant__trigger-halo,
  .ai-assistant__trigger-orbit {
    animation: none;
    transition: none;
  }
}

/* V5.1：回答区按实验室报告阅读，而非按聊天气泡堆叠。 */
.ai-assistant__message.is-assistant:not(.is-welcome) {
  align-self: stretch;
  max-width: none;
  padding: 15px 16px;
  border: 1px solid #d6e6db;
  border-left: 4px solid #4b9276;
  border-radius: 12px 16px 16px 12px;
  background: #ffffff;
  box-shadow: 0 4px 12px rgba(24, 67, 53, 0.05);
}

.ai-assistant__message-content {
  color: #1b3931;
  font-family: 'Microsoft YaHei UI', 'Noto Sans CJK SC', sans-serif;
  font-size: 14px;
  letter-spacing: 0.01em;
  overflow-wrap: anywhere;
}

.ai-assistant__message-content h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 3px 0 13px;
  padding-bottom: 9px;
  border-bottom: 1px solid #dce9e1;
  color: #14533f;
  font-family: 'Microsoft YaHei UI', 'Noto Sans CJK SC', sans-serif;
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 0.02em;
  text-decoration: none;
}

.ai-assistant__message-content h4::before {
  width: 7px;
  height: 22px;
  border-radius: 5px;
  background: #4b9276;
  box-shadow: 0 0 0 4px #e7f2eb;
  content: '';
}

.ai-assistant__message-content p {
  margin: 0 0 12px;
  line-height: 1.82;
}

.ai-assistant__message-content strong {
  color: #116047;
  font-weight: 800;
}

.ai-assistant__message-content ul,
.ai-assistant__message-content ol {
  display: grid;
  gap: 7px;
  margin: 8px 0 14px;
  padding-left: 22px;
}

.ai-assistant__message-content li::marker {
  color: #4b9276;
  font-weight: 800;
}

.ai-assistant__message-content blockquote {
  margin: 12px 0;
  padding: 9px 12px;
  border-left: 3px solid #77ad92;
  border-radius: 0 8px 8px 0;
  background: #f3f8f5;
  color: #405f54;
}

.ai-assistant__table-wrap {
  overflow-x: auto;
  margin: 13px 0 15px;
  border: 1px solid #d6e6db;
  border-radius: 10px;
  background: #fbfdfb;
  scrollbar-color: #8ab8a0 transparent;
  scrollbar-width: thin;
}

.ai-assistant__table-wrap table {
  width: 100%;
  min-width: 480px;
  border-collapse: collapse;
  color: #29473e;
  font-size: 13px;
  line-height: 1.62;
}

.ai-assistant__table-wrap th,
.ai-assistant__table-wrap td {
  padding: 9px 10px;
  border-bottom: 1px solid #e0ebe4;
  text-align: left;
  vertical-align: top;
}

.ai-assistant__table-wrap th {
  position: sticky;
  top: 0;
  background: #eaf4ed;
  color: #155740;
  font-weight: 800;
  white-space: nowrap;
}

.ai-assistant__table-wrap tr:last-child td {
  border-bottom: 0;
}

.ai-assistant__table-wrap td:first-child {
  min-width: 92px;
  font-weight: 700;
  white-space: nowrap;
}

.ai-assistant__message.is-user {
  max-width: 84%;
  padding: 12px 15px;
  border-radius: 16px 16px 4px 16px;
  background: #d8efe1;
  box-shadow: none;
}
</style>
