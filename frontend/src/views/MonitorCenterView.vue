<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useDocumentVisibility, useIntervalFn } from '@vueuse/core'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useMonitorStore } from '../stores/monitor'
import { useAuthStore } from '../stores/auth'
import { monitorApi } from '../api/monitor'
import type { MonitorAlert, MonitorMetric, MonitorRule } from '../types/monitor'
import MonitorTrendChart from '../components/monitor/MonitorTrendChart.vue'
import { monitorRange } from '../utils/monitorTime'

const monitor=useMonitorStore(),auth=useAuthStore(),visibility=useDocumentVisibility(),active=ref('overview')
const alerts=ref<MonitorAlert[]>([]),rules=ref<MonitorRule[]>([])
const operationItems=ref<any[]>([]),openApiItems=ref<any[]>([]),trendPoints=ref<any[]>([])
const ruleDialog=ref(false)
const ruleForm=reactive({ruleCode:'',ruleName:'',metricCode:'jvm.heap.usage.percent',nodeKey:'lab-backend-local-01',dimensionType:'application',dimensionKey:'current',operator:'GTE',thresholdValue:85,severity:'WARNING',consecutiveTriggerCount:3,consecutiveRecoverCount:3,evaluationIntervalSeconds:60,enabled:false,version:0})
const metrics=computed(()=>monitor.overview?.metrics??[])
const metricMap=computed(()=>new Map(metrics.value.map(m=>[`${m.metricCode}:${m.dimensionKey}`,m])))
const value=(code:string,key='current')=>metricMap.value.get(`${code}:${key}`)?.metricValue
const display=(code:string,key='current')=>{const m=metricMap.value.get(`${code}:${key}`);return m?.metricValue==null?(m?.metricText??'-'):`${Number(m.metricValue).toFixed(m.unit==='%'?1:0)}${m.unit==='%'?'%':''}`}
const cards=computed(()=>[
  {label:'系统 CPU',value:display('system.cpu.usage.percent'),tone:'teal'},
  {label:'JVM 堆使用率',value:display('jvm.heap.usage.percent'),tone:'blue'},
  {label:'连接池容量',value:display('datasource.connections.capacity.usage.percent','primary'),tone:'amber'},
  {label:'数据库探测',value:value('database.ping.success')===1?'UP':'DOWN',tone:value('database.ping.success')===1?'teal':'red'},
  {label:'IoT 离线',value:display('business.iot.offline.count'),tone:'red'},
  {label:'待处理维修',value:display('business.maintenance.pending.count'),tone:'amber'},
])
async function refresh(){await monitor.refreshOverview()}
const {pause,resume}=useIntervalFn(refresh,15000,{immediate:false})
watch(visibility,state=>{if(state==='visible'){refresh();resume()}else pause()},{immediate:true})
async function loadAlerts(){if(auth.can('system:monitor:alert:view'))alerts.value=await monitorApi.alerts()}
async function loadRules(){if(auth.can('system:monitor:rule:manage'))rules.value=await monitorApi.rules()}
async function loadPerformance(){const r=monitorRange(new Date(),24);const [operations,openApi]=await Promise.all([monitorApi.operationPerformance(r.start,r.end),monitorApi.openApiPerformance(r.start,r.end)]);operationItems.value=(operations as any).items??[];openApiItems.value=(openApi as any).items??[]}
async function loadTrend(){if(!auth.can('system:monitor:trend'))return;const r=monitorRange(new Date(),24);trendPoints.value=await monitorApi.trends('jvm.heap.usage.percent','current',r.start,r.end)}
async function createRule(){await monitorApi.createRule({...ruleForm});ElMessage.success('监控规则已创建');ruleDialog.value=false;await loadRules()}
async function acknowledge(row:MonitorAlert){const {value:remark}=await ElMessageBox.prompt('请输入确认说明','确认告警',{inputValidator:v=>Boolean(v?.trim())||'请输入说明'});await monitorApi.acknowledgeAlert(row.id,remark);ElMessage.success('告警已确认');await loadAlerts()}
async function toggleRule(row:MonitorRule){await monitorApi.updateRuleStatus(row.id,!row.enabled,row.version);ElMessage.success('规则状态已更新');await loadRules()}
onMounted(()=>Promise.allSettled([loadAlerts(),loadRules()]))
watch(active,value=>{if(value==='performance')loadPerformance();if(value==='trends')loadTrend()})
</script>

