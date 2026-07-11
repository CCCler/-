import type {
  ApprovalPayload,
  BorrowPayload,
  BusinessRecord,
  CurrentUser,
  EfficiencyOverview,
  EquipmentMaintenanceHistory,
  EquipmentRepairPayload,
  EquipmentRepairResult,
  EquipmentScanInfo,
  ExperimentSubmission,
  ExperimentSubmissionPayload,
  ExperimentTask,
  IotRealtime,
  LoginRequest,
  LoginResult,
  MaintenancePayload,
  MaterialApplicationPayload,
  Metric,
  PageResult,
  RegisterPayload,
  RegisterResult,
  ReservationPayload,
  ReportExportPayload,
  SafetyEventPayload,
  SensorReadingPayload,
  TrendPoint,
} from '../types/api'
import type {
  ApiClient,
  ApiLog,
  ApiToken,
  BackupRecord,
  DataDictionary,
  DeployConfig,
  ElnEntry,
  ElnNotebook,
  ElnReview,
  ElnVersion,
  ExtensionModuleOverview,
  InspectionApplication,
  InspectionReport,
  InspectionTask,
  PanoramaHotspot,
  PanoramaScene,
  ResearchActivity,
  ResearchActivityCreatePayload,
  ResearchMinutes,
  ResearchMinutesCreatePayload,
  ResearchOutput,
  ResearchOutputCreatePayload,
  ResearchProject,
  ResearchProjectOption,
  ResearchProjectCreatePayload,
  SampleRecord,
  ServerNode,
  SystemLog,
  VisitLog,
} from '../types/api'
import { http, isMockMode, makeMockResponse, mockDelay, unwrapApiResponse } from './client'

type BusinessModule = 'equipment' | 'rooms' | 'safety' | 'materials'

function normalizeUser(user: Partial<CurrentUser>): CurrentUser {
  return {
    id: user.id ?? 0,
    username: user.username ?? '',
    realName: user.realName ?? user.username ?? '',
    userType: user.userType ?? 'admin',
    dept: user.dept ?? '',
    status: user.status ?? 'enabled',
  }
}

function normalizeLoginResult(result: LoginResult): LoginResult {
  return {
    ...result,
    user: normalizeUser(result.user),
    permissions: result.permissions ?? [],
    menus: result.menus ?? [],
  }
}

function normalizeBusinessRecord(module: BusinessModule, item: Record<string, any>): BusinessRecord {
  const fallbackName = item.name ?? item.title ?? item.description ?? item.materialName ?? '-'
  const fallbackCode = item.code ?? item.assetNo ?? item.roomCode ?? item.eventNo ?? item.materialCode ?? item.applyNo ?? item.id

  if (module === 'safety') {
    return {
      id: item.id,
      code: fallbackCode,
      name: item.description ?? fallbackName,
      status: item.status,
      owner: item.reporterName ?? item.ownerName ?? '安全员',
      updatedAt: item.reportedAt ?? item.updatedAt ?? '',
      ...item,
    }
  }

  if (module === 'materials') {
    return {
      id: item.id,
      code: fallbackCode,
      name: fallbackName,
      status: item.status,
      owner: item.applicantName ?? item.category ?? '实验中心',
      updatedAt: item.updatedAt ?? item.createdAt ?? '',
      ...item,
    }
  }

  return {
    id: item.id,
    code: fallbackCode,
    name: fallbackName,
    status: item.status ?? item.openStatus ?? '',
    owner: item.owner ?? item.managerName ?? item.roomName ?? '实验中心',
    updatedAt: item.updatedAt ?? item.createdAt ?? '',
    ...item,
  }
}

function normalizeBusinessPage(module: BusinessModule, result: PageResult<Record<string, any>>): PageResult<BusinessRecord> {
  return {
    ...result,
    records: result.records.map((item) => normalizeBusinessRecord(module, item)),
  }
}

function normalizePageArray<T>(result: PageResult<T> | T[]): T[] {
  return Array.isArray(result) ? result : result.records
}

function extensionMock<T>(data: T): Promise<T> {
  return mockDelay(unwrapApiResponse(makeMockResponse(data)))
}

