<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  listActivityAttendanceRecords,
  getActivityAttendanceStatistics,
  exportAttendanceUrl,
} from '@/api/attendance'
import { listActivities } from '@/api/activity'

const route = useRoute()
const router = useRouter()

const activityId = computed(() => {
  const q = route.query.activityId
  return q ? Number(q) : null
})
const selectedActivityId = ref(activityId.value)
const loading = ref(false)
const rows = ref([])
const stats = ref({})
const activities = ref([])
const activitiesLoading = ref(false)

/**
 * 函数说明：`loadActivities` 用于加载活动列表供下拉选择。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：调用接口获取活动列表，填充活动下拉框选项。
 * 输出：更新 activities 响应式变量。
 */
async function loadActivities() {
  activitiesLoading.value = true
  try {
    const data = await listActivities({ size: 100 })
    const list = Array.isArray(data) ? data : (data?.records || data?.list || [])
    activities.value = list
  } catch {
    activities.value = []
  } finally {
    activitiesLoading.value = false
  }
}

/**
 * 函数说明：`load` 用于读取签到记录和统计数据。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：调用接口获取指定活动的签到记录和统计数据。
 * 输出：更新 rows 和 stats 响应式变量。
 */
async function load() {
  if (!selectedActivityId.value) return
  loading.value = true
  try {
    const [recordData, statData] = await Promise.all([
      listActivityAttendanceRecords(selectedActivityId.value),
      getActivityAttendanceStatistics(selectedActivityId.value),
    ])
    rows.value = Array.isArray(recordData) ? recordData : []
    stats.value = statData || {}
  } catch {
    rows.value = []
    stats.value = {}
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`onActivityChange` 用于切换活动时更新路由和重新加载数据。
 * 输入：参数 `id` 由活动下拉框传入。
 * 功能：更新路由查询参数并重新加载签到数据。
 * 输出：无显式返回值，通过响应式变量和路由变化体现结果。
 */
function onActivityChange(id) {
  selectedActivityId.value = id
  router.replace({ query: { activityId: id } })
  load()
}

/**
 * 函数说明：`exportList` 用于导出当前活动的签到记录。
 * 输入：无显式参数。
 * 功能：打开导出链接下载 CSV 文件。
 * 输出：无显式返回值。
 */
function exportList() {
  if (selectedActivityId.value) {
    window.open(exportAttendanceUrl(selectedActivityId.value), '_blank')
    ElMessage.success('签到记录导出已开始，请查看下载文件')
  }
}

onMounted(async () => {
  await loadActivities()
  // 如果路由中有 activityId 则使用，否则自动选择第一个活动
  if (activityId.value) {
    selectedActivityId.value = activityId.value
  } else if (activities.value.length > 0) {
    selectedActivityId.value = activities.value[0].id
    router.replace({ query: { activityId: activities.value[0].id } })
  }
  load()
})

// 监听路由变化（浏览器前进后退）
watch(activityId, (newVal) => {
  if (newVal && newVal !== selectedActivityId.value) {
    selectedActivityId.value = newVal
    load()
  }
})
</script>

<template>
  <div class="page-shell">
    <h1 class="page-title">签到与时长管理</h1>

    <div class="activity-selector">
      <span class="selector-label">选择活动：</span>
      <el-select
        v-model="selectedActivityId"
        placeholder="请选择活动"
        @change="onActivityChange"
        :loading="activitiesLoading"
        style="width: 360px"
        filterable
      >
        <el-option
          v-for="act in activities"
          :key="act.id"
          :label="`#${act.id} ${act.title}`"
          :value="act.id"
        />
      </el-select>
    </div>

    <el-row :gutter="16" class="stats-row">
      <el-col :xs="12" :md="6"><el-card shadow="never"><div class="stat-num">{{ stats.approved_count || 0 }}</div><div class="stat-label">通过报名</div></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never"><div class="stat-num">{{ stats.checkin_count || 0 }}</div><div class="stat-label">已签到 / {{ stats.checkin_rate || 0 }}%</div></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never"><div class="stat-num">{{ stats.checkout_count || 0 }}</div><div class="stat-label">已签退 / {{ stats.checkout_rate || 0 }}%</div></el-card></el-col>
      <el-col :xs="12" :md="6"><el-card shadow="never"><div class="stat-num">{{ stats.total_service_hours || 0 }}</div><div class="stat-label">总服务时长</div></el-card></el-col>
    </el-row>

    <div class="toolbar">
      <el-button type="primary" @click="load">刷新</el-button>
      <el-button @click="exportList" :disabled="!selectedActivityId">导出签到记录 CSV</el-button>
    </div>

    <el-card shadow="never" v-loading="loading">
      <el-table :data="rows" stripe empty-text="暂无签到记录">
        <el-table-column prop="student_no" label="学号" width="130" />
        <el-table-column prop="real_name" label="姓名" width="100" />
        <el-table-column prop="college" label="学院" min-width="150" />
        <el-table-column prop="checkin_time" label="签到时间" width="170" />
        <el-table-column prop="checkout_time" label="签退时间" width="170" />
        <el-table-column label="签到状态" width="100">
          <template #default="{ row }"><el-tag size="small">{{ row.checkin_status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="签退状态" width="100">
          <template #default="{ row }"><el-tag size="small">{{ row.checkout_status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="service_hours" label="服务时长(小时)" width="120" />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.activity-selector {
  display: flex;
  align-items: center;
  margin: -4px 0 12px;
}
.selector-label {
  margin-right: 8px;
  font-size: 14px;
  color: var(--vp-muted);
}
.stats-row { margin: 12px 0 16px; }
.stat-num { font-size: 26px; font-weight: 700; color: #0f766e; }
.stat-label { color: var(--vp-muted); margin-top: 4px; }
</style>
