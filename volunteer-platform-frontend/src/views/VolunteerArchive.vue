<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, shallowRef } from 'vue'
import * as echarts from 'echarts'
import { archiveOverview } from '@/api/archive'
import { mySignups } from '@/api/signup'

const loading = ref(false)
const overview = ref({})
const signups = ref([])
const typeRef = ref(null)
const trendRef = ref(null)
const typeChart = shallowRef(null)
const trendChart = shallowRef(null)

const demoSignups = [
  { id: 1, activity_title: '敬老院陪伴服务', activity_status: '已结束', audit_status: 'approved', signup_time: '2026-03-08 09:20:00', activity: { title: '敬老院陪伴服务', start_time: '2026-03-16 09:00:00', location: '霞山区 爱心敬老院', type_id: 2, type_name: '社区服务', hours: 4 }, score: 5 },
  { id: 2, activity_title: '滨湖公园环保清洁', activity_status: '已结束', audit_status: 'approved', signup_time: '2026-04-02 14:10:00', activity: { title: '滨湖公园环保清洁', start_time: '2026-04-10 08:30:00', location: '赤坎区 滨湖公园', type_id: 1, type_name: '环保公益', hours: 3 }, score: 5 },
  { id: 3, activity_title: '金沙湾沙滩清洁', activity_status: '报名中', audit_status: 'approved', signup_time: '2026-04-22 10:00:00', activity: { title: '金沙湾沙滩清洁', start_time: '2026-05-18 08:30:00', location: '赤坎区 金沙湾', type_id: 1, type_name: '环保公益', hours: 3 } },
  { id: 4, activity_title: '湛江西站志愿服务', activity_status: '报名中', audit_status: 'pending', signup_time: '2026-05-06 16:30:00', activity: { title: '湛江西站志愿服务', start_time: '2026-05-28 09:00:00', location: '麻章区 湛江西站', type_id: 3, type_name: '交通引导', hours: 2 } },
]

const districts = ['赤坎区', '霞山区', '麻章区', '坡头区', '遂溪县', '徐闻县', '廉江市', '雷州市', '吴川市', '开发区']

