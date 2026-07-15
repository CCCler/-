<script setup lang="ts">
import * as Icons from '@element-plus/icons-vue'
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch, type CSSProperties } from 'vue'
import { ApiBusinessError } from '../api/client'
import { aiApi, businessApi, extensionApi, memberCApi } from '../api/modules'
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

type SafetyQualification = {
  qualified?: boolean
  requiredCount?: number
  passedCount?: number
  studiedCount?: number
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
const refreshing = ref(false)
const composing = ref(false)
const error = ref('')
const capabilitiesError = ref('')
const capabilities = ref<AiCapabilityAction[]>([])
const capabilitiesLoaded = ref(false)
const safetyQualification = ref<SafetyQualification | null>(null)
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
const safetySelfCheck = reactive({
  admission: false,
  experiment: false,
  emergency: false,
})
const messages = ref<UiMessage[]>([welcomeMessage()])
const listRef = ref<HTMLElement | null>(null)
const panelRef = ref<HTMLElement | null>(null)
const position = ref<AssistantPosition | null>(null)
const dragging = ref(false)
const viewportWidth = ref(typeof window === 'undefined' ? 1024 : window.innerWidth)
let dragStart: { pointerX: number; pointerY: number; panelX: number; panelY: number } | null = null

const canSend = computed(() => input.value.trim().length > 0 && !loading.value)
const isStudent = computed(() => props.pageContext.recordSummary?.userType === 'student')
const hasConversation = computed(() => messages.value.some((message) => message.role === 'user'))
const conversationMessages = computed(() => hasConversation.value ? messages.value.slice(1) : [])
const displayError = computed(() => error.value || capabilitiesError.value)
const isMobileViewport = computed(() => viewportWidth.value <= 720)
const panelStyle = computed<CSSProperties>(() => {
  if (!position.value || isMobileViewport.value) return {}
  return { position: 'fixed', left: `${position.value.x}px`, top: `${position.value.y}px`, right: 'auto', bottom: 'auto' }
})
const quickActions = computed(() => {
  const matchingActions = capabilities.value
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
  })
  if (!isStudent.value) return matchingActions
  return matchingActions.filter((action) => !['analyze_operations', 'draft_approval', 'draft_safety'].includes(action.intent))
})
const workflowStep = computed(() => workflow.value?.steps.find((step) => step.stepKey === workflow.value?.currentStep) ?? null)
const canConfirmSafetySelfCheck = computed(() => !isStudent.value || (
  safetyQualification.value?.qualified === true
  && safetySelfCheck.admission
  && safetySelfCheck.experiment
  && safetySelfCheck.emergency
))
const safetyQualificationText = computed(() => {
  if (!isStudent.value) return ''
  if (!safetyQualification.value) return '正在核验安全准入资格，请稍候。'
  if (safetyQualification.value.qualified) return '安全准入资格已通过。'
  const { passedCount = 0, requiredCount = 0 } = safetyQualification.value
  return `安全准入暂未完成（已完成 ${passedCount}/${requiredCount} 项）。请先完成安全学习和承诺确认。`
})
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
  await reloadAssistant()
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
    error.value = friendlyError(exception, '请稍后重试，或检查后端服务是否正常运行。')
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

function friendlyError(exception: unknown, fallback: string) {
  logAssistantError('request', exception)
  if (exception instanceof ApiBusinessError
    && exception.code < 50000
    && exception.message
    && !/服务器内部错误|internal server error/i.test(exception.message)) {
    return exception.message
  }
  return fallback
}

function logAssistantError(context: string, exception: unknown) {
  if (import.meta.env.DEV && import.meta.env.MODE !== 'test') {
    console.error(`[AI Assistant] ${context}`, exception)
  }
}

async function reloadAssistant(force = false) {
  if (refreshing.value) return
  refreshing.value = true
  error.value = ''
  capabilitiesError.value = ''
  if (force) {
    capabilitiesLoaded.value = false
    workflowResources.rooms = []
    workflowResources.equipment = []
    workflowResources.materials = []
  }
  await loadSafetyQualification()
  try {
    if (!capabilitiesLoaded.value) {
      capabilities.value = (await aiApi.capabilities()).actions ?? []
      capabilitiesLoaded.value = true
    }
  } catch (exception) {
    capabilities.value = []
    capabilitiesError.value = friendlyError(exception, '请稍后重试，或检查后端服务是否正常运行。')
  }
  try {
    workflowSummaries.value = await aiApi.workflows()
  } catch (exception) {
    workflowSummaries.value = []
    logAssistantError('workflows', exception)
  }
  await loadWorkflowResources()
  refreshing.value = false
}

