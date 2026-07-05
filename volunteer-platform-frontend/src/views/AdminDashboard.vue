<script setup>
import { nextTick, onMounted, onUnmounted, reactive, ref, shallowRef, computed } from 'vue'

import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listUsers, updateUserStatus } from '@/api/user'
import { useUserStore } from '@/store/user'
import { listActivities, deleteActivity, listActivityTypes, addActivityType, updateActivityType } from '@/api/activity'
import { listNotices, addNotice, updateNotice, deleteNotice } from '@/api/notice'
import { statCollegeHours, statActivityType, statMonthly, statOverview } from '@/api/stat'
import { demoActivities, demoActivityTypes, demoNotices } from '@/utils/demoData'
import ExportRecordDialog from '@/components/ExportRecordDialog.vue'

const activeTab = ref('users')
const exportVisible = ref(false)
const userStore = useUserStore()

const userLoading = ref(false)
const userRows = ref([])
const userKeyword = ref('')
const selectedRole = ref('')
const roleOptions = [
  { label: '全部用户', value: '' },
  { label: 'student', value: 'student' },
  { label: 'organizer', value: 'organizer' },
]
const currentUserId = computed(() => userStore.user?.id)
const visibleUserRows = computed(() =>
  userRows.value.filter((user) => user.role !== 'admin' && user.id !== currentUserId.value)
)

const actLoading = ref(false)
const actRows = ref([])

const types = ref([])
const typeDialogVisible = ref(false)
const typeDialogMode = ref('add')
const typeSaving = ref(false)
const typeForm = reactive({ id: null, type_name: '' })

const noticeLoading = ref(false)
const noticeRows = ref([])
const noticeForm = reactive({ title: '', content: '' })
const noticeDialogVisible = ref(false)
const noticeSaving = ref(false)
const noticeEditForm = reactive({ id: null, title: '', content: '', status: 'published' })

const chartTypeRef = ref(null)
const chartCollegeRef = ref(null)
const chartMonthlyRef = ref(null)
const chartType = shallowRef(null)
const chartCollege = shallowRef(null)
const chartMonthly = shallowRef(null)
const statLoading = ref(false)
const statOverviewData = ref({ user_count: 0, activity_count: 0, signup_count: 0, total_hours: 0 })
const typeStatRows = ref([])
const collegeStatRows = ref([])
const monthlyStatRows = ref([])

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}

const statCards = computed(() => [
  { label: '注册用户', value: Number(statOverviewData.value.user_count || 0), suffix: '人', tone: 'blue' },
  { label: '活动总数', value: Number(statOverviewData.value.activity_count || 0), suffix: '场', tone: 'green' },
  { label: '报名记录', value: Number(statOverviewData.value.signup_count || 0), suffix: '条', tone: 'orange' },
  { label: '认证时长', value: Number(statOverviewData.value.total_hours || 0), suffix: '小时', tone: 'purple' },
])