export const extensionModuleCatalog: ExtensionModuleOverview[] = [
  {
    key: 'sample',
    name: '样品送检',
    subsystem: '样品送检子系统',
    description: '管理样品登记、送检申请、检测排期、结果上传和报告归档。',
    roles: ['科研人员', '实验室管理员', '检测人员', '学院领导'],

    statuses: ['样品登记', '送检审核', '报告归档'],

    features: [
      { title: '样品登记', description: '登记样品编号、名称、来源实验室和送检项目。' },
      { title: '送检申请', description: '发起检测申请并进入管理员审核流程。' },
      { title: '检测任务分派', description: '将检测任务分派给检测人员并排期。' },
      { title: '检测结果上传', description: '上传检测结果、结论和过程附件。' },
      { title: '报告归档', description: '归档正式检测报告并供后续追溯。' },
    ],
    flow: ['样品登记', '送检申请', '检测任务分派', '检测结果上传', '报告归档'],
    tables: ['sample', 'inspection_application', 'inspection_task', 'inspection_report'],
    endpoints: [


      { feature: '样品登记', method: 'POST', path: '/api/samples', request: '样品名称、来源、送检项目', response: '样品编号、登记状态', permission: '科研人员/管理员', status: '已接入' },
      { feature: '送检申请', method: 'POST', path: '/api/inspection-applications', request: '样品编号、检测项目、申请说明', response: '申请编号、审核状态', permission: '科研人员', status: '已接入' },
      { feature: '检测任务分派', method: 'PUT', path: '/api/inspection-tasks/{id}/assign', request: '检测人员、排期日期', response: '任务编号、任务状态', permission: '实验室管理员', status: '已接入' },
      { feature: '报告归档', method: 'POST', path: '/api/inspection-reports', request: '任务编号、检测结论、报告文件', response: '报告编号、归档状态', permission: '检测人员', status: '已接入' },

    ],
  },
  {
    key: 'eln',
    name: '电子实验记录本',
    subsystem: '电子实验记录本子系统',
    description: '替代纸质实验记录，支持实验过程、数据、图片、附件和签名留痕，保证记录可追溯。',
    roles: ['学生', '任课教师', '科研人员', '实验室管理员'],

    statuses: ['实验记录', '教师批注', '版本留痕'],


    features: [
      { title: '记录本模板', description: '维护课程实验、科研实验等记录模板。' },
      { title: '实验记录填写', description: '填写实验步骤、数据、结论与过程说明。' },
      { title: '附件上传', description: '上传图片、数据文件和签名凭证。' },
      { title: '教师批注', description: '教师对提交记录进行批注和审核。' },
      { title: '版本留痕', description: '保留记录修改历史，支持版本追溯。' },
    ],
    flow: ['选择模板', '填写记录', '上传附件', '提交批注', '版本留痕'],
    tables: ['eln_notebook', 'eln_entry', 'eln_attachment', 'eln_review'],
    endpoints: [

      { feature: '创建记录本', method: 'POST', path: '/api/eln/notebooks', request: '标题、模板、所属实验', response: '记录本编号', permission: '学生/科研人员', status: '已接入' },
      { feature: '填写实验记录', method: 'POST', path: '/api/eln/entries', request: '记录本编号、正文、附件', response: '记录编号、版本号', permission: '学生/科研人员', status: '已接入' },
      { feature: '教师批注', method: 'POST', path: '/api/eln/reviews', request: '记录编号、批注意见、结论', response: '批注状态', permission: '任课教师', status: '已接入' },
      { feature: '版本查询', method: 'GET', path: '/api/eln/entries/{id}/versions', request: '记录 ID', response: '版本列表', permission: '相关参与人', status: '已接入' },

    ],
  },
  {
    key: 'research',
    name: '科研活动',
    subsystem: '科研活动管理子系统',
    description: '对科研项目、活动申请、会议记录、成果资料和实验资源占用进行统一管理。',
    roles: ['科研人员', '学院领导', '实验室管理员', '学生'],
    statuses: ['项目建档', '活动审批', '成果归档'],
    features: [
      { title: '科研项目台账', description: '维护项目编号、负责人、周期和状态。' },
      { title: '活动申请', description: '提交会议、研讨、测试等科研活动申请。' },
      { title: '资源占用', description: '登记实验室、设备、工作站等资源占用。' },
      { title: '会议纪要', description: '记录活动纪要和关键结论。' },
      { title: '成果归档', description: '归档论文、报告、专利和阶段成果。' },
    ],
    flow: ['项目建档', '活动申请', '资源占用', '领导审批', '成果归档'],
    tables: ['research_project', 'research_activity', 'activity_resource', 'research_minutes', 'research_output'],
    endpoints: [
      { feature: '项目台账', method: 'GET', path: '/api/research/projects', request: '无', response: '项目列表', permission: '科研相关角色', status: '已接入' },
      { feature: '项目建档', method: 'POST', path: '/api/research/projects', request: '项目名称、负责人、周期', response: '项目编号', permission: '科研人员', status: '已接入' },
      { feature: '活动列表', method: 'GET', path: '/api/research/activities', request: '无', response: '活动、资源、审批信息', permission: '科研相关角色', status: '已接入' },
      { feature: '活动申请', method: 'POST', path: '/api/research/activities', request: '项目编号、活动名称、资源', response: '活动编号、申请状态', permission: '科研人员', status: '已接入' },
      { feature: '活动审批', method: 'PUT', path: '/api/research/activities/{id}/approve', request: '审批结果、意见', response: '审批状态', permission: '学院领导/管理员', status: '已接入' },
      { feature: '会议纪要', method: 'POST', path: '/api/research/minutes', request: '活动、标题、纪要内容、附件', response: '纪要记录', permission: '科研人员', status: '已接入' },
      { feature: '成果归档', method: 'POST', path: '/api/research/outputs', request: '项目编号、成果类型、附件', response: '成果编号、归档状态', permission: '科研人员', status: '已接入' },
    ],
  },
  {
    key: 'panorama',
    name: '3D 全景展示',
    subsystem: '3D 全景展示子系统',
    description: '以全景图、热点标注和设备信息卡片展示实验室空间，支持教学展示和参观导览。',
    roles: ['访客', '学生', '实验室管理员', '学院领导'],
    statuses: ['全景导览', '热点标注', '访问记录'],
    features: [
      { title: '全景资源管理', description: '维护实验室全景图片或资源链接。' },
      { title: '热点标注', description: '标注设备、出口、安全设施等空间热点。' },
      { title: '设备信息弹窗', description: '展示热点关联设备和说明卡片。' },
      { title: '实验室导览', description: '为教学展示和参观提供导览入口。' },
      { title: '对外展示权限', description: '区分公开展示和内部展示范围。' },
    ],
    flow: ['上传全景资源', '维护热点', '配置可见性', '访问导览', '记录访问日志'],
    tables: ['panorama_scene', 'panorama_hotspot', 'file_resource', 'visit_log'],
    endpoints: [
      { feature: '全景列表', method: 'GET', path: '/api/panoramas', request: '可见范围、实验室', response: '场景列表', permission: '公开/内部', status: '规划中' },
      { feature: '热点标注', method: 'POST', path: '/api/panoramas/{id}/hotspots', request: '热点名称、坐标、说明', response: '热点编号', permission: '实验室管理员', status: '规划中' },
      { feature: '场景资源', method: 'GET', path: '/api/panoramas/{id}/scene', request: '场景 ID', response: '全景资源与热点', permission: '公开/内部', status: '规划中' },
      { feature: '访问记录', method: 'POST', path: '/api/visit-logs', request: '场景编号、访问来源', response: '访问日志编号', permission: '访客/用户', status: '规划中' },
    ],
  },
  {
    key: 'integration',
    name: '数据对接',
    subsystem: '数据对接子系统',
    description: '提供统一 API、数据字典、接口日志和第三方系统对接能力，减少信息孤岛。',
    roles: ['系统管理员', '第三方系统管理员'],
    statuses: ['开放接口', '令牌鉴权', '接口审计'],
    features: [
      { title: '统一接口网关', description: '统一开放实验室数据访问入口。' },
      { title: '数据字典', description: '维护跨系统字段、枚举和编码口径。' },
      { title: '接口鉴权', description: '为第三方系统签发访问令牌。' },
      { title: '接口日志', description: '记录调用路径、状态码和耗时。' },
      { title: '第三方数据同步', description: '接收 IoT 模拟器等外部系统数据。' },
    ],
    flow: ['注册客户端', '签发令牌', '调用开放接口', '写入接口日志', '同步业务数据'],
    tables: ['api_client', 'api_token', 'api_log', 'data_dictionary'],
    endpoints: [
      { feature: '接口鉴权', method: 'POST', path: '/api/open/auth/token', request: '客户端编号、密钥', response: '访问令牌、有效期', permission: '第三方系统', status: '可用' },
      { feature: '实验室开放数据', method: 'GET', path: '/api/open/labs', request: '令牌、查询条件', response: '实验室列表', permission: '第三方系统', status: '可用' },
      { feature: 'IoT 数据写入', method: 'POST', path: '/api/open/iot/readings', request: '设备编号、指标值、采集时间', response: '接收状态', permission: '第三方系统', status: '可用' },
      { feature: '接口日志', method: 'GET', path: '/api/api-logs', request: '客户端、时间范围', response: '调用日志列表', permission: '系统管理员', status: '可用' },
    ],
  },
  {
    key: 'deployment',
    name: '部署支撑',
    subsystem: '部署支撑子系统',
    description: '明确平台服务器、运行环境、部署拓扑、备份恢复和运行监控要求，保障系统可维护。',
    roles: ['系统管理员', '运维人员'],
    statuses: ['运行监控', '备份恢复', '节点管理'],
    features: [
      { title: '服务器节点管理', description: '登记应用、数据库和文件服务节点。' },
      { title: '服务部署配置', description: '维护运行环境、端口和部署参数。' },
      { title: '日志监控', description: '查看系统日志和运行状态。' },
      { title: '数据备份', description: '创建数据库和文件资源备份记录。' },
      { title: '故障恢复', description: '记录恢复策略和恢复结果。' },
    ],
    flow: ['登记节点', '配置服务', '监控日志', '执行备份', '故障恢复'],
    tables: ['server_node', 'deploy_config', 'system_log', 'backup_record'],
    endpoints: [
      { feature: '健康检查', method: 'GET', path: '/api/system/health', request: '无', response: '服务状态、版本', permission: '系统管理员', status: '规划中' },
      { feature: '日志监控', method: 'GET', path: '/api/system/logs', request: '级别、服务名、时间范围', response: '日志列表', permission: '系统管理员', status: '规划中' },
      { feature: '创建备份', method: 'POST', path: '/api/system/backups', request: '备份目标、策略', response: '备份编号、执行状态', permission: '运维人员', status: '规划中' },
      { feature: '节点列表', method: 'GET', path: '/api/system/nodes', request: '环境、服务角色', response: '节点列表', permission: '系统管理员', status: '规划中' },
    ],
  },
]