/**
 * 函数说明：`valueOf` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row`、`keys`、`fallback` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function valueOf(row, keys, fallback = '') {
  for (const key of keys) {
    const value = key.split('.').reduce((obj, name) => obj?.[name], row)
    if (value !== undefined && value !== null && value !== '') return value
  }
  return fallback
}

/**
 * 函数说明：`normalize` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalize(row) {
  const title = valueOf(row, ['activity.title', 'activity_title', 'activityTitle', 'title'], '未命名活动')
  const status = valueOf(row, ['activity_status', 'activityStatus', 'activity.status_text', 'activity.status', 'status'], '-')
  const audit = valueOf(row, ['audit_status', 'auditStatus'], 'pending')
  const location = valueOf(row, ['activity_location', 'activityLocation', 'activity.location', 'activity.address', 'location', 'address'], '湛江市')
  const typeName = valueOf(row, ['activity_type_name', 'activityTypeName', 'activity.type_name', 'activity.typeName', 'type_name', 'typeName'], '') || typeNameById(valueOf(row, ['activity_type_id', 'activityTypeId', 'activity.type_id', 'activity.typeId', 'type_id', 'typeId'], 0))
  return {
    id: row.id || `${title}-${valueOf(row, ['signup_time', 'signupTime'], '')}`,
    title,
    status,
    audit,
    location,
    typeName,
    signupTime: valueOf(row, ['signup_time', 'signupTime'], ''),
    startTime: valueOf(row, ['activity_start_time', 'activityStartTime', 'activity.start_time', 'activity.startTime', 'start_time', 'startTime'], ''),
    approvedTime: valueOf(row, ['audit_time', 'auditTime', 'approved_time', 'approvedTime'], ''),
    hours: Number(valueOf(row, ['activity.hours', 'hours', 'service_hours', 'serviceHours'], 0)),
    score: valueOf(row, ['score', 'rating'], ''),
  }
}

/**
 * 函数说明：`typeNameById` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function typeNameById(id) {
  return { 1: '环保公益', 2: '社区服务', 3: '交通引导', 4: '校园服务', 5: '大型赛会' }[Number(id)] || '其他服务'
}

/**
 * 函数说明：`toDate` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `time` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function toDate(time) {
  if (!time) return null
  if (Array.isArray(time)) {
    const [year, month = 1, day = 1, hour = 0, minute = 0, second = 0] = time.map(Number)
    const date = new Date(year, month - 1, day, hour, minute, second)
    return Number.isNaN(date.getTime()) ? null : date
  }
  if (typeof time === 'object') {
    const value = time.dateTime || time.date || time.value || time.time
    return toDate(value)
  }
  const text = String(time).trim()
  const date = new Date(text.includes('T') ? text : text.replace(/-/g, '/'))
  return Number.isNaN(date.getTime()) ? null : date
}

/**
 * 函数说明：`monthLabel` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `time` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function monthLabel(time) {
  const date = toDate(time)
  if (!date) return '时间待定'
  return `${date.getFullYear()}年${date.getMonth() + 1}月`
}

/**
 * 函数说明：`hasValidTime` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `time` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function hasValidTime(time) {
  return Boolean(toDate(time))
}

/**
 * 函数说明：`shortDate` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `time` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function shortDate(time) {
  const date = toDate(time)
  if (!date) return '待定'
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  return `${month}-${day} ${hour}:${minute}`
}

/**
 * 函数说明：`isFinished` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function isFinished(item) {
  return ['已结束', '已完成', 'completed', 'finished'].includes(item.status)
}

/**
 * 函数说明：`itemState` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function itemState(item) {
  if (item.audit === 'canceled') return { type: 'info', text: '已取消', node: 'dashed' }
  if (item.audit === 'pending') return { type: 'warning', text: '待审核', node: 'hollow' }
  if (item.audit === 'rejected') return { type: 'danger', text: '已拒绝', node: 'hollow' }
  if (isFinished(item)) return { type: 'success', text: item.score ? `已完成 ★${item.score}分` : '已完成', node: 'solid' }
  return { type: 'success', text: '已通过，等待活动开始', node: 'solid' }
}

const normalizedSignups = computed(() => signups.value.map(normalize))

const archiveOverviewData = computed(() => {
  const items = normalizedSignups.value
  const fallbackHours = items.reduce((sum, item) => sum + item.hours, 0)
  return {
    totalHours: overview.value.totalHours ?? overview.value.total_hours ?? fallbackHours,
    activityCount: overview.value.activityCount ?? overview.value.activity_count ?? items.length,
  }
})

const groupedTimeline = computed(() => {
  const groups = new Map()
  normalizedSignups.value.forEach((item) => {
    const month = monthLabel(item.startTime || item.signupTime)
    if (!groups.has(month)) groups.set(month, [])
    groups.get(month).push(item)
  })
  return Array.from(groups.entries()).map(([month, items]) => ({ month, items }))
})

const districtStats = computed(() => {
  return districts.map((name) => ({
    name,
    count: normalizedSignups.value.filter((item) => item.location.includes(name)).length,
  }))
})

const activeDistrictCount = computed(() => districtStats.value.filter((item) => item.count > 0).length)

const typeStats = computed(() => {
  const map = new Map()
  normalizedSignups.value.forEach((item) => map.set(item.typeName, (map.get(item.typeName) || 0) + 1))
  return Array.from(map.entries()).map(([name, value]) => ({ name, value }))
})

const trendStats = computed(() => {
  const map = new Map()
  normalizedSignups.value
    .filter((item) => hasValidTime(item.startTime))
    .forEach((item) => {
      const label = monthLabel(item.startTime)
      map.set(label, (map.get(label) || 0) + 1)
    })
  return Array.from(map.entries()).map(([month, count]) => ({ month, count }))
})

/**
 * 函数说明：`load` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function load() {
  loading.value = true
  try {
    const [o, s] = await Promise.all([archiveOverview().catch(() => ({})), mySignups().catch(() => demoSignups)])
    const list = s?.records ?? s?.list ?? s
    overview.value = o || {}
    signups.value = Array.isArray(list) && list.length ? list : demoSignups
    await nextTick()
    renderTypeChart()
    renderTrendChart()
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`ensureChart` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function ensureChart() {
  if (!typeRef.value) return null
  if (!typeChart.value) typeChart.value = echarts.init(typeRef.value)
  return typeChart.value
}

/**
 * 函数说明：`ensureTrendChart` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function ensureTrendChart() {
  if (!trendRef.value) return null
  if (!trendChart.value) trendChart.value = echarts.init(trendRef.value)
  return trendChart.value
}

/**
 * 函数说明：`renderTypeChart` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function renderTypeChart() {
  const chart = ensureChart()
  if (!chart) return
  const data = typeStats.value.length ? typeStats.value : [{ name: '暂无数据', value: 1 }]
  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, left: 'center' },
    color: ['#0d9488', '#14b8a6', '#22c55e', '#38bdf8', '#f59e0b', '#a78bfa'],
    series: [{ name: '服务类型', type: 'pie', radius: ['42%', '68%'], center: ['50%', '43%'], data, label: { formatter: '{b}\n{d}%' } }],
  })
}

/**
 * 函数说明：`renderTrendChart` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function renderTrendChart() {
  const chart = ensureTrendChart()
  if (!chart) return
  const data = trendStats.value
  const hasData = data.length > 0
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 36, right: 18, top: 32, bottom: 34 },
    xAxis: { type: 'category', data: hasData ? data.map((item) => item.month) : ['暂无活动时间'], axisTick: { alignWithLabel: true } },
    yAxis: { type: 'value', minInterval: 1, name: '参与次数' },
    series: [
      {
        name: '参与次数',
        type: 'line',
        smooth: true,
        symbolSize: 8,
        data: hasData ? data.map((item) => item.count) : [0],
        areaStyle: { color: 'rgba(20, 184, 166, 0.14)' },
        lineStyle: { width: 3, color: '#0d9488' },
        itemStyle: { color: '#0d9488' },
      },
    ],
  })
}

/**
 * 函数说明：`resize` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function resize() {
  typeChart.value?.resize()
  trendChart.value?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  window.removeEventListener('resize', resize)
  typeChart.value?.dispose()
  trendChart.value?.dispose()
})
</script>

<template>
  <div class="archive" v-loading="loading">
    <el-row :gutter="16" class="overview-row">
      <el-col :xs="12" :md="6"><el-card shadow="never" class="overview-card"><el-statistic title="累计服务时长" :value="archiveOverviewData.totalHours" suffix="小时" /></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never" class="overview-card"><el-statistic title="参与活动总数" :value="archiveOverviewData.activityCount" /></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never" class="overview-card"><el-statistic title="点亮区域" :value="activeDistrictCount" suffix="个" /></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never" class="overview-card"><el-statistic title="服务类型" :value="typeStats.length" suffix="类" /></el-card></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="13">
        <el-card shadow="never" class="archive-card timeline-card">
          <template #header>成长时间轴</template>
          <div v-for="group in groupedTimeline" :key="group.month" class="month-group">
            <h3>{{ group.month }}</h3>
            <div v-for="item in group.items" :key="item.id" class="timeline-item" :class="itemState(item).node">
              <div class="timeline-dot" />
              <div class="timeline-content">
                <div class="timeline-main">
                  <strong>{{ item.title }}</strong>
                  <el-tag :type="itemState(item).type" size="small">{{ itemState(item).text }}</el-tag>
                </div>
                <p>{{ shortDate(item.startTime || item.signupTime) }} · {{ item.location }}</p>
              </div>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="archive-card trend-card">
          <template #header>志愿服务趋势</template>
          <div ref="trendRef" class="trend-chart" />
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="11">
        <el-card shadow="never" class="archive-card footprint-card">
          <template #header>服务足迹地图</template>
          <div class="zhanjiang-map">
            <div v-for="item in districtStats" :key="item.name" class="district" :class="{ active: item.count > 0 }">
              <span>{{ item.name }}</span>
              <b>{{ item.count }}</b>
            </div>
          </div>
          <p class="muted">根据活动地点字段识别湛江各区县，参与过服务的区域会被点亮。</p>
        </el-card>

        <el-card shadow="never" class="archive-card">
          <template #header>服务类型与领域</template>
          <div ref="typeRef" class="type-chart" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.overview-card,
.archive-card {
  border-radius: 12px;
  margin-bottom: 16px;
}

.timeline-card {
  min-height: 560px;
}

.month-group h3 {
  margin: 4px 0 14px;
  font-size: 16px;
  color: var(--vp-text);
}

.timeline-item {
  position: relative;
  display: grid;
  grid-template-columns: 18px 1fr;
  gap: 12px;
  padding-bottom: 18px;
}

.timeline-item::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 18px;
  bottom: 0;
  border-left: 2px solid #ccfbf1;
}

.timeline-item.dashed::before {
  border-left-style: dashed;
}

.timeline-dot {
  z-index: 1;
  width: 14px;
  height: 14px;
  margin-top: 4px;
  border-radius: 50%;
  border: 2px solid #0d9488;
  background: #fff;
}

.timeline-item.solid .timeline-dot {
  background: #0d9488;
}

.timeline-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.timeline-content p,
.muted {
  margin: 6px 0 0;
  color: var(--vp-muted);
  font-size: 13px;
}

.zhanjiang-map {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  padding: 8px;
}

.district {
  min-height: 74px;
  padding: 12px;
  border-radius: 14px;
  border: 1px dashed #cbd5e1;
  background: #f8fafc;
  color: var(--vp-muted);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.district.active {
  border-style: solid;
  border-color: #14b8a6;
  background: linear-gradient(135deg, #ccfbf1, #ecfeff);
  color: var(--vp-primary-dark);
  box-shadow: 0 8px 18px rgba(13, 148, 136, 0.12);
}

.district b {
  font-size: 22px;
}

.type-chart,
.trend-chart {
  height: 300px;
  width: 100%;
}

@media (max-width: 768px) {
  .zhanjiang-map {
    grid-template-columns: repeat(2, 1fr);
  }

  .timeline-main {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
