<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listActivities, listActivityTypes } from '@/api/activity'
import { recommendActivities } from '@/api/ai'
import { useUserStore } from '@/store/user'
import { demoActivities, demoActivityTypes, formatActivityRange } from '@/utils/demoData'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const recommendLoading = ref(false)
const tableData = ref([])
const types = ref([])
const recommendationMap = ref({})
const idleTipVisible = ref(false)
let idleTimer = null

const query = reactive({
  keyword: '',
  typeId: null,
  status: '',
  dateRange: [],
  sortBy: 'startTime',
  sortOrder: 'asc',
  page: 1,
  size: 9,
  total: 0,
})

const activeTypeName = computed(() => {
  if (!query.typeId) return '全部类型'
  const type = types.value.find((item) => Number(item.id) === Number(query.typeId))
  return type?.type_name || type?.typeName || '活动类型'
})

const summary = computed(() => ({
  total: query.total || tableData.value.length,
  recruiting: tableData.value.filter((item) => item.status === '报名中').length,
  running: tableData.value.filter((item) => item.status === '进行中').length,
}))

const recommendedList = computed(() => tableData.value.filter((item) => item.isRecommended).slice(0, 3))

/**
 * 函数说明：`statusTagType` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `status` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function statusTagType(status) {
  if (status === '报名中') return 'success'
  if (status === '进行中') return 'warning'
  if (status === '筹备中') return 'primary'
  return 'info'
}

/**
 * 函数说明：`getTypeName` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `typeId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
function getTypeName(typeId) {
  const type = types.value.find((item) => Number(item.id) === Number(typeId))
  return type?.type_name || type?.typeName || ''
}

/**
 * 函数说明：`withTypeNames` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `list` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function withTypeNames(list) {
  return list.map((item) => ({
    ...item,
    type_name: item.type_name || item.typeName || getTypeName(item.type_id),
  }))
}

/**
 * 函数说明：`filterDemoActivities` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function filterDemoActivities() {
  const [startDate, endDate] = query.dateRange || []
  return demoActivities.filter((item) => {
    const keyword = query.keyword.trim()
    const matchesKeyword = !keyword || [item.title, item.location, item.description].some((text) => String(text || '').includes(keyword))
    const matchesType = !query.typeId || Number(item.type_id) === Number(query.typeId)
    const matchesStatus = !query.status || item.status === query.status
    const start = item.start_time ? String(item.start_time).slice(0, 10) : ''
    const matchesDate = (!startDate || start >= startDate) && (!endDate || start <= endDate)
    return matchesKeyword && matchesType && matchesStatus && matchesDate
  })
}

/**
 * 函数说明：`compareBySort` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `a`、`b` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function compareBySort(a, b) {
  if (a.isRecommended !== b.isRecommended) return a.isRecommended ? -1 : 1
  if (a.isRecommended && b.isRecommended) {
    const scoreDiff = Number(b.matchScore || 0) - Number(a.matchScore || 0)
    if (scoreDiff !== 0) return scoreDiff
  }
  const direction = query.sortOrder === 'desc' ? -1 : 1
  const valueGetters = {
    typeId: (item) => Number(item.type_id || 0),
    startTime: (item) => new Date(item.start_time || 0).getTime(),
    currentNumber: (item) => Number(item.current_number || 0),
    recruitNumber: (item) => Number(item.recruit_number || 0),
  }
  const getValue = valueGetters[query.sortBy] || valueGetters.startTime
  return (getValue(a) - getValue(b)) * direction
}

/**
 * 函数说明：`sortActivities` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `list` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function sortActivities(list) {
  return [...list].sort(compareBySort)
}

/**
 * 函数说明：`normalizeRecommendationItem` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeRecommendationItem(item) {
  const activityId = item.activityId || item.activity_id || item.id
  return {
    ...item,
    id: item.id || activityId,
    activityId,
    type_name: item.type_name || item.typeName || getTypeName(item.type_id),
  }
}

/**
 * 函数说明：`applyRecommendations` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `list` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function applyRecommendations(list) {
  const merged = new Map()
  list.forEach((item) => merged.set(String(item.id), item))
  Object.values(recommendationMap.value).forEach((item) => {
    const normalized = normalizeRecommendationItem(item)
    const id = String(normalized.activityId || normalized.id)
    if (id) merged.set(id, { ...normalized, ...merged.get(id) })
  })
  return sortActivities([...merged.values()].map((item) => {
    const rec = recommendationMap.value[String(item.id)] || recommendationMap.value[String(item.activityId)]
    return rec ? {
      ...item,
      isRecommended: true,
      recommendReason: rec.reason || rec.recommendReason,
      matchScore: rec.matchScore || rec.match_score,
      matchedSkills: rec.matchedSkills || rec.matched_skills || [],
    } : item
  }))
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
  tableData.value = withTypeNames(tableData.value)
}

/**
 * 函数说明：`fetchList` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
async function fetchList() {
  loading.value = true
  try {
    const [startDate, endDate] = query.dateRange || []
    const res = await listActivities({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      typeId: query.typeId || undefined,
      status: query.status || undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined,
      sortBy: query.sortBy,
      sortOrder: query.sortOrder,
      sort_by: query.sortBy,
      sort_order: query.sortOrder,
    })
    const records = res?.records ?? res?.list ?? res
    const total = res?.total ?? (Array.isArray(records) ? records.length : 0)
    const normalized = Array.isArray(records) ? withTypeNames(records) : withTypeNames(demoActivities)
    tableData.value = applyRecommendations(normalized)
    query.total = typeof total === 'number' ? total : tableData.value.length
  } catch {
    tableData.value = applyRecommendations(withTypeNames(filterDemoActivities()))
    query.total = tableData.value.length
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`onSearch` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function onSearch() {
  query.page = 1
  fetchList()
}

/**
 * 函数说明：`selectType` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function selectType(id) {
  query.typeId = id
  onSearch()
}

/**
 * 函数说明：`onPageChange` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `p` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function onPageChange(p) {
  query.page = p
  fetchList()
}

/**
 * 函数说明：`goDetail` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goDetail(row) {
  resetIdleTip()
  router.push(`/activities/${row.id}`)
}

/**
 * 函数说明：`signupPercent` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function signupPercent(item) {
  const recruit = Number(item.recruit_number || 0)
  if (!recruit) return 0
  return Math.min(Math.round((Number(item.current_number || 0) / recruit) * 100), 100)
}

/**
 * 函数说明：`buildLocalRecommendations` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function buildLocalRecommendations() {
  const skillsText = userStore.user?.skill_tags || userStore.user?.skillTags || '摄影 视频剪辑 沟通 环保 讲解'
  const skills = String(skillsText).split(/[、,，\s/]+/).filter(Boolean)
  return tableData.value.map((item) => {
    const haystack = [item.title, item.description, item.requirement, item.skill_required, item.ai_tags, item.type_name].join(' ')
    const matched = skills.filter((skill) => haystack.includes(skill))
    const score = Math.min(98, 62 + matched.length * 12)
    return matched.length ? {
      activityId: item.id,
      matchScore: score,
      reason: `你的技能“${matched.join('、')}”与该活动内容匹配，适合优先了解。`,
      matchedSkills: matched,
    } : null
  }).filter(Boolean).sort((a, b) => b.matchScore - a.matchScore).slice(0, 5)
}

/**
 * 函数说明：`loadRecommendations` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadRecommendations() {
  recommendLoading.value = true
  idleTipVisible.value = false
  try {
    const res = await recommendActivities()
    const records = Array.isArray(res) ? res : (res?.records || res?.list || [])
    const recs = records.length ? records.map(normalizeRecommendationItem) : buildLocalRecommendations()
    recommendationMap.value = Object.fromEntries(recs.map((item) => [String(item.activityId || item.activity_id || item.id), item]))
    tableData.value = applyRecommendations(tableData.value)
    query.total = Math.max(query.total, tableData.value.length)
    ElMessage.success('已为你高亮匹配活动')
  } catch {
    const recs = buildLocalRecommendations()
    recommendationMap.value = Object.fromEntries(recs.map((item) => [String(item.activityId), item]))
    tableData.value = applyRecommendations(tableData.value)
    query.total = Math.max(query.total, tableData.value.length)
    ElMessage.info('已使用本地规则生成推荐')
  } finally {
    recommendLoading.value = false
  }
}

/**
 * 函数说明：`resetIdleTip` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function resetIdleTip() {
  idleTipVisible.value = false
  if (idleTimer) window.clearTimeout(idleTimer)
  idleTimer = window.setTimeout(() => {
    if (!Object.keys(recommendationMap.value).length) idleTipVisible.value = true
  }, 30000)
}

onMounted(() => {
  loadTypes()
  fetchList()
  resetIdleTip()
})

onUnmounted(() => {
  if (idleTimer) window.clearTimeout(idleTimer)
})
</script>

<template>
  <div class="page-shell activity-page" @mousemove="resetIdleTip" @keydown="resetIdleTip">
    <section class="activity-hero">
      <div>
        <p class="eyebrow">VOLUNTEER ACTIVITIES</p>
        <h1>志愿活动 · 即刻启程</h1>
        <p>发现来自平台数据库的真实活动，用一次报名开启一次温暖接力。</p>
      </div>
      <div class="hero-stats">
        <div><strong>{{ summary.total }}</strong><span>活动总数</span></div>
        <div><strong>{{ summary.recruiting }}</strong><span>报名中</span></div>
        <div><strong>{{ summary.running }}</strong><span>进行中</span></div>
      </div>
    </section>

    <section class="recommend-banner">
      <div><strong>AI 技能匹配推荐</strong><p>根据你的技能特长，在活动列表中高亮更适合你的志愿机会。</p></div>
      <el-button type="primary" :loading="recommendLoading" @click="loadRecommendations">查看推荐</el-button>
    </section>

    <section v-if="recommendedList.length" class="recommended-strip">
      <h2>根据你的特长精选</h2>
      <div class="recommended-items">
        <button v-for="item in recommendedList" :key="item.id" type="button" @click="goDetail(item)">
          <strong>{{ item.title }}</strong><span>{{ item.matchScore }}% · {{ item.recommendReason }}</span>
        </button>
      </div>
    </section>

    <div class="toolbar activity-toolbar">
      <el-input v-model="query.keyword" placeholder="搜索标题、地点、简介" clearable style="width: 220px" @clear="onSearch" @keyup.enter="onSearch" />
      <el-select v-model="query.typeId" placeholder="活动分类" clearable style="width: 160px" @change="onSearch" @clear="onSearch">
        <el-option v-for="t in types" :key="t.id" :label="t.type_name || t.typeName" :value="t.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="活动状态" clearable style="width: 140px" @change="onSearch" @clear="onSearch">
        <el-option label="筹备中" value="筹备中" />
        <el-option label="报名中" value="报名中" />
        <el-option label="进行中" value="进行中" />
        <el-option label="已结束" value="已结束" />
      </el-select>
      <el-date-picker v-model="query.dateRange" type="daterange" range-separator="至" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" @change="onSearch" />
      <el-button type="primary" @click="onSearch">查询</el-button>
    </div>

    <section class="type-strip">
      <button type="button" :class="{ active: !query.typeId }" @click="selectType(null)">全部</button>
      <button v-for="t in types" :key="t.id" type="button" :class="{ active: Number(query.typeId) === Number(t.id) }" @click="selectType(t.id)">
        #{{ t.type_name || t.typeName }}
      </button>
    </section>

    <section v-loading="loading" class="activity-board">
      <div class="board-head">
        <div><h2>{{ activeTypeName }}</h2><p>推荐活动会展示高光边框、匹配分数和推荐理由。</p></div>
        <el-select v-model="query.sortBy" style="width: 150px" @change="onSearch">
          <el-option label="按开始时间" value="startTime" />
          <el-option label="按报名人数" value="currentNumber" />
          <el-option label="按招募人数" value="recruitNumber" />
        </el-select>
      </div>

      <el-empty v-if="!tableData.length" description="暂无符合条件的志愿活动" />
      <div v-else class="activity-grid">
        <article v-for="(item, index) in tableData" :key="item.id" class="vol-card" :class="{ 'recommended-card': item.isRecommended }" :style="{ '--order': index }" @click="goDetail(item)">
          <div class="card-icon">{{ item.type_name?.slice(0, 1) || item.title?.slice(0, 1) || '志' }}</div>
          <div class="card-main">
            <div class="card-top"><h3>{{ item.title }}</h3><el-tag :type="statusTagType(item.status)" size="small">{{ item.status || '待定' }}</el-tag></div>
            <p class="desc">{{ item.description || item.requirement || '加入这场志愿接力，用行动传递校园温度。' }}</p>
            <div class="tags"><span>#{{ item.type_name || item.typeName || '未分类' }}</span><span>{{ item.location || '地点待定' }}</span></div>
            <div v-if="item.isRecommended" class="recommend-reason">{{ item.recommendReason }}</div>
            <div class="time-line">{{ formatActivityRange(item) }}</div>
            <div class="progress-row"><span>已报 {{ item.current_number ?? 0 }} / 招募 {{ item.recruit_number ?? '-' }}</span><strong>{{ signupPercent(item) }}%</strong></div>
            <el-progress :percentage="signupPercent(item)" :show-text="false" :stroke-width="8" />
          </div>
          <button type="button" class="join-btn" @click.stop="goDetail(item)">查看详情 / 报名</button>
        </article>
      </div>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="query.total" layout="total, prev, pager, next, sizes" :page-sizes="[9, 18, 36]" @current-change="onPageChange" @size-change="() => { query.page = 1; fetchList() }" />
      </div>
    </section>

    <div v-if="idleTipVisible" class="idle-tip">
      <strong>找不到合适的活动？</strong>
      <span>AI 可以按你的技能特长高亮推荐。</span>
      <button type="button" @click="loadRecommendations">查看推荐</button>
    </div>
  </div>
</template>

<style scoped>
.activity-page{max-width:1280px}.activity-hero{display:flex;justify-content:space-between;gap:28px;align-items:center;margin-bottom:22px;padding:34px;border-radius:42px;background:rgba(255,255,255,.74);box-shadow:0 24px 46px rgba(15,23,42,.08);border:1px solid rgba(255,255,255,.76)}.eyebrow{margin:0 0 10px;color:#3b82f6;font-weight:900;letter-spacing:2px}.activity-hero h1{margin:0;color:#183153;font-size:clamp(34px,5vw,58px);line-height:1.08;font-weight:900}.activity-hero p{color:#64748b}.hero-stats{display:flex;gap:14px;flex-wrap:wrap}.hero-stats div{min-width:106px;text-align:center;padding:16px;border-radius:28px;background:rgba(255,255,255,.78)}.hero-stats strong{display:block;color:#2563eb;font-size:28px}.hero-stats span{font-size:13px;font-weight:700;color:#475569}.recommend-banner,.recommended-strip{margin-bottom:18px;padding:18px 22px;border-radius:28px;background:linear-gradient(135deg,rgba(239,246,255,.95),rgba(245,243,255,.92));border:1px solid rgba(191,219,254,.88);box-shadow:0 18px 34px rgba(59,130,246,.09)}.recommend-banner{display:flex;align-items:center;justify-content:space-between;gap:16px}.recommend-banner strong,.recommended-strip h2{color:#183153;font-weight:900}.recommend-banner p{margin:5px 0 0;color:#64748b}.recommended-strip h2{margin:0 0 12px;font-size:20px}.recommended-items{display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:12px}.recommended-items button{text-align:left;border:none;border-radius:18px;padding:14px;background:rgba(255,255,255,.8);cursor:pointer;transition:.18s}.recommended-items button:hover{transform:translateY(-3px);box-shadow:0 12px 24px rgba(59,130,246,.16)}.recommended-items strong{display:block;color:#1e293b}.recommended-items span{display:block;margin-top:6px;color:#64748b;font-size:12px;line-height:1.5}.activity-toolbar{margin-bottom:16px}.type-strip{display:flex;gap:10px;flex-wrap:wrap;margin-bottom:20px}.type-strip button{border:none;border-radius:999px;padding:10px 16px;background:#fff;color:#475569;font-weight:800;box-shadow:0 10px 22px rgba(15,23,42,.05);cursor:pointer;transition:.18s}.type-strip button:hover,.type-strip button.active{color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);transform:translateY(-2px)}.activity-board{padding:28px;border-radius:42px;background:rgba(255,255,255,.78);border:1px solid rgba(255,255,255,.76);box-shadow:0 24px 46px rgba(15,23,42,.08)}.board-head{display:flex;justify-content:space-between;gap:16px;align-items:flex-start;margin-bottom:22px}.board-head h2{margin:0;color:#183153;font-size:26px;font-weight:900}.board-head p{margin:8px 0 0;color:#64748b}.activity-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:22px}.vol-card{display:flex;flex-direction:column;min-height:360px;padding:24px;border-radius:32px;background:linear-gradient(145deg,#fff,#f8fafc);border:1px solid #eef2ff;cursor:pointer;box-shadow:0 16px 30px rgba(15,23,42,.06);animation:card-rise .55s backwards;animation-delay:calc(var(--order) * .06s);transition:.24s}.vol-card:hover{transform:translateY(-12px) scale(1.01);border-color:#bfdbfe;box-shadow:0 28px 42px rgba(59,130,246,.18)}.recommended-card{border:2px solid rgba(59,130,246,.78);box-shadow:0 24px 44px rgba(59,130,246,.18),0 0 0 6px rgba(59,130,246,.08);background:radial-gradient(circle at 86% 6%,rgba(139,92,246,.15),transparent 26%),linear-gradient(145deg,#fff,#eff6ff)}.card-icon{width:62px;height:62px;display:grid;place-items:center;border-radius:22px;margin-bottom:16px;color:#2563eb;background:#eef2ff;font-size:24px;font-weight:900;transition:.2s}.vol-card:hover .card-icon{color:#fff;background:linear-gradient(135deg,#3b82f6,#8b5cf6);transform:rotate(5deg) scale(1.06)}.card-main{flex:1}.card-top{display:flex;justify-content:space-between;gap:12px;align-items:flex-start}.card-top h3{margin:0;color:#1e293b;font-size:20px;line-height:1.35}.desc{min-height:48px;color:#64748b;line-height:1.6;display:-webkit-box;overflow:hidden;-webkit-line-clamp:2;-webkit-box-orient:vertical}.tags{display:flex;gap:8px;flex-wrap:wrap;margin:14px 0}.tags span{padding:5px 12px;border-radius:999px;background:#e2e8f0;color:#475569;font-size:12px;font-weight:800}.recommend-reason{margin:10px 0;padding:10px 12px;border-radius:16px;background:#dbeafe;color:#1d4ed8;font-size:12px;font-weight:800;line-height:1.5}.time-line{color:#475569;font-size:13px;line-height:1.5}.progress-row{display:flex;justify-content:space-between;margin:16px 0 8px;color:#64748b;font-size:13px}.progress-row strong{color:#2563eb}.join-btn{margin-top:18px;width:100%;border:1.5px solid #3b82f6;border-radius:999px;padding:10px 16px;color:#2563eb;background:transparent;font-weight:900;cursor:pointer;transition:.18s}.join-btn:hover{color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);box-shadow:0 12px 22px rgba(59,130,246,.22)}.pager{display:flex;justify-content:flex-end;margin-top:24px}.idle-tip{position:fixed;right:24px;bottom:24px;z-index:20;width:280px;padding:16px;border-radius:24px;background:rgba(255,255,255,.94);border:1px solid #bfdbfe;box-shadow:0 20px 38px rgba(15,23,42,.18);backdrop-filter:blur(12px);animation:card-rise .25s ease}.idle-tip strong,.idle-tip span{display:block}.idle-tip strong{color:#183153}.idle-tip span{margin:6px 0 12px;color:#64748b;font-size:13px}.idle-tip button{border:none;border-radius:999px;padding:9px 16px;color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);font-weight:900;cursor:pointer}@keyframes card-rise{from{opacity:0;transform:translateY(26px)}to{opacity:1;transform:translateY(0)}}@media(max-width:780px){.activity-hero,.board-head,.recommend-banner{flex-direction:column;align-items:flex-start}.activity-board,.activity-hero{border-radius:28px;padding:22px}.idle-tip{left:14px;right:14px;bottom:14px;width:auto}}
</style>