export const extensionMockData = {
  samples: [
    { id: 1, sampleNo: 'SMP-2026-001', sampleName: '传感器封装材料样品', inspectionItem: '耐腐蚀测试', owner: '科研人员李明', roomName: 'LAB-A302', status: '待审核', submittedAt: '2026-07-01 09:20' },
    { id: 2, sampleNo: 'SMP-2026-002', sampleName: '智能网关外壳涂层', inspectionItem: '高低温循环测试', owner: '科研人员王晴', roomName: 'LAB-B401', status: '检测中', submittedAt: '2026-07-02 14:10' },
    { id: 3, sampleNo: 'SMP-2026-003', sampleName: '无线节点焊点样片', inspectionItem: '显微缺陷复核', owner: '学生张三', roomName: 'LAB-C205', status: '报告已归档', submittedAt: '2026-07-03 16:40' },
  ] satisfies SampleRecord[],
  inspectionApplications: [
    { id: 1, applicationNo: 'IA-2026-001', sampleNo: 'SMP-2026-001', applicant: '李明', inspectionItem: '耐腐蚀测试', status: '待审核', createdAt: '2026-07-01 09:30' },
    { id: 2, applicationNo: 'IA-2026-002', sampleNo: 'SMP-2026-002', applicant: '王晴', inspectionItem: '高低温循环测试', status: '已派工', createdAt: '2026-07-02 14:20' },
  ] satisfies InspectionApplication[],
  inspectionTasks: [
    { id: 1, taskNo: 'IT-2026-001', sampleNo: 'SMP-2026-002', assignee: '检测员赵工', scheduleDate: '2026-07-05', status: '检测中' },
    { id: 2, taskNo: 'IT-2026-002', sampleNo: 'SMP-2026-003', assignee: '检测员钱工', scheduleDate: '2026-07-06', status: '已完成' },
  ] satisfies InspectionTask[],
  inspectionReports: [
    { id: 1, reportNo: 'IR-2026-001', sampleNo: 'SMP-2026-003', conclusion: '焊点质量满足课程实验要求', archivedAt: '2026-07-07 11:00', status: '报告已归档' },
  ] satisfies InspectionReport[],
  elnNotebooks: [
    { id: 1, notebookNo: 'NB-2026-001', title: '物联网实验记录本', owner: '学生张三', templateName: '课程实验模板', status: '启用' },
    { id: 2, notebookNo: 'NB-2026-002', title: '环境感知科研记录本', owner: '科研人员李明', templateName: '科研实验模板', status: '启用' },
  ] satisfies ElnNotebook[],
  elnEntries: [
    { id: 1, entryNo: 'ELN-2026-001', notebookNo: 'NB-2026-001', title: '物联网传感器采集实验记录', author: '学生张三', version: 'v1.0', status: '草稿', updatedAt: '2026-07-01 10:00' },
    { id: 2, entryNo: 'ELN-2026-002', notebookNo: 'NB-2026-001', title: 'MQTT 数据上报实验记录', author: '学生李四', version: 'v1.1', status: '已提交', updatedAt: '2026-07-02 15:20' },
    { id: 3, entryNo: 'ELN-2026-003', notebookNo: 'NB-2026-002', title: '温湿度异常波动复现实验', author: '科研人员李明', version: 'v2.0', status: '已批注', updatedAt: '2026-07-04 09:15' },
  ] satisfies ElnEntry[],
  elnReviews: [
    { id: 1, entryNo: 'ELN-2026-002', reviewer: '教师陈老师', comment: '补充传感器标定过程', status: '已批注', reviewedAt: '2026-07-03 08:40' },
  ] satisfies ElnReview[],
  elnVersions: [
    { id: 1, entryNo: 'ELN-2026-001', version: 'v1.0', editor: '学生张三', changedAt: '2026-07-01 10:00', summary: '创建实验记录并保存草稿' },
    { id: 2, entryNo: 'ELN-2026-001', version: 'v1.1', editor: '学生张三', changedAt: '2026-07-01 16:20', summary: '补充采集频率和截图附件' },
  ] satisfies ElnVersion[],
  researchProjects: [
    { id: 1, projectNo: 'RP-2026-001', projectName: '智慧实验室环境感知研究', leader: '李明', period: '2026.03-2026.12', status: '进行中' },
    { id: 2, projectNo: 'RP-2026-002', projectName: 'AI 设备运维预测模型', leader: '王晴', period: '2026.05-2027.04', status: '立项中' },
  ] satisfies ResearchProject[],
  researchActivities: [
    { id: 1, activityNo: 'RA-2026-001', projectNo: 'RP-2026-001', activityName: '阶段成果研讨会', resources: ['LAB-A302', 'AI训练工作站'], status: '申请中', scheduledAt: '2026-07-12 14:00' },
    { id: 2, activityNo: 'RA-2026-002', projectNo: 'RP-2026-001', activityName: '传感器数据复盘会', resources: ['LAB-B401'], status: '已审批', scheduledAt: '2026-07-15 09:30' },
    { id: 3, activityNo: 'RA-2026-003', projectNo: 'RP-2026-002', activityName: '模型训练成果归档', resources: ['GPU 服务器'], status: '已归档', scheduledAt: '2026-07-18 16:00' },
  ] satisfies ResearchActivity[],
  researchOutputs: [
    { id: 1, outputNo: 'RO-2026-001', projectNo: 'RP-2026-001', title: '环境感知阶段报告', outputType: '研究报告', status: '已归档' },
    { id: 2, outputNo: 'RO-2026-002', projectNo: 'RP-2026-002', title: '设备故障预测数据集', outputType: '数据集', status: '整理中' },
  ] satisfies ResearchOutput[],
  panoramas: [
    { id: 2, sceneNo: 'PANO-2026-002', sceneName: 'A301 GLB Laboratory', resourceType: 'three-lab', visibility: '公开', roomName: 'A301', location: '实验教学楼', status: 'enabled' },
  ] satisfies PanoramaScene[],
  panoramaHotspots: [
    { id: 9, sceneNo: 'PANO-2026-002', name: '化学通风柜01', targetType: 'equipment', targetId: 25, description: '化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。', modelType: 'chemical-fume-hood', equipmentAssetNo: 'EQ-LAB-FH-001', equipmentName: '化学通风柜01', equipmentType: 'chemical-fume-hood', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 10, sceneNo: 'PANO-2026-002', name: '化学通风柜02', targetType: 'equipment', targetId: 26, description: '化学通风柜（Chemical Fume Hood）。用于实验过程中有害气体、挥发性化学物质的局部排风与安全防护。', modelType: 'chemical-fume-hood', equipmentAssetNo: 'EQ-LAB-FH-002', equipmentName: '化学通风柜02', equipmentType: 'chemical-fume-hood', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 11, sceneNo: 'PANO-2026-002', name: '万向排风罩01', targetType: 'equipment', targetId: 27, description: '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', modelType: 'exhaust-arm', equipmentAssetNo: 'EQ-LAB-EXH-001', equipmentName: '万向排风罩01', equipmentType: 'exhaust-arm', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 12, sceneNo: 'PANO-2026-002', name: '万向排风罩02', targetType: 'equipment', targetId: 28, description: '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', modelType: 'exhaust-arm', equipmentAssetNo: 'EQ-LAB-EXH-002', equipmentName: '万向排风罩02', equipmentType: 'exhaust-arm', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 13, sceneNo: 'PANO-2026-002', name: '万向排风罩03', targetType: 'equipment', targetId: 29, description: '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', modelType: 'exhaust-arm', equipmentAssetNo: 'EQ-LAB-EXH-003', equipmentName: '万向排风罩03', equipmentType: 'exhaust-arm', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 14, sceneNo: 'PANO-2026-002', name: '万象排风罩04', targetType: 'equipment', targetId: 30, description: '用于在实验台局部捕集实验过程中产生的烟雾、蒸汽和轻微粉尘；可调整罩口朝向以提高捕集效果。', modelType: 'exhaust-arm', equipmentAssetNo: 'EQ-LAB-EXH-004', equipmentName: '万象排风罩04', equipmentType: 'exhaust-arm', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 15, sceneNo: 'PANO-2026-002', name: '中央岛式实验台', targetType: 'equipment', targetId: 31, description: '供样品制备、常规化学操作和仪器放置使用的中央工作区域，配有耐腐蚀台面和下方储物柜。', modelType: 'laboratory-bench', equipmentAssetNo: 'EQ-LAB-BENCH-001', equipmentName: '中央岛式实验台', equipmentType: 'laboratory-bench', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 16, sceneNo: 'PANO-2026-002', name: '实验室排风扇', targetType: 'equipment', targetId: 32, description: '为实验室排风系统提供动力，持续将通风柜和局部排风罩捕集的空气排出实验区域。', modelType: 'exhaust-fan', equipmentAssetNo: 'EQ-LAB-FAN-001', equipmentName: '实验室排风扇', equipmentType: 'exhaust-fan', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
    { id: 17, sceneNo: 'PANO-2026-002', name: '实验室排风主管道', targetType: 'equipment', targetId: 33, description: '连接通风柜、万向排风罩和排风设备的主管网络，用于汇集并输送实验过程中产生的废气。', modelType: 'exhaust-duct', equipmentAssetNo: 'EQ-LAB-DUCT-001', equipmentName: '实验室排风主管道', equipmentType: 'exhaust-duct', equipmentModel: 'lab.glb', equipmentStatus: 'available' },
  ] satisfies PanoramaHotspot[],
  visitLogs: [
    { id: 1, sceneNo: 'PANO-2026-001', visitorType: '访客', visitedAt: '2026-07-05 13:20', source: '公开导览页' },
  ] satisfies VisitLog[],
  apiClients: [
    { id: 1, clientId: 'client-lab-iot', systemName: 'IoT 数据模拟器', recentEndpoint: 'POST /api/open/iot/readings', status: '启用' },
    { id: 2, clientId: 'client-college-portal', systemName: '学院门户', recentEndpoint: 'GET /api/open/labs', status: '启用' },
    { id: 3, clientId: 'client-legacy-assets', systemName: '旧资产系统', recentEndpoint: 'GET /api/open/labs', status: '停用' },
  ] satisfies ApiClient[],
  apiTokens: [
    { accessToken: 'mock-token-lab-iot', tokenType: 'Bearer', expiresIn: 7200, scope: 'iot:write labs:read' },
  ] satisfies ApiToken[],
  apiLogs: [
    { id: 1, clientId: 'client-lab-iot', endpoint: 'POST /api/open/iot/readings', method: 'POST', statusCode: 200, durationMs: 35, calledAt: '2026-07-06 10:21:30' },
    { id: 2, clientId: 'client-college-portal', endpoint: 'GET /api/open/labs', method: 'GET', statusCode: 200, durationMs: 48, calledAt: '2026-07-06 10:25:12' },
    { id: 3, clientId: 'client-legacy-assets', endpoint: 'GET /api/open/labs', method: 'GET', statusCode: 401, durationMs: 18, calledAt: '2026-07-06 10:30:05' },
  ] satisfies ApiLog[],
  dataDictionaries: [
    { id: 1, dictCode: 'room_status', dictName: '实验室开放状态', itemCount: 4, updatedAt: '2026-07-01' },
    { id: 2, dictCode: 'device_metric', dictName: 'IoT 指标编码', itemCount: 8, updatedAt: '2026-07-03' },
  ] satisfies DataDictionary[],
  serverNodes: [
    { id: 1, nodeNo: 'NODE-001', nodeName: 'Spring Boot 应用服务器', ip: '127.0.0.1', serviceStatus: 'UP', role: 'backend' },
    { id: 2, nodeNo: 'NODE-002', nodeName: 'MySQL 数据库服务器', ip: '127.0.0.1', serviceStatus: 'UP', role: 'database' },
    { id: 3, nodeNo: 'NODE-003', nodeName: '文件资源服务节点', ip: '127.0.0.1', serviceStatus: 'DEGRADED', role: 'file' },
  ] satisfies ServerNode[],
  deployConfigs: [
    { id: 1, configKey: 'server.port', configValue: '8080', environment: 'dev', updatedAt: '2026-07-02' },
    { id: 2, configKey: 'vite.port', configValue: '5173', environment: 'dev', updatedAt: '2026-07-02' },
  ] satisfies DeployConfig[],
  systemLogs: [
    { id: 1, level: 'INFO', serviceName: 'backend-api', message: 'Health check passed', loggedAt: '2026-07-06 11:00:00' },
    { id: 2, level: 'WARN', serviceName: 'file-service', message: 'Backup directory usage exceeds 80%', loggedAt: '2026-07-06 11:05:00' },
  ] satisfies SystemLog[],
  backupRecords: [
    { id: 1, backupNo: 'BK-2026-001', target: 'lab_platform 数据库', backupStatus: '成功', createdAt: '2026-07-06 02:00:00' },
    { id: 2, backupNo: 'BK-2026-002', target: '上传附件目录', backupStatus: '失败', createdAt: '2026-07-07 02:00:00' },
  ] satisfies BackupRecord[],
}

export const extensionApi = {
  async modules(): Promise<ExtensionModuleOverview[]> {
    return extensionMock(extensionModuleCatalog)
  },
  async samples(): Promise<SampleRecord[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.samples)
    }
    const response = await http.get('/samples')
    return unwrapApiResponse(response.data)
  },
  async createSample(payload: Partial<SampleRecord>): Promise<SampleRecord> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.samples[0], ...payload, id: Date.now(), sampleNo: payload.sampleNo ?? 'SMP-2026-MOCK' })
    }
    const response = await http.post('/samples', payload)
    return unwrapApiResponse(response.data)
  },
  async inspectionApplications(): Promise<InspectionApplication[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.inspectionApplications)
    }
    const response = await http.get('/inspection-applications')
    return unwrapApiResponse(response.data)
  },
  async createInspectionApplication(payload: Partial<InspectionApplication>): Promise<InspectionApplication> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.inspectionApplications[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/inspection-applications', payload)
    return unwrapApiResponse(response.data)
  },
  async inspectionTasks(): Promise<InspectionTask[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.inspectionTasks)
    }
    const response = await http.get('/inspection-tasks')
    return unwrapApiResponse(response.data)
  },
  async assignInspectionTask(payload: Record<string, unknown>): Promise<InspectionTask> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.inspectionTasks[0], ...payload } as any)
    }
    const response = await http.put('/inspection-tasks/assign', payload)
    return unwrapApiResponse(response.data)
  },
  async inspectionReports(): Promise<InspectionReport[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.inspectionReports)
    }
    const response = await http.get('/inspection-reports')
    return unwrapApiResponse(response.data)
  },
  async createInspectionReport(payload: Partial<InspectionReport>): Promise<InspectionReport> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.inspectionReports[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/inspection-reports', payload)
    return unwrapApiResponse(response.data)
  },
  async elnNotebooks(): Promise<ElnNotebook[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.elnNotebooks)
    }
    const response = await http.get('/eln/notebooks')
    return unwrapApiResponse(response.data)
  },
  async createElnNotebook(payload: Partial<ElnNotebook>): Promise<ElnNotebook> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.elnNotebooks[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/eln/notebooks', payload)
    return unwrapApiResponse(response.data)
  },
  async elnEntries(): Promise<ElnEntry[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.elnEntries)
    }
    const response = await http.get('/eln/entries')
    return unwrapApiResponse(response.data)
  },
  async createElnEntry(payload: Partial<ElnEntry>): Promise<ElnEntry> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.elnEntries[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/eln/entries', payload)
    return unwrapApiResponse(response.data)
  },
  async createElnReview(payload: Partial<ElnReview>): Promise<ElnReview> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.elnReviews[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/eln/reviews', payload)
    return unwrapApiResponse(response.data)
  },
  async elnVersions(entryNo: string): Promise<Record<string, unknown>> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.elnEntries[0], versions: extensionMockData.elnVersions })
    }
    const response = await http.get(`/eln/entries/${encodeURIComponent(entryNo)}/versions`)
    return unwrapApiResponse(response.data)
  },
  async researchProjects(): Promise<ResearchProject[]> {
    const response = await http.get('/research/projects')
    return unwrapApiResponse(response.data)
  },
  async researchProjectOptions(): Promise<ResearchProjectOption[]> {
    const response = await http.get('/research/project-options')
    return unwrapApiResponse(response.data)
  },
  async createResearchProject(payload: ResearchProjectCreatePayload): Promise<ResearchProject> {
    const response = await http.post('/research/projects', payload)
    return unwrapApiResponse(response.data)
  },
  async researchActivities(): Promise<ResearchActivity[]> {
    const response = await http.get('/research/activities')
    return unwrapApiResponse(response.data)
  },
  async createResearchActivity(payload: Partial<ResearchActivityCreatePayload>): Promise<ResearchActivity> {
    const response = await http.post('/research/activities', payload)
    return unwrapApiResponse(response.data)
  },
  async approveResearchActivity(id: number, payload: ApprovalPayload): Promise<ResearchActivity> {
    const response = await http.put(`/research/activities/${id}/approve`, payload)
    return unwrapApiResponse(response.data)
  },
  async researchOutputs(): Promise<ResearchOutput[]> {
    const response = await http.get('/research/outputs')
    return unwrapApiResponse(response.data)
  },
  async createResearchOutput(payload: Partial<ResearchOutputCreatePayload>): Promise<ResearchOutput> {
    const response = await http.post('/research/outputs', payload)
    return unwrapApiResponse(response.data)
  },
  async researchMinutes(): Promise<ResearchMinutes[]> {
    const response = await http.get('/research/minutes')
    return unwrapApiResponse(response.data)
  },
  async createResearchMinutes(payload: ResearchMinutesCreatePayload): Promise<ResearchMinutes> {
    const response = await http.post('/research/minutes', payload)
    return unwrapApiResponse(response.data)
  },
  async panoramas(): Promise<PanoramaScene[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.panoramas)
    }
    const response = await http.get('/panoramas')
    return unwrapApiResponse(response.data)
  },
  async createPanoramaHotspot(id: number, payload: Partial<PanoramaHotspot>): Promise<PanoramaHotspot> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.panoramaHotspots[0], ...payload, id: Date.now() })
    }
    const response = await http.post(`/panoramas/${id}/hotspots`, payload)
    return unwrapApiResponse(response.data)
  },
  async panoramaScene(id: number): Promise<PanoramaScene & { hotspots: PanoramaHotspot[] }> {
    if (isMockMode('extensions')) {
      const scene = extensionMockData.panoramas.find((item) => item.id === id) ?? extensionMockData.panoramas[0]
      return extensionMock({ ...scene, hotspots: extensionMockData.panoramaHotspots.filter((item) => item.sceneNo === scene.sceneNo) })
    }
    const response = await http.get(`/panoramas/${id}/scene`)
    return unwrapApiResponse(response.data)
  },
  async createVisitLog(payload: Partial<VisitLog>): Promise<VisitLog> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.visitLogs[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/visit-logs', payload)
    return unwrapApiResponse(response.data)
  },
  async openAuthToken(payload: Record<string, string>): Promise<ApiToken> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.apiTokens[0])
    }
    const response = await http.post('/open/auth/token', payload)
    return unwrapApiResponse(response.data)
  },
  async openLabs(openToken?: string): Promise<Record<string, unknown>[]> {
    if (isMockMode('extensions')) {
      return extensionMock([
        { labCode: 'LAB-A302', labName: '软件工程实验室 A302', openStatus: '开放' },
        { labCode: 'LAB-B401', labName: '物联网综合实验室 B401', openStatus: '内部' },
      ])
    }
    const response = openToken
      ? await http.get('/open/labs', { headers: { Authorization: `Bearer ${openToken}` } })
      : await http.get('/open/labs')
    return unwrapApiResponse(response.data)
  },
  async openIotReadings(payload: SensorReadingPayload, openToken?: string): Promise<Record<string, unknown>> {
    if (isMockMode('extensions')) {
      return extensionMock({ accepted: true, deviceCode: payload.deviceCode ?? payload.deviceId, metric: payload.metric })
    }
    const response = openToken
      ? await http.post('/open/iot/readings', payload, { headers: { Authorization: `Bearer ${openToken}` } })
      : await http.post('/open/iot/readings', payload)
    return unwrapApiResponse(response.data)
  },
  async apiLogs(): Promise<ApiLog[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.apiLogs)
    }
    const response = await http.get('/api-logs')
    return unwrapApiResponse(response.data)
  },
  async apiClients(): Promise<ApiClient[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.apiClients)
    }
    const response = await http.get('/api-clients')
    return unwrapApiResponse(response.data)
  },
  async dataDictionaries(): Promise<DataDictionary[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.dataDictionaries)
    }
    const response = await http.get('/data-dictionaries')
    return unwrapApiResponse(response.data)
  },
  async systemHealth(): Promise<Record<string, unknown>> {
    if (isMockMode('extensions')) {
      return extensionMock({ status: 'UP', version: 'mock-1.0.0', checkedAt: '2026-07-06 11:00:00' })
    }
    const response = await http.get('/system/health')
    return unwrapApiResponse(response.data)
  },
  async systemLogs(): Promise<SystemLog[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.systemLogs)
    }
    const response = await http.get('/system/logs')
    return unwrapApiResponse(response.data)
  },
  async createSystemBackup(payload: Partial<BackupRecord>): Promise<BackupRecord> {
    if (isMockMode('extensions')) {
      return extensionMock({ ...extensionMockData.backupRecords[0], ...payload, id: Date.now() })
    }
    const response = await http.post('/system/backups', payload)
    return unwrapApiResponse(response.data)
  },
  async systemNodes(): Promise<ServerNode[]> {
    if (isMockMode('extensions')) {
      return extensionMock(extensionMockData.serverNodes)
    }
    const response = await http.get('/system/nodes')
    return unwrapApiResponse(response.data)
  },
}