<template>
  <div class="monitor-shell">
    <header class="monitor-hero">
      <div><span class="eyebrow">LAB OPS / LIVE</span><h1>智慧实验室运维监控中心</h1><p>当前应用进程与所在节点 · 15 秒可见性轮询</p></div>
      <div class="collection-stamp"><span>NODE</span><strong>{{ monitor.overview?.nodeKey ?? '-' }}</strong><small>采集时间 {{ monitor.overview?.collectedAt ?? '-' }}</small></div>
    </header>
    <el-alert v-if="monitor.overview?.partial" title="本次采集不完整" :description="monitor.overview.errors.join('；')" type="warning" show-icon :closable="false"/>
    <el-tabs v-model="active" class="monitor-tabs">
      <el-tab-pane label="运行总览" name="overview">
        <div class="metric-grid"><article v-for="card in cards" :key="card.label" :class="['metric-card',card.tone]"><span>{{card.label}}</span><strong>{{card.value}}</strong></article></div>
        <div class="detail-grid">
          <section class="panel"><h3>JVM 与线程</h3><dl><div><dt>堆已用</dt><dd>{{display('jvm.heap.used.bytes')}}</dd></div><div><dt>活动线程</dt><dd>{{display('jvm.thread.live.count')}}</dd></div><div><dt>死锁线程</dt><dd>{{display('jvm.thread.deadlocked.count')}}</dd></div><div><dt>GC 累计</dt><dd>{{display('jvm.gc.collection.count')}}</dd></div></dl></section>
          <section class="panel"><h3>Hikari 连接池</h3><dl><div><dt>Active</dt><dd>{{display('datasource.connections.active','primary')}}</dd></div><div><dt>Idle</dt><dd>{{display('datasource.connections.idle','primary')}}</dd></div><div><dt>Total / Max</dt><dd>{{display('datasource.connections.total','primary')}} / {{display('datasource.connections.max','primary')}}</dd></div><div><dt>Awaiting</dt><dd>{{display('datasource.connections.awaiting','primary')}}</dd></div></dl></section>
          <section class="panel"><h3>设备业务健康</h3><dl><div v-for="s in ['available','borrowed','maintenance','scrapped','other']" :key="s"><dt>{{s}}</dt><dd>{{display('business.equipment.status.count',s)}}</dd></div></dl></section>
        </div>
      </el-tab-pane>
      <el-tab-pane label="接口性能" name="performance">
        <div class="detail-grid performance-grid">
          <section class="panel"><h3>关键业务操作性能 · 最近 24 小时</h3><p class="scope-note">仅统计带 OperationAudit 的关键操作，不代表全站接口。</p><el-table :data="operationItems" height="360"><el-table-column prop="module" label="模块"/><el-table-column prop="action" label="动作"/><el-table-column prop="sampleCount" label="样本" width="70"/><el-table-column prop="averageCostMs" label="平均 ms"/></el-table></section>
          <section class="panel"><h3>第三方开放接口性能 · 最近 24 小时</h3><p class="scope-note">仅统计 api_log 开放接口调用。</p><el-table :data="openApiItems" height="360"><el-table-column prop="clientCode" label="客户端"/><el-table-column prop="path" label="路径"/><el-table-column prop="sampleCount" label="样本" width="70"/><el-table-column prop="averageCostMs" label="平均 ms"/></el-table></section>
        </div>
      </el-tab-pane>
      <el-tab-pane v-if="auth.can('system:monitor:trend')" lazy label="历史趋势" name="trends"><MonitorTrendChart title="JVM 堆使用率 · 最近 24 小时" :points="trendPoints" unit="%"/></el-tab-pane>
      <el-tab-pane v-if="auth.can('system:monitor:alert:view')" label="异常告警" name="alerts"><el-table :data="alerts"><el-table-column prop="severity" label="等级"/><el-table-column prop="ruleName" label="规则"/><el-table-column prop="dimensionKey" label="维度"/><el-table-column prop="status" label="状态"/><el-table-column prop="firstTriggeredAt" label="触发时间"/><el-table-column v-if="auth.can('system:monitor:alert:handle')" label="操作"><template #default="{row}"><el-button v-if="row.status==='ACTIVE'" link type="primary" @click="acknowledge(row)">确认</el-button></template></el-table-column></el-table></el-tab-pane>
      <el-tab-pane v-if="auth.can('system:monitor:rule:manage')" label="规则管理" name="rules"><div class="rule-toolbar"><el-button type="primary" @click="ruleDialog=true">新增规则</el-button></div><el-table :data="rules"><el-table-column prop="ruleName" label="规则"/><el-table-column prop="metricCode" label="指标"/><el-table-column prop="thresholdValue" label="阈值"/><el-table-column prop="enabled" label="状态"><template #default="{row}"><el-switch :model-value="row.enabled" @change="toggleRule(row)"/></template></el-table-column></el-table></el-tab-pane>
    </el-tabs>
    <el-dialog v-model="ruleDialog" title="新增监控规则" width="640px"><el-form label-position="top"><div class="rule-form"><el-form-item label="规则编码"><el-input v-model="ruleForm.ruleCode"/></el-form-item><el-form-item label="规则名称"><el-input v-model="ruleForm.ruleName"/></el-form-item><el-form-item label="指标"><el-select v-model="ruleForm.metricCode"><el-option label="JVM 堆使用率" value="jvm.heap.usage.percent"/><el-option label="数据库探测" value="database.ping.success"/><el-option label="Hikari 等待连接" value="datasource.connections.awaiting"/><el-option label="IoT 离线数" value="business.iot.offline.count"/></el-select></el-form-item><el-form-item label="比较操作"><el-select v-model="ruleForm.operator"><el-option v-for="op in ['GT','GTE','LT','LTE','EQ','NE']" :key="op" :label="op" :value="op"/></el-select></el-form-item><el-form-item label="阈值"><el-input-number v-model="ruleForm.thresholdValue"/></el-form-item><el-form-item label="连续触发次数"><el-input-number v-model="ruleForm.consecutiveTriggerCount" :min="1"/></el-form-item><el-form-item label="连续恢复次数"><el-input-number v-model="ruleForm.consecutiveRecoverCount" :min="1"/></el-form-item><el-form-item label="评估周期（秒）"><el-input-number v-model="ruleForm.evaluationIntervalSeconds" :min="60" :step="60"/></el-form-item></div></el-form><template #footer><el-button @click="ruleDialog=false">取消</el-button><el-button type="primary" :disabled="!ruleForm.ruleCode.trim()||!ruleForm.ruleName.trim()" @click="createRule">创建规则</el-button></template></el-dialog>
  </div>
