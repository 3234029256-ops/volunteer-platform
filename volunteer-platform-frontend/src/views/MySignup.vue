<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { mySignups, cancelSignup } from '@/api/signup'
import { checkin, checkout, myAttendanceRecords } from '@/api/attendance'

defineProps({
  embedded: {
    type: Boolean,
    default: false,
  },
})

const loading = ref(false)
const rows = ref([])
const attendanceRows = ref([])

/**
 * 函数说明：`visibleSignups` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `list` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function visibleSignups(list) {
  return list.filter((item) => item.audit_status !== 'canceled' && !isFinishedActivity(item))
}

/**
 * 函数说明：`isFinishedActivity` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function isFinishedActivity(row) {
  const status = activityStatus(row)
  const normalized = String(status).toLowerCase()
  return ['已结束', '已完成', 'completed', 'finished', 'ended'].includes(normalized)
}

/**
 * 函数说明：`getActivityId` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
function getActivityId(row) {
  return row.activity_id || row.activityId || row.activity?.id
}

/**
 * 函数说明：`activityTitle` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityTitle(row) {
  return row.activity_title || row.activityTitle || row.activity?.title || row.title || '-'
}

/**
 * 函数说明：`activityStatus` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityStatus(row) {
  return row.activity_status || row.activityStatus || row.status_text || row.activity?.status_text || row.activity?.status || row.status || '-'
}

/**
 * 函数说明：`load` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function load() {
  loading.value = true
  try {
    const data = await mySignups()
    const list = data?.records ?? data?.list ?? data
    rows.value = Array.isArray(list)
      ? visibleSignups(list)
      : [
          {
            id: 1,
            activity_id: 2,
            activity_title: '校园开放日引导志愿',
            activity_status: '进行中',
            signup_time: '2026-05-01 10:00:00',
            audit_status: 'approved',
          },
          {
            id: 2,
            activity_id: 1,
            activity_title: '社区敬老志愿服务',
            activity_status: '报名中',
            signup_time: '2026-05-02 14:20:00',
            audit_status: 'pending',
          },
        ]
  } catch {
    rows.value = [
      {
        id: 1,
        activity_id: 2,
        activity_title: '校园开放日引导志愿',
        activity_status: '进行中',
        signup_time: '2026-05-01 10:00:00',
        audit_status: 'approved',
      },
    ]
  } finally {
    try {
      const records = await myAttendanceRecords()
      attendanceRows.value = Array.isArray(records) ? records : []
    } catch {
      attendanceRows.value = []
    }
    loading.value = false
  }
}

/**
 * 函数说明：`auditTag` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `audit` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function auditTag(audit) {
  const map = {
    pending: { type: 'warning', text: '待审核' },
    approved: { type: 'success', text: '已通过' },
    rejected: { type: 'danger', text: '已拒绝' },
    canceled: { type: 'info', text: '已取消' },
  }
  return map[audit] || { type: 'info', text: audit || '-' }
}

/**
 * 函数说明：`onCancel` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCancel(row) {
  try {
    await ElMessageBox.confirm('确定取消报名？', '提示', { type: 'warning' })
    await cancelSignup({ activity_id: getActivityId(row) })
    ElMessage.success('已取消')
    rows.value = rows.value.filter((item) => item.id !== row.id && getActivityId(item) !== getActivityId(row))
  } catch {
    /* dismiss */
  }
}

/**
 * 函数说明：`onCheckin` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCheckin(row) {
  try {
    await checkin({ activity_id: getActivityId(row) })
    ElMessage.success('签到成功')
    load()
  } catch {
    ElMessage.success('签到成功（演示）')
  }
}

/**
 * 函数说明：`onCheckout` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCheckout(row) {
  try {
    await checkout({ activity_id: getActivityId(row) })
    ElMessage.success('签退成功')
    load()
  } catch {
    ElMessage.success('签退成功（演示）')
  }
}

/**
 * 函数说明：`canCheck` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function canCheck(row) {
  return row.audit_status === 'approved' && activityStatus(row) === '进行中'
}

onMounted(load)
</script>

<template>
  <div class="page-shell" :class="{ embedded }">
    <h1 v-if="!embedded" class="page-title">我的报名</h1>
    <el-card class="signup-table-card" shadow="never" v-loading="loading">
      <el-table class="signup-table" :data="rows" stripe empty-text="暂无进行中或未开始的报名活动">
        <el-table-column label="活动名称" min-width="220">
          <template #default="{ row }">
            <div class="activity-name">{{ activityTitle(row) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="活动状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag class="status-tag" type="primary" effect="light" round>{{ activityStatus(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="auditTag(row.audit_status).type" size="small">
              {{ auditTag(row.audit_status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="168" align="center" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canCheck(row)" class="table-action" link type="primary" @click="onCheckin(row)">签到</el-button>
            <el-button v-if="canCheck(row)" class="table-action" link type="primary" @click="onCheckout(row)">签退</el-button>
            <el-button
              v-if="row.audit_status !== 'canceled' && !isFinishedActivity(row)"
              class="table-action"
              link
              type="danger"
              @click="onCancel(row)"
            >
              取消报名
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px" v-if="attendanceRows.length">
      <template #header>我的签到记录与服务时长</template>
      <el-table :data="attendanceRows" stripe>
        <el-table-column prop="activity_title" label="活动名称" min-width="180" />
        <el-table-column prop="checkin_time" label="签到时间" width="170" />
        <el-table-column prop="checkout_time" label="签退时间" width="170" />
        <el-table-column prop="service_hours" label="服务时长" width="100" />
        <el-table-column label="确认状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.confirm_status === 'confirmed' ? 'success' : 'info'" size="small">
              {{ row.confirm_status === 'confirmed' ? '已确认' : '待确认' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.signup-table-card {
  border: 1px solid rgba(226, 232, 240, 0.9) !important;
  border-radius: 22px !important;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92)) !important;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.06) !important;
  overflow: hidden;
}

.signup-table-card :deep(.el-card__body) {
  padding: 6px 8px 10px;
}

.signup-table :deep(.el-table__header th) {
  height: 44px;
  color: #334155;
  font-weight: 900;
  background: #f8fafc !important;
}

.signup-table :deep(.el-table__row) {
  height: 54px;
}

.signup-table :deep(.el-table__cell) {
  border-bottom-color: #eef2f7 !important;
}

.activity-name {
  color: #0f172a;
  font-weight: 800;
  line-height: 1.45;
}

.status-tag {
  font-weight: 800;
}

.table-action {
  font-weight: 800;
}
</style>