export const authApi = {
  async login(request: LoginRequest): Promise<LoginResult> {
    const response = await http.post('/auth/login', request)
    return normalizeLoginResult(unwrapApiResponse(response.data))
  },
  async register(payload: RegisterPayload): Promise<RegisterResult> {
    if (import.meta.env.VITE_USE_MOCK === 'true' && isMockMode('auth')) {
      return extensionMock({
        id: Date.now(),
        username: payload.username,
        realName: payload.realName,
        role: 'student',
        status: 'enabled',
      })
    }
    const response = await http.post('/auth/register', payload)
    return unwrapApiResponse(response.data)
  },
  async me(): Promise<Omit<LoginResult, 'token'>> {
    const response = await http.get('/auth/me')
    const result = unwrapApiResponse<Omit<LoginResult, 'token'>>(response.data)
    return normalizeLoginResult({ ...result, token: '' })
  },
}

export const dashboardApi = {
  async metrics(): Promise<Metric[]> {
    const response = await http.get('/dashboard/summary')
    return unwrapApiResponse(response.data)
  },
  async trend(): Promise<TrendPoint[]> {
    const response = await http.get('/dashboard/trends')
    return unwrapApiResponse(response.data)
  },
}

export const equipmentApi = {
  async generateQRCode(id: number): Promise<string> {
    const response = await http.get(`/equipment/${id}/qrcode`, { responseType: 'blob' })
    return URL.createObjectURL(response.data)
  },
  async scanEquipment(token: string): Promise<EquipmentScanInfo> {
    const response = await http.get(`/equipment/scan/${token}`)
    return unwrapApiResponse(response.data)
  },
  async maintenanceHistory(id: number): Promise<EquipmentMaintenanceHistory[]> {
    const response = await http.get(`/equipment/${id}/maintenance-history`)
    return unwrapApiResponse(response.data)
  },
  async createRepair(id: number, payload: EquipmentRepairPayload): Promise<EquipmentRepairResult> {
    const response = await http.post(`/equipment/${id}/repair`, payload)
    return unwrapApiResponse(response.data)
  },
  async createBorrow(payload: BorrowPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/equipment/borrow', payload)
    return unwrapApiResponse(response.data)
  },
}