async function loadSafetyQualification() {
  if (!isStudent.value) {
    safetyQualification.value = null
    return
  }
  try {
    safetyQualification.value = await extensionApi.safetyTrainingQualification() as SafetyQualification
  } catch (exception) {
    safetyQualification.value = null
    logAssistantError('safety qualification', exception)
  }
}

function retryAssistant() {
  void reloadAssistant(true)
}

function handleComposerKeydown(event: KeyboardEvent) {
  if (event.key !== 'Enter' || event.shiftKey || event.isComposing || composing.value) return
  event.preventDefault()
  if (canSend.value) void sendMessage()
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

function stepLabel(stepKey: AiWorkflowStep['stepKey']) {
  if (stepKey === 'safety_check' && isStudent.value) return '安全自查'
  return stepLabels[stepKey]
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

function resetSafetySelfCheck() {
  Object.assign(safetySelfCheck, { admission: false, experiment: false, emergency: false })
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
    error.value = friendlyError(exception, '资源选项暂时无法加载，请稍后重试。')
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
    error.value = friendlyError(exception, '生成执行预览失败，请检查填写内容。')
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
    error.value = friendlyError(exception, '确认执行失败，请重新预览。')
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
    resetSafetySelfCheck()
    await loadWorkflowResources()
    actionPreview.value = null
    workflowSummaries.value = [{ id: workflow.value.id, workflowNo: workflow.value.workflowNo, title: workflow.value.title, status: workflow.value.status, currentStep: workflow.value.currentStep }, ...workflowSummaries.value]
  } catch (exception) {
    error.value = friendlyError(exception, '创建筹备流程失败，请稍后重试。')
  } finally {
    workflowLoading.value = false
  }
}

async function resumeWorkflow(id: number) {
  workflowLoading.value = true
  try {
    workflow.value = await aiApi.workflow(id)
    syncWorkflowForm(workflowStep.value)
    resetSafetySelfCheck()
    await loadWorkflowResources()
    actionPreview.value = null
  } catch (exception) {
    error.value = friendlyError(exception, '加载筹备流程失败，请稍后重试。')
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
    error.value = friendlyError(exception, '生成执行预览失败，请检查当前步骤。')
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
    error.value = friendlyError(exception, '确认执行失败，请重新预览。')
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
  if (!canConfirmSafetySelfCheck.value) {
    error.value = '请先确认安全准入资格，并完成本次实验的全部安全自查项。'
    return
  }
  workflowLoading.value = true
  try {
    workflow.value = await aiApi.confirmSafety(workflow.value.id)
    workflowSummaries.value = workflowSummaries.value.filter((item) => item.id !== workflow.value?.id)
    actionPreview.value = null
  } catch (exception) {
    error.value = friendlyError(exception, '安全检查未完成，请稍后重试。')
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
        <div class="ai-assistant__identity">
          <span class="ai-assistant__status-dot" aria-hidden="true" />
          <div>
            <strong>实验室 AI 助手</strong>
            <span>{{ pageContext.title }}</span>
          </div>
        </div>
        <div class="ai-assistant__header-actions">
          <button
            type="button"
            aria-label="刷新助手"
            title="刷新助手"
            :disabled="refreshing"
            @pointerdown.stop
            @click="reloadAssistant(true)"
          >
            <el-icon :class="{ 'is-rotating': refreshing }"><Icons.Refresh /></el-icon>
          </button>
          <button type="button" aria-label="关闭助手" title="关闭助手" @pointerdown.stop @click="open = false">
            <el-icon><Icons.Close /></el-icon>
          </button>
        </div>
      </header>

      <main ref="listRef" class="ai-assistant__content">
        <section v-if="!hasConversation" class="ai-assistant__welcome" data-test="ai-welcome">
          <h2>你好，有什么可以帮你？</h2>
          <p>我可以分析设备数据、解释当前页面，或帮你生成相关说明。</p>
        </section>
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
        <section class="ai-workflow" :class="{ 'is-active': workflow }" data-test="ai-workflow">
          <button
            v-if="!workflow"
            class="ai-workflow__feature"
            type="button"
            :disabled="workflowLoading"
            aria-label="新建实验活动筹备"
            @click="startWorkflow"
          >
            <span class="ai-workflow__feature-icon" aria-hidden="true"><el-icon><Icons.Calendar /></el-icon></span>
            <span class="ai-workflow__feature-copy">
              <strong>实验活动筹备</strong>
              <small>创建实验活动并配置时间、人员和设备</small>
            </span>
            <span class="ai-workflow__feature-action">去创建 <el-icon><Icons.ArrowRight /></el-icon></span>
          </button>
          <div v-else class="ai-workflow__header">
            <strong>实验活动筹备</strong>
            <button v-if="workflow.status === 'in_progress'" type="button" :disabled="workflowLoading" @click="cancelWorkflow">取消</button>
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
                {{ stepLabel(step.stepKey) }}（{{ stepStatusLabel(step.status) }}）
              </span>
            </div>
            <p v-if="workflowStep" class="ai-workflow__current">当前步骤：{{ stepLabel(workflowStep.stepKey) }}（{{ stepStatusLabel(workflowStep.status) }}）</p>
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
              <template v-if="isStudent">
                <p data-test="ai-safety-qualification">{{ safetyQualificationText }}</p>
                <div class="ai-workflow__safety-checklist" data-test="ai-safety-self-check">
                  <label><input v-model="safetySelfCheck.admission" type="checkbox" :disabled="safetyQualification?.qualified !== true" />我已确认安全准入资格有效。</label>
                  <label><input v-model="safetySelfCheck.experiment" type="checkbox" :disabled="safetyQualification?.qualified !== true" />我已核对本次实验的场地、设备、耗材与个人防护要求。</label>
                  <label><input v-model="safetySelfCheck.emergency" type="checkbox" :disabled="safetyQualification?.qualified !== true" />我已了解风险提示、应急处置方式与隐患上报要求。</label>
                </div>
                <p v-if="safetyQualification?.qualified !== true" class="ai-workflow__safety-tip">完成安全学习和承诺确认后，才可确认本次实验安全自查。</p>
              </template>
              <p v-else>请确认场地、设备、耗材与人员安全要求均已核对完成。</p>
              <button type="button" :disabled="workflowLoading || !canConfirmSafetySelfCheck" @click="confirmSafety">
                {{ isStudent ? '确认完成安全自查' : '完成安全检查' }}
              </button>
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
          v-for="message in conversationMessages"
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
        <section v-if="displayError" class="ai-assistant__error" data-test="ai-error" role="alert">
          <span class="ai-assistant__error-icon" aria-hidden="true"><el-icon><Icons.WarningFilled /></el-icon></span>
          <span class="ai-assistant__error-copy">
            <strong>暂时无法获取数据</strong>
            <small :data-test="capabilitiesError ? 'ai-capabilities-error' : undefined">{{ displayError }}</small>
          </span>
          <button type="button" :disabled="refreshing" @click="retryAssistant">重新加载</button>
        </section>

      </main>

      <footer class="ai-assistant__footer">
        <section v-if="quickActions.length" class="ai-assistant__quick-actions" data-test="ai-quick-actions">
          <h3>推荐提问</h3>
          <div class="ai-assistant__quick-actions-list">
            <button
              v-for="(action, index) in quickActions.slice(0, 3)"
              :key="`${action.intent}-${action.label}`"
              type="button"
              :class="{ 'is-primary': index === 0 }"
              :disabled="loading"
              @click="requestQuickAction(action)"
            >
              {{ action.label }}
            </button>
          </div>
          <details v-if="quickActions.length > 3" class="ai-assistant__quick-actions-more">
            <summary>更多提问</summary>
            <div class="ai-assistant__quick-actions-list">
              <button
                v-for="action in quickActions.slice(3)"
                :key="`${action.intent}-${action.label}`"
                type="button"
                :disabled="loading"
                @click="requestQuickAction(action)"
              >
                {{ action.label }}
              </button>
            </div>
          </details>
        </section>
        <form class="ai-assistant__form" @submit.prevent="sendMessage()">
          <div class="ai-assistant__composer">
            <textarea
              v-model="input"
              rows="1"
              maxlength="2000"
              placeholder="输入你的问题，或选择上方推荐提问"
              data-test="ai-input"
              @compositionstart="composing = true"
              @compositionend="composing = false"
              @keydown="handleComposerKeydown"
            />
            <button type="submit" :disabled="!canSend" data-test="ai-send" aria-label="发送消息">
              <el-icon><Icons.Promotion /></el-icon>
            </button>
          </div>
          <p>AI 生成内容仅供参考</p>
        </form>
      </footer>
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



/* V6：轻量三段式助手面板。 */
.ai-assistant {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 1000;
  display: block;
  color: #19352f;
}

.ai-assistant.is-dragging,
.ai-assistant.is-dragging * {
  cursor: grabbing;
  user-select: none;
}

.ai-assistant__panel {
  position: absolute;
  right: 0;
  bottom: 68px;
  width: min(460px, calc(100vw - 32px));
  height: min(700px, calc(100dvh - 88px));
  min-height: min(520px, calc(100dvh - 88px));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid #d9e5e1;
  border-radius: 24px;
  background: #f7faf8;
  box-shadow: 0 16px 48px rgba(24, 77, 65, 0.16);
}

.ai-assistant__header {
  flex: 0 0 82px;
  min-height: 82px;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px 14px 20px;
  border: 0;
  background: linear-gradient(135deg, #174d41 0%, #216b59 100%);
  color: #fff;
  cursor: grab;
}

.ai-assistant__identity {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.ai-assistant__identity > div {
  min-width: 0;
}

.ai-assistant__status-dot {
  flex: 0 0 auto;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #9fe0a9;
  box-shadow: 0 0 0 5px rgba(159, 224, 169, 0.14);
}

.ai-assistant__header strong {
  display: block;
  overflow: hidden;
  color: #fff;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-assistant__header strong::before {
  content: none;
}

.ai-assistant__header span:not(.ai-assistant__status-dot) {
  display: block;
  margin-top: 4px;
  overflow: hidden;
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
  line-height: 1.4;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ai-assistant__header-actions {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-assistant__header button {
  width: 40px;
  height: 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  cursor: pointer;
  transition: background-color 180ms ease, border-color 180ms ease, transform 180ms ease;
}

.ai-assistant__header button:hover:not(:disabled) {
  border-color: rgba(255, 255, 255, 0.34);
  background: rgba(255, 255, 255, 0.18);
  transform: translateY(-1px);
}

.ai-assistant__header button:active:not(:disabled) {
  transform: translateY(0) scale(0.96);
}

.ai-assistant__header button:disabled {
  cursor: not-allowed;
  opacity: 0.48;
}

.ai-assistant__header button:focus-visible,
.ai-assistant__trigger:focus-visible,
.ai-workflow button:focus-visible,
.ai-direct-action button:focus-visible,
.ai-action-preview button:focus-visible,
.ai-assistant__quick-actions button:focus-visible,
.ai-assistant__error button:focus-visible,
.ai-assistant__composer button:focus-visible,
.ai-assistant__apply-draft:focus-visible,
.ai-assistant__quick-actions-more summary:focus-visible {
  outline: 3px solid rgba(121, 202, 171, 0.55);
  outline-offset: 2px;
}

.ai-assistant__header .is-rotating {
  animation: ai-assistant-rotate 900ms linear infinite;
}

.ai-assistant__content {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-x: hidden;
  overflow-y: auto;
  padding: 24px 22px;
  background: #f7faf8;
  scrollbar-color: #aac7bc transparent;
  scrollbar-width: thin;
  overscroll-behavior: contain;
}

.ai-assistant__welcome {
  flex: 0 0 auto;
  text-align: left;
}

.ai-assistant__welcome h2 {
  margin: 0;
  color: #19352f;
  font-size: 20px;
  font-weight: 650;
  line-height: 1.35;
}

.ai-assistant__welcome p {
  margin: 8px 0 0;
  color: #6f817c;
  font-size: 14px;
  line-height: 1.7;
}

.ai-workflow {
  flex: 0 0 auto;
  padding: 0;
  border: 0;
  border-radius: 16px;
  background: transparent;
}

.ai-workflow.is-active {
  padding: 16px;
  border: 1px solid #d9e5e1;
  background: #fff;
}

.ai-workflow__feature {
  width: 100%;
  min-width: 0;
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) auto;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border: 1px solid #d9e5e1;
  border-radius: 16px;
  background: #fff;
  color: #19352f;
  text-align: left;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(24, 77, 65, 0.03);
  transition: border-color 180ms ease, box-shadow 180ms ease, transform 180ms ease;
}

.ai-workflow__feature:hover:not(:disabled) {
  border-color: #9bbdb1;
  box-shadow: 0 8px 22px rgba(24, 77, 65, 0.09);
  transform: translateY(-2px);
}

.ai-workflow__feature:active:not(:disabled) {
  transform: translateY(0);
}

.ai-workflow__feature:disabled {
  cursor: wait;
  opacity: 0.58;
}

.ai-workflow__feature-icon {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #eaf4f0;
  color: #1f6f5c;
  font-size: 21px;
}

.ai-workflow__feature-copy {
  min-width: 0;
}

.ai-workflow__feature-copy strong,
.ai-workflow__feature-copy small {
  display: block;
}

.ai-workflow__feature-copy strong {
  color: #19352f;
  font-size: 15px;
  font-weight: 650;
  line-height: 1.4;
}

.ai-workflow__feature-copy small {
  margin-top: 4px;
  color: #6f817c;
  font-size: 12px;
  line-height: 1.55;
}

.ai-workflow__feature-action {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: #1f6f5c;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
}

.ai-workflow__header,
.ai-direct-action__header,
.ai-workflow__steps,
.ai-workflow__resume,
.ai-action-preview {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ai-workflow__header,
.ai-direct-action__header {
  justify-content: space-between;
}

.ai-direct-action,
.ai-action-preview {
  padding: 14px;
  border: 1px solid #d9e5e1;
  border-radius: 16px;
  background: #fff;
}

.ai-workflow__header > strong,
.ai-direct-action__header > strong {
  color: #19352f;
  font-size: 15px;
  font-weight: 650;
}

.ai-workflow button:not(.ai-workflow__feature),
.ai-direct-action button,
.ai-action-preview button,
.ai-assistant__apply-draft {
  min-height: 34px;
  padding: 6px 11px;
  border: 1px solid #c8dcd5;
  border-radius: 9px;
  background: #fff;
  color: #1f6f5c;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 180ms ease, border-color 180ms ease, transform 180ms ease;
}

.ai-workflow button:not(.ai-workflow__feature):hover:not(:disabled),
.ai-direct-action button:hover:not(:disabled),
.ai-action-preview button:hover:not(:disabled),
.ai-assistant__apply-draft:hover:not(:disabled) {
  border-color: #8fb5a7;
  background: #eaf4f0;
  transform: translateY(-1px);
}

.ai-workflow button:active:not(:disabled),
.ai-direct-action button:active:not(:disabled),
.ai-action-preview button:active:not(:disabled),
.ai-assistant__apply-draft:active:not(:disabled) {
  transform: translateY(0);
}

.ai-workflow button:disabled,
.ai-direct-action button:disabled,
.ai-action-preview button:disabled {
  cursor: not-allowed;
  opacity: 0.48;
}

.ai-workflow__resume {
  margin-top: 10px;
  flex-wrap: wrap;
}

.ai-workflow__steps {
  margin: 12px 0;
  flex-wrap: wrap;
}

.ai-workflow__steps span {
  color: #788983;
  font-size: 11px;
}

.ai-workflow__steps .is-completed {
  color: #1f6f5c;
}

.ai-workflow__steps .is-in_progress,
.ai-workflow__steps .is-awaiting_confirmation {
  color: #9a6700;
  font-weight: 700;
}

.ai-workflow__form {
  display: grid;
  gap: 8px;
}

.ai-workflow input,
.ai-direct-action input,
.ai-workflow select,
.ai-direct-action select,
.ai-workflow textarea,
.ai-direct-action textarea {
  width: 100%;
  min-height: 38px;
  box-sizing: border-box;
  padding: 8px 10px;
  border: 1px solid #d9e5e1;
  border-radius: 9px;
  background: #fff;
  color: #19352f;
  font-size: 13px;
  outline: none;
}

.ai-workflow__safety p,
.ai-action-preview p,
.ai-workflow__completed,
.ai-workflow__current {
  margin: 10px 0;
  color: #526b64;
  font-size: 12px;
  line-height: 1.6;
}

.ai-workflow__safety-checklist {
  display: grid;
  gap: 8px;
  margin: 10px 0;
}

.ai-workflow__safety-checklist label {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  color: #526b64;
  font-size: 12px;
  line-height: 1.55;
}

.ai-workflow__safety-checklist input {
  flex: 0 0 auto;
  width: 16px;
  height: 16px;
  margin: 2px 0 0;
  accent-color: #1f6f5c;
}

.ai-workflow__safety-tip {
  color: #9a6700 !important;
}

.ai-action-preview {
  display: block;
  margin-top: 10px;
  background: #f7faf8;
}

.ai-action-preview button + button {
  margin-left: 6px;
}

.ai-workflow input:focus,
.ai-direct-action input:focus,
.ai-workflow select:focus,
.ai-direct-action select:focus,
.ai-workflow textarea:focus,
.ai-direct-action textarea:focus {
  border-color: #1f6f5c;
  box-shadow: 0 0 0 3px rgba(31, 111, 92, 0.1);
}

.ai-assistant__message {
  flex: 0 0 auto;
  box-sizing: border-box;
}

.ai-assistant__message.is-assistant:not(.is-welcome) {
  align-self: stretch;
  max-width: none;
  padding: 14px 15px;
  border: 1px solid #d9e5e1;
  border-left: 3px solid #6aa08f;
  border-radius: 12px 16px 16px 12px;
  background: #fff;
  box-shadow: 0 4px 14px rgba(24, 77, 65, 0.05);
}

.ai-assistant__message.is-user {
  align-self: flex-end;
  max-width: 86%;
  padding: 11px 14px;
  border-radius: 16px 16px 4px 16px;
  background: #dcefe7;
  color: #19352f;
  font-size: 14px;
  line-height: 1.65;
}

.ai-assistant__message-content {
  color: #1b3931;
  font-family: 'Microsoft YaHei UI', 'Noto Sans CJK SC', sans-serif;
  font-size: 14px;
  line-height: 1.75;
  overflow-wrap: anywhere;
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
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 2px 0 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #dce9e1;
  color: #14533f;
  font-size: 16px;
  font-weight: 700;
}

.ai-assistant__message-content h4::before {
  width: 6px;
  height: 20px;
  border-radius: 5px;
  background: #6aa08f;
  content: '';
}

.ai-assistant__message-content p {
  margin: 0 0 10px;
}

.ai-assistant__message-content ul,
.ai-assistant__message-content ol {
  display: grid;
  gap: 5px;
  margin: 7px 0 12px;
  padding-left: 21px;
}

.ai-assistant__message-content li::marker,
.ai-assistant__message-content strong {
  color: #1f6f5c;
}

.ai-assistant__message-content blockquote {
  margin: 10px 0;
  padding: 8px 11px;
  border-left: 3px solid #8db6a7;
  border-radius: 0 8px 8px 0;
  background: #f3f8f5;
  color: #405f54;
}

.ai-assistant__message-content code {
  padding: 1px 4px;
  border-radius: 4px;
  background: rgba(31, 111, 92, 0.1);
  color: #155a46;
  font-family: Consolas, 'SFMono-Regular', monospace;
  font-size: 0.88em;
}

.ai-assistant__message-content pre {
  overflow-x: auto;
  margin: 9px 0;
  padding: 10px;
  border-radius: 8px;
  background: #174d41;
  color: #e8f7ed;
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
  display: grid;
  gap: 6px;
  margin-top: 12px;
  padding: 11px;
  border: 1px solid #d9e5e1;
  border-radius: 10px;
  background: #f7faf8;
  color: #526b64;
  font-size: 12px;
}

.ai-assistant__analysis strong {
  color: #1f6f5c;
}

.ai-assistant__analysis p,
.ai-assistant__analysis ul {
  margin: 0;
}

.ai-assistant__analysis ul {
  padding-left: 18px;
}

.ai-assistant__analysis small {
  color: #6f817c;
}

.ai-assistant__table-wrap {
  overflow-x: auto;
  max-width: 100%;
  margin: 12px 0 14px;
  border: 1px solid #d9e5e1;
  border-radius: 10px;
  background: #fbfdfb;
}

.ai-assistant__table-wrap table {
  width: 100%;
  min-width: 480px;
  border-collapse: collapse;
  color: #29473e;
  font-size: 13px;
}

.ai-assistant__table-wrap th,
.ai-assistant__table-wrap td {
  padding: 9px 10px;
  border-bottom: 1px solid #e0ebe4;
  text-align: left;
  vertical-align: top;
}

.ai-assistant__table-wrap th {
  background: #eaf4f0;
  color: #155740;
  font-weight: 700;
  white-space: nowrap;
}

.ai-assistant__table-wrap tr:last-child td {
  border-bottom: 0;
}

.ai-assistant__apply-draft {
  display: block;
  margin-top: 8px;
}

.ai-assistant__error {
  flex: 0 0 auto;
  min-width: 0;
  display: grid;
  grid-template-columns: 32px minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  margin: 0;
  padding: 13px 14px;
  border: 1px solid #ffd1cc;
  border-radius: 16px;
  background: #fff1f0;
  color: #b42318;
}

.ai-assistant__error-icon {
  width: 32px;
  height: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: rgba(180, 35, 24, 0.09);
  font-size: 17px;
}

.ai-assistant__error-copy {
  min-width: 0;
}

.ai-assistant__error-copy strong,
.ai-assistant__error-copy small {
  display: block;
}

.ai-assistant__error-copy strong {
  font-size: 13px;
  font-weight: 650;
  line-height: 1.4;
}

.ai-assistant__error-copy small {
  margin-top: 3px;
  color: #8f332c;
  font-size: 12px;
  line-height: 1.5;
}

.ai-assistant__error button {
  min-height: 34px;
  padding: 6px 10px;
  border: 1px solid #e7aaa4;
  border-radius: 9px;
  background: #fff;
  color: #b42318;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color 180ms ease, transform 180ms ease;
}

.ai-assistant__error button:hover:not(:disabled) {
  background: #ffe5e2;
  transform: translateY(-1px);
}

.ai-assistant__error button:active:not(:disabled) {
  transform: translateY(0);
}

.ai-assistant__error button:disabled {
  cursor: not-allowed;
  opacity: 0.48;
}

.ai-assistant__quick-actions {
  flex: 0 0 auto;
  display: grid;
  gap: 10px;
  padding: 0;
  border: 0;
  background: transparent;
}

.ai-assistant__quick-actions h3 {
  margin: 0;
  color: #526b64;
  font-size: 13px;
  font-weight: 650;
  line-height: 1.4;
}

.ai-assistant__quick-actions-list {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-start;
  gap: 8px;
  min-width: 0;
}

.ai-assistant__quick-actions button {
  max-width: 100%;
  min-height: 38px;
  box-sizing: border-box;
  padding: 8px 13px;
  border: 1px solid #d9e5e1;
  border-radius: 999px;
  background: #fff;
  color: #526b64;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.3;
  white-space: normal;
  cursor: pointer;
  box-shadow: none;
  transition: background-color 180ms ease, border-color 180ms ease, color 180ms ease, transform 180ms ease;
}

.ai-assistant__quick-actions button.is-primary {
  border-color: #bdd8ce;
  background: #eaf4f0;
  color: #1f6f5c;
}

.ai-assistant__quick-actions button:hover:not(:disabled) {
  border-color: #9bbfb2;
  background: #eaf4f0;
  color: #1f6f5c;
  transform: translateY(-1px);
}

.ai-assistant__quick-actions button:active:not(:disabled) {
  border-color: #1f6f5c;
  color: #174d41;
  transform: translateY(0);
}

.ai-assistant__quick-actions button:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.ai-assistant__quick-actions-more {
  min-width: 0;
}

.ai-assistant__quick-actions-more summary {
  width: fit-content;
  border-radius: 8px;
  color: #1f6f5c;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.ai-assistant__quick-actions-more[open] summary {
  margin-bottom: 9px;
}

.ai-assistant__footer {
  flex: 0 0 auto;
  min-width: 0;
  border-top: 1px solid #d9e5e1;
  background: #fff;
}

.ai-assistant__footer > .ai-assistant__quick-actions {
  padding: 14px 18px 0;
}

.ai-assistant__form {
  display: block;
  padding: 12px 18px calc(14px + env(safe-area-inset-bottom));
  border: 0;
  background: transparent;
}

.ai-assistant__composer {
  min-width: 0;
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 6px 6px 6px 14px;
  border: 1px solid #d9e5e1;
  border-radius: 16px;
  background: #f7faf8;
  transition: border-color 180ms ease, box-shadow 180ms ease, background-color 180ms ease;
}

.ai-assistant__composer:focus-within {
  border-color: #1f6f5c;
  background: #fff;
  box-shadow: 0 0 0 4px rgba(31, 111, 92, 0.1);
}

.ai-assistant__composer textarea {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 42px;
  max-height: 120px;
  field-sizing: content;
  box-sizing: border-box;
  overflow-y: auto;
  resize: none;
  padding: 10px 0 8px;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: #19352f;
  font: inherit;
  font-size: 14px;
  line-height: 1.55;
  outline: none;
  box-shadow: none;
}

.ai-assistant__composer textarea::placeholder {
  color: #879792;
}

.ai-assistant__composer textarea:focus {
  border: 0;
  box-shadow: none;
}

.ai-assistant__composer button {
  flex: 0 0 42px;
  width: 42px;
  height: 42px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 12px;
  background: #1f6f5c;
  color: #fff;
  cursor: pointer;
  box-shadow: 0 5px 14px rgba(31, 111, 92, 0.2);
  transition: background-color 180ms ease, box-shadow 180ms ease, transform 180ms ease, opacity 180ms ease;
}

.ai-assistant__composer button:hover:not(:disabled) {
  background: #174d41;
  box-shadow: 0 7px 17px rgba(31, 111, 92, 0.25);
  transform: translateY(-1px);
}

.ai-assistant__composer button:active:not(:disabled) {
  transform: translateY(0) scale(0.96);
}

.ai-assistant__composer button:disabled {
  cursor: not-allowed;
  background: #b8c8c2;
  color: rgba(255, 255, 255, 0.76);
  box-shadow: none;
  opacity: 0.72;
}

.ai-assistant__form > p {
  margin: 8px 2px 0;
  color: #8a9994;
  font-size: 11px;
  line-height: 1.4;
  text-align: center;
}

.ai-assistant__trigger {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: #1f6f5c;
  color: #fff;
  cursor: pointer;
  box-shadow: 0 12px 28px rgba(24, 77, 65, 0.26);
  transition: box-shadow 180ms ease, transform 180ms ease;
}

.ai-assistant__trigger:hover {
  box-shadow: 0 16px 34px rgba(24, 77, 65, 0.34);
  transform: translateY(-2px);
}

.ai-assistant__trigger:active {
  transform: translateY(0) scale(0.97);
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
  border-radius: 8px;
  background: #174d41;
  color: #fff;
  font-size: 12px;
  font-weight: 500;
  opacity: 0;
  pointer-events: none;
  transform: translateX(5px);
  transition: opacity 180ms ease, transform 180ms ease;
}

.ai-assistant__trigger:hover .ai-assistant__trigger-tooltip,
.ai-assistant__trigger:focus-visible .ai-assistant__trigger-tooltip {
  opacity: 1;
  transform: translateX(0);
}

@keyframes ai-assistant-rotate {
  to { transform: rotate(360deg); }
}

@keyframes ai-energy-breathe {
  0%, 100% { opacity: 0.28; transform: scale(0.9); }
  50% { opacity: 0.72; transform: scale(1.06); }
}

@media (max-width: 720px) {
  .ai-assistant {
    right: 12px;
    bottom: calc(12px + env(safe-area-inset-bottom));
  }

  .ai-assistant__panel {
    position: fixed;
    inset: 8px 8px calc(76px + env(safe-area-inset-bottom)) 8px;
    width: auto;
    height: auto;
    min-height: 0;
    border-radius: 20px;
  }

  .ai-assistant__header {
    flex-basis: 80px;
    min-height: 80px;
    padding-inline: 16px;
  }

  .ai-assistant__header strong {
    font-size: 18px;
  }

  .ai-assistant__content {
    padding: 20px 16px;
  }

  .ai-workflow__feature {
    grid-template-columns: 44px minmax(0, 1fr) 20px;
    padding: 14px;
  }

  .ai-workflow__feature-action {
    width: 20px;
    overflow: hidden;
    color: transparent;
    white-space: nowrap;
  }

  .ai-workflow__feature-action .el-icon {
    color: #1f6f5c;
  }

  .ai-assistant__error {
    grid-template-columns: 32px minmax(0, 1fr);
  }

  .ai-assistant__error button {
    grid-column: 2;
    width: fit-content;
  }

  .ai-assistant__form {
    padding-inline: 14px;
  }

  .ai-assistant__footer > .ai-assistant__quick-actions {
    padding-inline: 14px;
  }
}

@media (max-width: 390px) {
  .ai-assistant__header-actions {
    gap: 6px;
  }

  .ai-assistant__header button {
    width: 38px;
    height: 38px;
  }

  .ai-assistant__quick-actions button {
    flex: 1 1 calc(50% - 4px);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ai-assistant *,
  .ai-assistant *::before,
  .ai-assistant *::after {
    scroll-behavior: auto;
    animation: none;
    transition: none;
  }

  .ai-workflow__feature:hover:not(:disabled),
  .ai-assistant__header button:hover:not(:disabled),
  .ai-assistant__quick-actions button:hover:not(:disabled),
  .ai-assistant__composer button:hover:not(:disabled),
  .ai-assistant__trigger:hover {
    transform: none;
  }
}
</style>