/**
 * 函数说明：`loadUsers` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadUsers() {
  userLoading.value = true
  try {
    const params = { page: 1, size: 50 }
    if (selectedRole.value) params.role = selectedRole.value
    if (userKeyword.value.trim()) params.keyword = userKeyword.value.trim()
    const data = await listUsers(params)
    const list = data?.records ?? data?.list ?? data
    userRows.value = Array.isArray(list)
      ? list
      : [
          { id: 1, username: '2023001', real_name: '王小明', role: 'student', college: '计算机学院', status: 1 },
          { id: 2, username: 'org01', real_name: '李老师', role: 'organizer', college: '团委', status: 1 },
        ]
  } catch {
    userRows.value = [{ id: 1, username: 'demo', real_name: '演示', role: 'student', college: '-', status: 1 }]
  } finally {
    userLoading.value = false
  }
}

/**
 * 函数说明：`selectRole` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `role` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function selectRole(role) {
  selectedRole.value = role
  loadUsers()
}

/**
 * 函数说明：`loadActs` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadActs() {
  actLoading.value = true
  try {
    const data = await listActivities({ page: 1, size: 50 })
    const list = data?.records ?? data?.list ?? data
    actRows.value = Array.isArray(list) ? list : demoActivities
  } catch {
    actRows.value = demoActivities
  } finally {
    actLoading.value = false
  }
}

/**
 * 函数说明：`loadTypes` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadTypes() {
  try {
    const data = await listActivityTypes()
    types.value = Array.isArray(data) ? data : []
  } catch {
    types.value = [...demoActivityTypes]
  }
}

/**
 * 函数说明：`openTypeDialog` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function openTypeDialog(row) {
  typeDialogMode.value = row ? 'edit' : 'add'
  typeForm.id = row?.id ?? null
  typeForm.type_name = row?.type_name ?? row?.typeName ?? ''
  typeDialogVisible.value = true
}

/**
 * 函数说明：`closeTypeDialog` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function closeTypeDialog() {
  typeDialogVisible.value = false
  typeForm.id = null
  typeForm.type_name = ''
}

/**
 * 函数说明：`saveActivityType` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function saveActivityType() {
  const typeName = typeForm.type_name.trim()
  if (!typeName) {
    ElMessage.warning('请输入分类名称')
    return
  }
  typeSaving.value = true
  try {
    if (typeDialogMode.value === 'edit') {
      await updateActivityType(typeForm.id, { type_name: typeName })
      ElMessage.success('分类已更新')
    } else {
      await addActivityType({ type_name: typeName })
      ElMessage.success('分类已新增')
    }
    closeTypeDialog()
    loadTypes()
  } finally {
    typeSaving.value = false
  }
}

/**
 * 函数说明：`loadNotices` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadNotices() {
  noticeLoading.value = true
  try {
    const data = await listNotices({ page: 1, size: 50 })
    const list = data?.records ?? data?.list ?? data
    noticeRows.value = Array.isArray(list) ? list : demoNotices
  } catch {
    noticeRows.value = demoNotices.map((n) => ({ ...n, status: 1 }))
  } finally {
    noticeLoading.value = false
  }
}

/**
 * 函数说明：`openNoticeDialog` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function openNoticeDialog(row) {
  noticeEditForm.id = row.id
  noticeEditForm.title = row.title || ''
  noticeEditForm.content = row.content || ''
  noticeEditForm.status = row.status || 'published'
  noticeDialogVisible.value = true
}

/**
 * 函数说明：`closeNoticeDialog` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function closeNoticeDialog() {
  noticeDialogVisible.value = false
  noticeEditForm.id = null
  noticeEditForm.title = ''
  noticeEditForm.content = ''
  noticeEditForm.status = 'published'
}

/**
 * 函数说明：`saveNoticeEdit` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function saveNoticeEdit() {
  if (!noticeEditForm.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  noticeSaving.value = true
  try {
    await updateNotice({
      id: noticeEditForm.id,
      title: noticeEditForm.title.trim(),
      content: noticeEditForm.content,
      status: noticeEditForm.status,
    })
    ElMessage.success('公告已更新')
    closeNoticeDialog()
    loadNotices()
  } finally {
    noticeSaving.value = false
  }
}

/**
 * 函数说明：`renderStatCharts` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function renderStatCharts() {
  if (chartTypeRef.value && !chartType.value) chartType.value = echarts.init(chartTypeRef.value)
  if (chartCollegeRef.value && !chartCollege.value) chartCollege.value = echarts.init(chartCollegeRef.value)
  if (chartMonthlyRef.value && !chartMonthly.value) chartMonthly.value = echarts.init(chartMonthlyRef.value)

  const typeData = typeStatRows.value.map((item) => ({
    value: Number(item.count || 0),
    name: item.type_name || item.typeName || `分类${item.type_id || ''}`,
  }))
  const collegeNames = collegeStatRows.value.map((item) => item.college || '未知学院')
  const collegeHours = collegeStatRows.value.map((item) => Number(item.hours || 0))
  const monthNames = monthlyStatRows.value.map((item) => item.month)
  const monthHours = monthlyStatRows.value.map((item) => Number(item.hours || 0))

  chartType.value?.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      {
        name: '活动数量',
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        data: typeData,
        label: { formatter: '{b}\n{c}场' },
      },
    ],
  })

  chartCollege.value?.setOption({
    tooltip: { trigger: 'axis', valueFormatter: (value) => `${value} 小时` },
    grid: { left: 44, right: 16, top: 26, bottom: 76 },
    xAxis: { type: 'category', data: collegeNames, axisLabel: { rotate: 28 } },
    yAxis: { type: 'value', name: '小时' },
    series: [
      {
        name: '认证时长',
        type: 'bar',
        data: collegeHours,
        barMaxWidth: 34,
        itemStyle: { color: '#0d9488', borderRadius: [8, 8, 0, 0] },
      },
    ],
  })

  chartMonthly.value?.setOption({
    tooltip: { trigger: 'axis', valueFormatter: (value) => `${value} 小时` },
    grid: { left: 44, right: 18, top: 28, bottom: 42 },
    xAxis: { type: 'category', data: monthNames },
    yAxis: { type: 'value', name: '小时' },
    series: [
      {
        name: '月度服务时长',
        type: 'line',
        smooth: true,
        symbolSize: 8,
        areaStyle: { color: 'rgba(37, 99, 235, .14)' },
        lineStyle: { color: '#2563eb', width: 3 },
        itemStyle: { color: '#2563eb' },
        data: monthHours,
      },
    ],
  })
}

/**
 * 函数说明：`refreshStats` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function refreshStats() {
  statLoading.value = true
  try {
    const [overview, typeRows, collegeRows, monthlyRows] = await Promise.all([
      statOverview(),
      statActivityType(),
      statCollegeHours(),
      statMonthly(),
    ])
    statOverviewData.value = overview || statOverviewData.value
    typeStatRows.value = Array.isArray(typeRows) ? typeRows : []
    collegeStatRows.value = Array.isArray(collegeRows) ? collegeRows : []
    monthlyStatRows.value = Array.isArray(monthlyRows) ? monthlyRows : []
  } catch {
    ElMessage.warning('统计数据加载失败，请确认后端服务和数据库连接正常')
  } finally {
    statLoading.value = false
  }
  await nextTick()
  renderStatCharts()
  await nextTick()
  resizeCharts()
}

/**
 * 函数说明：`resizeCharts` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function resizeCharts() {
  chartType.value?.resize()
  chartCollege.value?.resize()
  chartMonthly.value?.resize()
}

/**
 * 函数说明：`onTabChange` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `name` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onTabChange(name) {
  if (name === 'users') loadUsers()
  if (name === 'activities') loadActs()
  if (name === 'notices') loadNotices()
  if (name === 'stats') await refreshStats()
}

/**
 * 函数说明：`toggleUserStatus` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function toggleUserStatus(row) {
  const nextStatus = row.status === 1 ? 0 : 1
  const actionText = nextStatus === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确定${actionText}用户“${row.real_name || row.username}”？`, '提示', { type: 'warning' })
    await updateUserStatus(row.id, nextStatus)
    row.status = nextStatus
    ElMessage.success(`已${actionText}`)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.info('操作已取消或未完成')
  }
}

/**
 * 函数说明：`removeAct` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function removeAct(row) {
  try {
    await ElMessageBox.confirm('确定删除该活动？', '提示', { type: 'warning' })
    await deleteActivity(row.id)
    ElMessage.success('已删除')
    loadActs()
  } catch {
    ElMessage.info('已取消或后端未就绪')
  }
}

/**
 * 函数说明：`createNotice` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function createNotice() {
  if (!noticeForm.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  try {
    await addNotice(noticeForm)
    ElMessage.success('已发布')
    noticeForm.title = ''
    noticeForm.content = ''
    loadNotices()
  } catch {
    noticeRows.value.unshift({
      id: Date.now(),
      title: noticeForm.title,
      create_time: new Date().toISOString().slice(0, 19).replace('T', ' '),
      status: 1,
    })
    ElMessage.success('已添加（演示）')
  }
}

/**
 * 函数说明：`removeNotice` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function removeNotice(row) {
  try {
    await deleteNotice(row.id)
    ElMessage.success('已删除')
    loadNotices()
  } catch {
    noticeRows.value = noticeRows.value.filter((n) => n.id !== row.id)
    ElMessage.success('已删除（演示）')
  }
}

onMounted(() => {
  loadUsers()
  loadTypes()
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  chartType.value?.dispose()
  chartCollege.value?.dispose()
  chartMonthly.value?.dispose()
})
</script>

<template>
  <div class="admin">
    <aside class="aside">
      <div class="brand">管理后台</div>
      <el-menu
        :default-active="activeTab"
        class="menu"
        @select="
          (key) => {
            activeTab = key
            onTabChange(key)
          }
        "
      >
        <el-menu-item index="users">用户管理</el-menu-item>
        <el-menu-item index="activities">活动管理</el-menu-item>
        <el-menu-item index="types">分类管理</el-menu-item>
        <el-menu-item index="notices">公告管理</el-menu-item>
        <el-menu-item index="stats">数据统计</el-menu-item>
        <el-menu-item index="settings">系统设置</el-menu-item>
        <el-menu-item index="roles">权限管理</el-menu-item>
      </el-menu>
    </aside>
    <main class="main">
      <div v-show="activeTab === 'users'" class="panel">
        <div class="panel-head-row">
          <div>
            <h2 class="panel-title">用户管理</h2>
            <p class="panel-subtitle">管理员账号不在此列表展示，可按角色快速筛选并禁用普通用户。</p>
          </div>
        </div>
        <div class="toolbar user-toolbar">
          <el-input
            v-model="userKeyword"
            placeholder="搜索账号 / 姓名 / 手机号"
            class="user-search"
            clearable
            @clear="loadUsers"
            @keyup.enter="loadUsers"
          />
          <el-button type="primary" @click="loadUsers">查询</el-button>
          <el-segmented v-model="selectedRole" :options="roleOptions" class="role-segmented" @change="selectRole" />
        </div>
        <el-table v-loading="userLoading" :data="visibleUserRows" stripe class="user-table" row-key="id" empty-text="暂无符合条件的用户">
          <el-table-column prop="username" label="账号" min-width="170" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="account-cell">{{ row.username }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="real_name" label="姓名" width="110" show-overflow-tooltip />
          <el-table-column prop="role" label="角色" width="120">
            <template #default="{ row }">
              <el-tag size="small" effect="plain" :type="row.role === 'student' ? 'success' : 'warning'">
                {{ row.role }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="phone" label="手机号" width="130" />
          <el-table-column prop="college" label="学院" min-width="150" show-overflow-tooltip />
          <el-table-column prop="major" label="专业" min-width="150" show-overflow-tooltip />
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '正常' : '禁用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="{ row }">
              <el-button :type="row.status === 1 ? 'danger' : 'primary'" :link="row.status === 1" class="status-action" @click="toggleUserStatus(row)">
                {{ row.status === 1 ? '禁用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-show="activeTab === 'activities'" class="panel">
        <h2 class="panel-title">活动管理</h2>
        <el-table v-loading="actLoading" :data="actRows" stripe style="width: 100%">
          <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
          <el-table-column prop="type_name" label="分类" width="120">
            <template #default="{ row }">
              <el-tag size="small" effect="plain">{{ row.type_name || '未分类' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="location" label="地点" min-width="120" />
          <el-table-column prop="status" label="状态" width="100" />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button link type="danger" @click="removeAct(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-show="activeTab === 'types'" class="panel">
        <div class="panel-head-row">
          <h2 class="panel-title">分类管理</h2>
          <el-button type="primary" @click="openTypeDialog()">新增分类</el-button>
        </div>
        <el-table :data="types" stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="type_name" label="分类名称" />
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button type="primary" @click="openTypeDialog(row)">编辑</el-button>
              <el-button link type="danger">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <p class="hint">分类名称修改后会同步影响活动列表中的分类展示。</p>
      </div>

      <div v-show="activeTab === 'notices'" class="panel">
        <h2 class="panel-title">公告管理</h2>
        <el-form :inline="true" :model="noticeForm" class="notice-form">
          <el-form-item label="标题">
            <el-input v-model="noticeForm.title" placeholder="公告标题" style="width: 220px" />
          </el-form-item>
          <el-form-item label="内容">
            <el-input v-model="noticeForm.content" placeholder="正文" style="width: 320px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="createNotice">发布公告</el-button>
          </el-form-item>
        </el-form>
        <el-table v-loading="noticeLoading" :data="noticeRows" stripe>
          <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
          <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
          <el-table-column prop="create_time" label="时间" width="180" />
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <el-button type="primary" @click="openNoticeDialog(row)">编辑</el-button>
              <el-button link type="danger" @click="removeNotice(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-show="activeTab === 'stats'" class="panel" v-loading="statLoading">
        <div class="panel-head-row">
          <div>
            <h2 class="panel-title">数据统计</h2>
            <p class="panel-subtitle">以下数据均通过统计接口从数据库实时汇总。</p>
          </div>
          <div class="stats-actions">
            <el-button @click="refreshStats">刷新数据</el-button>
            <el-button type="primary" @click="exportVisible = true">导出全站记录</el-button>
          </div>
        </div>
        <div class="stat-card-grid">
          <div v-for="card in statCards" :key="card.label" class="stat-card" :class="`stat-card--${card.tone}`">
            <div class="stat-label">{{ card.label }}</div>
            <div class="stat-value">{{ card.value.toLocaleString() }}<span>{{ card.suffix }}</span></div>
          </div>
        </div>
        <el-row :gutter="16" class="stat-chart-row">
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="chart-card">
              <template #header>活动类型分布</template>
              <el-empty v-if="!typeStatRows.length" description="暂无活动分类统计" :image-size="90" />
              <div v-show="typeStatRows.length" ref="chartTypeRef" class="chart-box" />
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="12">
            <el-card shadow="never" class="chart-card">
              <template #header>学院志愿时长</template>
              <el-empty v-if="!collegeStatRows.length" description="暂无已确认志愿时长" :image-size="90" />
              <div v-show="collegeStatRows.length" ref="chartCollegeRef" class="chart-box" />
            </el-card>
          </el-col>
          <el-col :xs="24">
            <el-card shadow="never" class="chart-card monthly-card">
              <template #header>月度服务时长趋势</template>
              <el-empty v-if="!monthlyStatRows.length" description="暂无月度时长数据" :image-size="90" />
              <div v-show="monthlyStatRows.length" ref="chartMonthlyRef" class="chart-box chart-box--wide" />
            </el-card>
          </el-col>
        </el-row>
      </div>

      <div v-show="activeTab === 'settings'" class="panel">
        <h2 class="panel-title">系统设置</h2>
        <el-form label-width="120px" style="max-width: 520px">
          <el-form-item label="平台名称">
            <el-input :model-value="'高校志愿者服务平台'" disabled />
          </el-form-item>
          <el-form-item label="报名审核">
            <el-switch :model-value="true" disabled active-text="默认需负责人审核" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary">保存（占位）</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div v-show="activeTab === 'roles'" class="panel">
        <h2 class="panel-title">权限管理</h2>
        <el-alert
          title="建议与后端 RBAC 一致：学生 / 负责人 / 管理员三类角色与菜单权限配置。"
          type="info"
          show-icon
          :closable="false"
        />
        <el-table :data="[{ role: 'student', desc: '浏览活动、报名、签到、评价' }, { role: 'organizer', desc: '发布活动、审核报名、确认时长' }, { role: 'admin', desc: '全站用户与内容管理' }]" style="margin-top: 16px">
          <el-table-column prop="role" label="角色" width="140" />
          <el-table-column prop="desc" label="说明" />
        </el-table>
      </div>
    </main>
    <el-dialog
      v-model="typeDialogVisible"
      :title="typeDialogMode === 'edit' ? '编辑活动分类' : '新增活动分类'"
      width="420px"
      @closed="closeTypeDialog"
    >
      <el-form label-width="90px" @submit.prevent>
        <el-form-item label="分类名称" required>
          <el-input
            v-model="typeForm.type_name"
            maxlength="64"
            show-word-limit
            placeholder="请输入活动分类名称"
            @keyup.enter="saveActivityType"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="typeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="typeSaving" @click="saveActivityType">保存</el-button>
      </template>
    </el-dialog>
    <el-dialog
      v-model="noticeDialogVisible"
      title="编辑公告"
      width="520px"
      @closed="closeNoticeDialog"
    >
      <el-form label-width="80px" @submit.prevent>
        <el-form-item label="标题" required>
          <el-input
            v-model="noticeEditForm.title"
            maxlength="100"
            show-word-limit
            placeholder="请输入公告标题"
            @keyup.enter="saveNoticeEdit"
          />
        </el-form-item>
        <el-form-item label="内容">
          <el-input
            v-model="noticeEditForm.content"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="请输入公告内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="noticeSaving" @click="saveNoticeEdit">保存修改</el-button>
      </template>
    </el-dialog>
    <ExportRecordDialog v-model:visible="exportVisible" role="admin" />
  </div>
</template>

<style scoped>
.admin{display:flex;min-height:calc(100vh - 72px);background:transparent}.aside{width:232px;flex-shrink:0;margin:20px 0 20px 20px;padding:18px 0;border:1px solid rgba(255,255,255,.74);border-radius:30px;background:rgba(255,255,255,.82);box-shadow:0 22px 42px rgba(15,23,42,.08);backdrop-filter:blur(12px)}.brand{font-weight:900;padding:0 22px 18px;font-size:20px;color:#183153;border-bottom:1px solid rgba(226,232,240,.8);margin-bottom:10px}.menu{border-right:none;background:transparent}.menu :deep(.el-menu-item){margin:4px 12px;border-radius:999px;font-weight:700}.menu :deep(.el-menu-item.is-active){background:#dbeafe;color:#2563eb}.main{flex:1;padding:20px 24px 48px;overflow:auto}.panel{padding:26px;border:1px solid rgba(255,255,255,.74);border-radius:34px;background:rgba(255,255,255,.88);box-shadow:0 22px 42px rgba(15,23,42,.08);animation:panel-in .26s ease both}.panel-title{margin:0 0 18px;font-size:24px;font-weight:900;color:#183153}.panel-subtitle{margin:6px 0 0;color:#64748b;font-size:14px}.panel-head-row{display:flex;align-items:center;justify-content:space-between;gap:16px;margin-bottom:16px}.panel-head-row .panel-title{margin:0}.toolbar{margin-bottom:14px}.user-toolbar{display:flex;align-items:center;gap:12px;flex-wrap:wrap}.user-search{width:240px}.role-segmented{--el-segmented-item-selected-color:#fff;--el-segmented-item-selected-bg-color:var(--el-color-primary);--el-segmented-item-selected-disabled-color:#fff}.role-segmented :deep(.el-segmented__item){padding:0 16px}.role-segmented :deep(.el-segmented__item-selected){box-shadow:0 2px 8px rgba(64,158,255,.22)}.status-action:not(.is-link){color:#fff}.status-action:not(.is-link):hover,.status-action:not(.is-link):focus{color:#fff}.user-table{width:100%;border-radius:18px;overflow:hidden}.user-table :deep(.el-table__header-wrapper th){background:#f8fafc;color:#334155;font-weight:800}.user-table :deep(.el-table__cell){padding:12px 0}.account-cell{display:inline-block;max-width:100%;font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,"Liberation Mono",monospace;font-size:13px;line-height:1.35;color:#0f172a;vertical-align:middle;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.chart-box{height:280px;width:100%}.chart-box--wide{height:320px}.stat-card-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px;margin-bottom:18px}.stat-card{position:relative;overflow:hidden;padding:18px;border-radius:22px;background:#f8fafc;border:1px solid rgba(226,232,240,.9)}.stat-card::after{content:"";position:absolute;right:-26px;top:-26px;width:94px;height:94px;border-radius:50%;opacity:.15;background:currentColor}.stat-card--blue{color:#2563eb;background:#eff6ff}.stat-card--green{color:#059669;background:#ecfdf5}.stat-card--orange{color:#ea580c;background:#fff7ed}.stat-card--purple{color:#7c3aed;background:#f5f3ff}.stat-label{font-size:13px;font-weight:800;color:#64748b}.stat-value{margin-top:10px;font-size:30px;line-height:1;font-weight:900;color:#0f172a}.stat-value span{margin-left:4px;font-size:14px;color:#64748b}.stats-actions{display:flex;align-items:center;gap:10px;flex-wrap:wrap}.stat-chart-row{row-gap:16px}.chart-card{height:100%;border-radius:20px}.chart-card :deep(.el-card__header){font-weight:900;color:#183153}.monthly-card{margin-top:16px}.hint{margin-top:12px;color:var(--vp-muted);font-size:13px}.notice-form{margin-bottom:12px}@keyframes panel-in{from{opacity:0;transform:translateY(12px) scale(.985)}to{opacity:1;transform:translateY(0) scale(1)}}@media(max-width:1100px){.stat-card-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:860px){.admin{flex-direction:column}.aside{width:auto;margin:16px}.main{padding:0 16px 36px}.user-search{width:100%}.user-toolbar{align-items:stretch}.stat-card-grid{grid-template-columns:1fr}.stats-actions{width:100%}.stats-actions .el-button{flex:1}}
</style>