export const businessApi = {
  async list(module: BusinessModule, params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    const endpoints: Record<BusinessModule, string> = {
      equipment: '/equipment',
      rooms: '/rooms',
      safety: '/safety/events',
      materials: '/material-applications',
    }
    const response = await http.get(endpoints[module], { params })
    return normalizeBusinessPage(module, unwrapApiResponse(response.data))
  },
  async detail(module: 'equipment' | 'rooms', id: number): Promise<Record<string, unknown>> {
    const response = await http.get(`/${module}/${id}`)
    return unwrapApiResponse(response.data)
  },
  async pendingApprovals(module: 'equipment' | 'rooms', id: number): Promise<BusinessRecord[]> {
    const endpoint = module === 'equipment' ? '/equipment/borrow/pending' : '/reservations/pending'
    const params = module === 'equipment' ? { equipmentId: id } : { roomId: id }
    const response = await http.get(endpoint, { params })
    return unwrapApiResponse(response.data)
  },
  async roomCalendar(id: number): Promise<Record<string, unknown>[]> {
    const response = await http.get(`/rooms/${id}/calendar`)
    return unwrapApiResponse(response.data)
  },
  async approve(module: 'equipment' | 'rooms', id: number, payload: ApprovalPayload): Promise<Record<string, unknown>> {
    const endpoint = module === 'equipment' ? `/equipment/borrow/${id}/approve` : `/reservations/${id}/approve`
    const response = await http.put(endpoint, payload)
    return unwrapApiResponse(response.data)
  },
  async createBorrow(payload: BorrowPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/equipment/borrow', payload)
    return unwrapApiResponse(response.data)
  },
  async createMaintenanceOrder(payload: MaintenancePayload): Promise<Record<string, unknown>> {
    const response = await http.post('/maintenance-orders', payload)
    return unwrapApiResponse(response.data)
  },
  async createReservation(payload: ReservationPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/reservations', payload)
    return unwrapApiResponse(response.data)
  },
  async updateEquipmentStatus(id: number, status: string): Promise<Record<string, unknown>> {
    const response = await http.put(`/equipment/${id}/status`, { status })
    return unwrapApiResponse(response.data)
  },
}