</template>

<style scoped>
.monitor-shell{display:grid;gap:18px}.monitor-hero{display:flex;justify-content:space-between;gap:24px;padding:28px;border-radius:22px;color:#eefbf7;background:radial-gradient(circle at 80% 0,#276f64 0,transparent 34%),linear-gradient(135deg,#102f2a,#17483f)}.eyebrow{font:700 12px/1 ui-monospace;letter-spacing:.18em;color:#80d7c3}.monitor-hero h1{margin:10px 0 8px;font-size:30px}.monitor-hero p{margin:0;color:#b8d8d1}.collection-stamp{display:grid;align-content:center;min-width:240px;padding:18px;border:1px solid #ffffff2d;border-radius:16px;background:#ffffff0d}.collection-stamp span,.collection-stamp small{color:#a9ccc4}.collection-stamp strong{margin:5px 0;font-size:20px}.monitor-tabs{padding:18px;border:1px solid #dce8e5;border-radius:20px;background:#f7fbfa}.metric-grid{display:grid;grid-template-columns:repeat(6,1fr);gap:12px}.metric-card{display:grid;gap:13px;padding:18px;border-radius:16px;background:#fff;border:1px solid #dce8e5}.metric-card span{color:#6e8781;font-size:13px}.metric-card strong{font-size:25px;color:#173d35}.metric-card.teal{border-top:3px solid #28a184}.metric-card.blue{border-top:3px solid #4d83bd}.metric-card.amber{border-top:3px solid #d49a37}.metric-card.red{border-top:3px solid #cc655e}.detail-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px;margin-top:16px}.panel{padding:20px;border-radius:16px;background:#fff;border:1px solid #dce8e5}.panel h3{margin:0 0 14px;color:#173d35}.panel dl{margin:0}.panel dl div{display:flex;justify-content:space-between;padding:9px 0;border-bottom:1px dashed #e1e9e7}.panel dt{color:#718981}.panel dd{margin:0;font-weight:700;color:#244c44}@media(max-width:1100px){.metric-grid{grid-template-columns:repeat(3,1fr)}.detail-grid{grid-template-columns:1fr}}@media(max-width:640px){.monitor-hero{flex-direction:column}.metric-grid{grid-template-columns:repeat(2,1fr)}}
.performance-grid{grid-template-columns:repeat(2,1fr)}.scope-note{margin:-6px 0 12px;color:#78918c;font-size:12px}
.rule-toolbar{display:flex;justify-content:flex-end;margin-bottom:12px}.rule-form{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 14px}
</style>