export const systemApi = {
  async users(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/users')
    return unwrapApiResponse(response.data)
  },
  async createUser(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    const response = await http.post('/users', payload)
    return unwrapApiResponse(response.data)
  },
  async roles(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/roles')
    return unwrapApiResponse(response.data)
  },
  async permissions(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/permissions')
    return unwrapApiResponse(response.data)
  },
  async apiLogs(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/api-logs')
    return unwrapApiResponse(response.data)
  },
  async health(): Promise<Record<string, unknown>> {
    const response = await http.get('/system/health')
    return unwrapApiResponse(response.data)
  },
}

export const memberCApi = {
  async iotRealtime(roomCode = 'LAB-B402'): Promise<IotRealtime> {
    const response = await http.get('/iot/realtime', { params: { roomCode } })
    return unwrapApiResponse(response.data)
  },
  async iotHistory(metric = 'voc'): Promise<TrendPoint[]> {
    const response = await http.get('/iot/history', { params: { metric, page: 1, size: 7 } })
    const result = unwrapApiResponse<PageResult<Record<string, any>>>(response.data)
    return result.records
      .slice()
      .reverse()
      .map((item) => ({
        label: String(item.collectedAt ?? '').slice(5, 10) || String(item.id),
        value: Number(item.value ?? 0),
      }))
  },
  async createIotReading(payload: SensorReadingPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/iot/readings', payload)
    return unwrapApiResponse(response.data)
  },
  async experimentTasks(): Promise<PageResult<ExperimentTask>> {
    const response = await http.get('/experiment-tasks')
    return unwrapApiResponse(response.data)
  },
  async experimentSubmissions(): Promise<PageResult<ExperimentSubmission>> {
    const response = await http.get('/experiment-submissions')
    return unwrapApiResponse(response.data)
  },
  async submitExperiment(payload: ExperimentSubmissionPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/experiment-submissions', payload)
    return unwrapApiResponse(response.data)
  },
  async createSafetyEvent(payload: SafetyEventPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/safety/events', payload)
    return unwrapApiResponse(response.data)
  },
  async createMaterialApplication(payload: MaterialApplicationPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/material-applications', payload)
    return unwrapApiResponse(response.data)
  },
  async approveMaterialApplication(id: number, payload: ApprovalPayload): Promise<Record<string, unknown>> {
    const response = await http.put(`/material-applications/${id}/approve`, payload)
    return unwrapApiResponse(response.data)
  },
  async materialItems(params?: Record<string, string | number>): Promise<PageResult<BusinessRecord>> {
    const response = await http.get('/materials', { params })
    return normalizeBusinessPage('materials', unwrapApiResponse(response.data))
  },
  async efficiencyOverview(): Promise<EfficiencyOverview> {
    const response = await http.get('/efficiency/overview')
    return unwrapApiResponse(response.data)
  },
  async efficiencyTrend(): Promise<TrendPoint[]> {
    const [equipmentResponse, roomResponse] = await Promise.all([http.get('/efficiency/equipment'), http.get('/efficiency/rooms')])
    const equipment = unwrapApiResponse<Record<string, number>>(equipmentResponse.data)
    const rooms = unwrapApiResponse<Record<string, number>>(roomResponse.data)
    return [
      { label: '设备可用', value: Number(equipment.availableCount ?? 0) },
      { label: '设备借用', value: Number(equipment.borrowedCount ?? 0) },
      { label: '维修中', value: Number(equipment.maintenanceCount ?? 0) },
      { label: '开放场地', value: Number(rooms.openRoomCount ?? 0) },
      { label: '预约总量', value: Number(rooms.reservationCount ?? 0) },
      { label: '待审批', value: Number(rooms.pendingReservationCount ?? 0) },
    ]
  },
  async exportReport(payload: ReportExportPayload): Promise<Record<string, unknown>> {
    const response = await http.post('/reports/export', payload)
    return unwrapApiResponse(response.data)
  },
}

export const iotApi = {
  async devices(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/iot/devices')
    return normalizePageArray(unwrapApiResponse(response.data))
  },
  async realtime(): Promise<{ label: string; value: string | number }[]> {
    const response = await http.get('/iot/realtime')
    const realtime = unwrapApiResponse<IotRealtime>(response.data)
    return realtime.metrics.map((item) => ({ label: item.metric, value: `${item.value}${item.unit ?? ''}` }))
  },
  async history(): Promise<TrendPoint[]> {
    return memberCApi.iotHistory()
  },
}

export const teachingApi = {
  async courses(): Promise<Record<string, unknown>[]> {
    const response = await http.get('/courses')
    return normalizePageArray(unwrapApiResponse(response.data))
  },
  async experimentTasks(): Promise<Record<string, unknown>[]> {
    const result = await memberCApi.experimentTasks()
    return result.records.map((item) => ({
      id: item.id,
      code: item.taskNo,
      title: item.title,
      course: item.courseName,
      status: item.status,
    }))
  },
  async submitExperiment(payload: Record<string, unknown>): Promise<Record<string, unknown>> {
    return memberCApi.submitExperiment(payload as unknown as ExperimentSubmissionPayload)
  },
}

export const efficiencyApi = {
  async overview(): Promise<Metric[]> {
    const response = await http.get('/efficiency/overview')
    const result = unwrapApiResponse<EfficiencyOverview>(response.data)
    return [
      { label: '在线设备', value: result.summary.onlineIotDeviceCount, delta: `${result.summary.iotDeviceCount} 总数`, tone: 'good' },
      { label: '安全事件', value: result.summary.openSafetyEventCount, delta: '待闭环', tone: 'risk' },
      { label: '耗材申请', value: result.summary.pendingMaterialApplyCount, delta: '待处理', tone: 'warn' },
      { label: '活跃课程', value: result.summary.activeCourseCount, delta: result.snapshotDate, tone: 'neutral' },
    ]
  },
  async equipment(): Promise<TrendPoint[]> {
    const response = await http.get('/efficiency/equipment')
    const result = unwrapApiResponse<Record<string, number>>(response.data)
    return [
      { label: '可用', value: Number(result.availableCount ?? 0) },
      { label: '借用', value: Number(result.borrowedCount ?? 0) },
      { label: '维修', value: Number(result.maintenanceCount ?? 0) },
    ]
  },
  async rooms(): Promise<TrendPoint[]> {
    const response = await http.get('/efficiency/rooms')
    const result = unwrapApiResponse<Record<string, number>>(response.data)
    return [
      { label: '开放', value: Number(result.openRoomCount ?? 0) },
      { label: '预约', value: Number(result.reservationCount ?? 0) },
      { label: '待审批', value: Number(result.pendingReservationCount ?? 0) },
    ]
  },
}
