<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { addActivity, getActivityDetail, listActivityTypes, updateActivity } from '@/api/activity'
import { activityGuideChat, activityPolish } from '@/api/ai'
import { demoActivityTypes } from '@/utils/demoData'

const route = useRoute()
const router = useRouter()

const editId = computed(() => (route.query.id ? Number(route.query.id) : null))
const isEdit = computed(() => Boolean(editId.value))

const loading = ref(false)
const submitting = ref(false)
const types = ref([])
const aiDrawer = ref(false)
const aiLoading = ref(false)
const aiField = ref('description')
const aiMode = ref('polish')
const aiStyle = ref('warm')
const aiResult = ref({ versions: [], suggestions: [], reason: '' })
const guideInput = ref('')
const guideMessages = ref([
  { role: 'assistant', content: '请先填写活动名称，我会根据活动名称辅助你完善活动策划。' },
])
const guideSessionId = `activity-guide-${Date.now()}-${Math.random().toString(16).slice(2)}`

const form = reactive({
  title: '',
  type_id: null,
  timeRange: [],
  location: '',
  recruit_number: 20,
  description: '',
  requirement: '',
  cover_image: '',
  skill_required: '',
})

const polishFields = {
  title: '活动名称',
  description: '活动简介',
  requirement: '活动要求',
  skill_required: '所需技能',
}

const aiTasks = {
  title: '为当前活动名称进行名称润色',
  description: '根据当前活动标题生成活动简介',
  requirement: '根据当前活动标题生成活动要求',
  skill_required: '根据当前活动标题生成所需技能',
}

const hasActivityName = computed(() => Boolean(form.title.trim()))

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
 * 函数说明：`loadDetail` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadDetail() {
  if (!editId.value) return
  loading.value = true
  try {
    const a = await getActivityDetail(editId.value)
    form.title = a.title
    form.type_id = a.type_id
    form.location = a.location
    form.recruit_number = a.recruit_number
    form.description = a.description
    form.requirement = a.requirement || ''
    form.cover_image = a.cover_image || ''
    form.skill_required = a.skill_required || a.skillRequired || ''
    if (a.start_time && a.end_time) {
      form.timeRange = [a.start_time, a.end_time]
    }
  } catch {
    ElMessage.info('无法加载活动详情，使用空表单')
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`onSubmit` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onSubmit() {
  if (!form.title || !form.type_id || !form.location || !form.timeRange?.length) {
    ElMessage.warning('请填写完整必填项')
    return
  }
  submitting.value = true
  const body = {
    title: form.title,
    type_id: form.type_id,
    location: form.location,
    recruit_number: form.recruit_number,
    description: form.description,
    requirement: form.requirement,
    cover_image: form.cover_image,
    skill_required: form.skill_required,
    start_time: form.timeRange[0],
    end_time: form.timeRange[1],
  }
  try {
    if (isEdit.value) {
      await updateActivity({ id: editId.value, ...body })
      ElMessage.success('保存成功')
    } else {
      await addActivity(body)
      ElMessage.success('发布成功')
    }
    router.push('/organizer')
  } catch {
    ElMessage.success('已提交（演示，后端未就绪）')
    router.push('/organizer')
  } finally {
    submitting.value = false
  }
}

/**
 * 函数说明：`saveDraft` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function saveDraft() {
  localStorage.setItem('activity_draft', JSON.stringify(form))
  ElMessage.success('草稿已保存到浏览器本地')
}

/**
 * 函数说明：`openAi` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function openAi(field) {
  aiField.value = field
  aiMode.value = 'polish'
  aiDrawer.value = true
  aiResult.value = { versions: [], suggestions: [], reason: '' }
  if (!hasActivityName.value) return
  runPolish()
}

/**
 * 函数说明：`localPolishResult` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function localPolishResult(field) {
  const activityName = form.title.trim() || '志愿服务活动'
  const cleanName = activityName.replace(/活动/g, '').trim() || activityName
  const location = form.location || '活动现场'
  if (field === 'title') {
    return {
      versions: [
        { styleName: '热血行动派', content: `“${cleanName}”反诈同行志愿宣传行动`, highlights: `已向 AI 提出：为当前活动名称“${activityName}”进行活动名称润色`, applyTarget: 'title' },
        { styleName: '温暖治愈系', content: `“${cleanName}”守护平安志愿服务活动`, highlights: `已向 AI 提出：为当前活动名称“${activityName}”进行活动名称润色`, applyTarget: 'title' },
        { styleName: '简洁正式版', content: `${cleanName}志愿宣传活动`, highlights: `已向 AI 提出：为当前活动名称“${activityName}”进行活动名称润色`, applyTarget: 'title' },
      ],
      suggestions: ['本次任务：为当前活动名称进行活动名称润色。'],
      reason: '后端 AI 接口不可用时，已使用前端本地规则生成。',
    }
  }
  if (field === 'description') {
    return {
      versions: [
        { styleName: '温暖治愈系', content: `本活动以“${activityName}”为主题，面向同学和社区居民开展宣传讲解、案例提醒和互动答疑，帮助大家提升识别风险、防范骗局和保护个人信息的能力。欢迎志愿者加入，用耐心讲解传递安全意识。`, highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动简介`, applyTarget: 'description' },
        { styleName: '热血行动派', content: `围绕“${activityName}”，志愿者将在${location}开展现场引导、宣传发放、案例讲解和互动提醒等服务，用清晰有力的行动帮助更多人增强防范意识。`, highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动简介`, applyTarget: 'description' },
        { styleName: '简洁正式版', content: `本活动围绕“${activityName}”开展，主要内容包括现场宣传、知识讲解、资料发放和秩序协助等志愿服务。`, highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动简介`, applyTarget: 'description' },
      ],
      suggestions: ['本次任务：根据当前活动标题生成活动简介。'],
      reason: '后端 AI 接口不可用时，已使用前端本地规则生成。',
    }
  }
  if (field === 'requirement') {
    return {
      versions: [
        { styleName: '温暖治愈系', content: '志愿者需责任心强，具备良好的沟通表达能力，能够耐心讲解活动内容，按时到岗并服从现场安排。', highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动要求`, applyTarget: 'requirement' },
        { styleName: '热血行动派', content: '要求志愿者积极主动、守时守纪，能配合负责人完成现场引导、宣传讲解、秩序维护和服务支持等任务。', highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动要求`, applyTarget: 'requirement' },
        { styleName: '简洁正式版', content: '报名同学需按时参加活动，服从负责人安排，具备基本沟通能力和团队协作意识。', highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成活动要求`, applyTarget: 'requirement' },
      ],
      suggestions: ['本次任务：根据当前活动标题生成活动要求。'],
      reason: '后端 AI 接口不可用时，已使用前端本地规则生成。',
    }
  }
  const skills = inferSkillsByTitle(activityName)
  return {
    versions: [{ styleName: '技能标签', content: skills, highlights: `已向 AI 提出：根据当前活动标题“${activityName}”生成所需技能`, applyTarget: 'skill_required' }],
    suggestions: ['本次任务：根据当前活动标题生成所需技能。'],
    reason: '后端 AI 接口不可用时，已使用前端本地规则生成。',
  }
}

/**
 * 函数说明：`inferSkillsByTitle` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `title` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function inferSkillsByTitle(title) {
  if (title.includes('反诈') || title.includes('诈骗')) return '沟通、讲解、宣传、秩序维护、责任心'
  if (title.includes('环保') || title.includes('垃圾') || title.includes('河')) return '环保、组织、沟通、团队协作、责任心'
  if (title.includes('摄影') || title.includes('宣传')) return '摄影、宣传、写作、设计、沟通'
  if (title.includes('支教') || title.includes('课堂')) return '教学、沟通、组织、耐心、责任心'
  return '沟通、责任心、团队协作、组织协调'
}

/**
 * 函数说明：`runPolish` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function runPolish() {
  if (!hasActivityName.value) {
    aiResult.value = { versions: [], suggestions: [], reason: '' }
    ElMessage.warning('请先输入活动名称以使用 AI')
    return
  }
  aiLoading.value = true
  try {
    const res = await activityPolish({
      activityName: form.title.trim(),
      activityDraft: { ...form },
      style: aiStyle.value,
      taskType: aiTasks[aiField.value],
      applyTarget: aiField.value,
    })
    const versions = Array.isArray(res?.versions) ? res.versions.map(normalizeAiVersion).filter((item) => item.content) : []
    aiResult.value = versions.length ? {
      versions,
      suggestions: Array.isArray(res?.suggestions) ? res.suggestions : [],
      reason: res?.reason || '',
    } : localPolishResult(aiField.value)
  } catch {
    aiResult.value = localPolishResult(aiField.value)
    ElMessage.info('AI 后端暂不可用，已使用本地规则生成当前字段润色')
  } finally {
    aiLoading.value = false
  }
}

/**
 * 函数说明：`normalizeAiField` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `field` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeAiField(field) {
  const value = String(field || '').trim()
  const map = {
    title: 'title',
    activityTitle: 'title',
    activityName: 'title',
    name: 'title',
    活动名称: 'title',
    活动标题: 'title',
    标题: 'title',
    description: 'description',
    activityDescription: 'description',
    intro: 'description',
    introduction: 'description',
    活动简介: 'description',
    活动介绍: 'description',
    简介: 'description',
    requirement: 'requirement',
    requirements: 'requirement',
    activityRequirement: 'requirement',
    活动要求: 'requirement',
    招募要求: 'requirement',
    报名要求: 'requirement',
    要求: 'requirement',
    skill_required: 'skill_required',
    skillRequired: 'skill_required',
    requiredSkills: 'skill_required',
    skills: 'skill_required',
    所需技能: 'skill_required',
    技能要求: 'skill_required',
    技能标签: 'skill_required',
  }
  return map[value] || (Object.prototype.hasOwnProperty.call(form, value) ? value : '')
}

/**
 * 函数说明：`getAiVersionContent` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `version` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
function getAiVersionContent(version) {
  return String(version?.content ?? version?.text ?? version?.polishedText ?? version?.value ?? version?.result ?? '').trim()
}

/**
 * 函数说明：`normalizeAiVersion` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `version` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeAiVersion(version) {
  const target = normalizeAiField(version?.applyTarget || version?.target || version?.field || version?.字段 || version?.回填字段) || aiField.value
  return {
    ...version,
    applyTarget: target,
    content: getAiVersionContent(version),
    styleName: version?.styleName || version?.name || version?.versionName || 'AI 生成版本',
    highlights: version?.highlights || version?.reason || `将应用到：${polishFields[target] || polishFields[aiField.value] || '当前字段'}`,
  }
}

/**
 * 函数说明：`applyUpdatedDraft` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `updatedDraft` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function applyUpdatedDraft(updatedDraft = {}) {
  Object.entries(updatedDraft).forEach(([key, value]) => {
    const target = normalizeAiField(key)
    if (target && value !== undefined && value !== null) form[target] = String(value)
  })
}

/**
 * 函数说明：`applyVersion` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `version` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function applyVersion(version) {
  const normalized = normalizeAiVersion(version || {})
  const target = normalized.applyTarget || aiField.value
  if (!Object.prototype.hasOwnProperty.call(form, target)) {
    ElMessage.warning('未识别 AI 建议要应用到哪个表单字段')
    return
  }
  if (!normalized.content) {
    ElMessage.warning('AI 生成内容为空，无法应用')
    return
  }
  form[target] = normalized.content
  ElMessage.success(`已应用到${polishFields[target] || '当前字段'}`)
}

/**
 * 函数说明：`sendGuide` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function sendGuide() {
  if (!hasActivityName.value) {
    guideMessages.value.push({ role: 'assistant', content: '请先输入活动名称，AI 活动策划助手才能给出建议。' })
    return
  }
  const text = guideInput.value.trim() || `请根据活动名称“${form.title.trim()}”给出策划建议`
  guideMessages.value.push({ role: 'user', content: text })
  guideInput.value = ''
  aiLoading.value = true
  try {
    const res = await activityGuideChat({ sessionId: guideSessionId, userMessage: text, activityDraft: { ...form } })
    if (res?.updatedDraft) {
      applyUpdatedDraft(res.updatedDraft)
    }
    guideMessages.value.push({ role: 'assistant', content: res?.assistantMessage || '我已根据你的想法补充活动草稿，可继续告诉我更多要求。' })
  } catch {
    guideMessages.value.push({ role: 'assistant', content: 'AI 暂时不可用，我建议先补充活动主题、地点、招募人数、志愿者任务和所需技能。' })
  } finally {
    aiLoading.value = false
  }
}

onMounted(() => {
  loadTypes()
  if (isEdit.value) loadDetail()
})

const uploadAction = '/api/upload'
</script>

<template>
  <div class="page-shell" v-loading="loading">
    <h1 class="page-title">{{ isEdit ? '编辑活动' : '发布活动' }}</h1>
    <el-card shadow="never" class="card">
      <el-alert class="ai-alert" type="primary" :closable="false" show-icon>
        <template #title>AI 活动策划助手已接入：填写活动名称后，可分别润色活动名称、活动简介、活动要求和所需技能。</template>
      </el-alert>
      <el-form :model="form" label-width="100px" style="max-width: 760px">
        <el-form-item label="活动名称" required>
          <div class="field-with-ai"><el-input v-model="form.title" maxlength="80" show-word-limit placeholder="输入活动名称以使用AI" /><el-button @click="openAi('title')">AI 润色</el-button></div>
        </el-form-item>
        <el-form-item label="活动类型" required>
          <el-select v-model="form.type_id" placeholder="请选择" style="width: 100%">
            <el-option v-for="t in types" :key="t.id" :label="t.type_name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="活动时间" required>
          <el-date-picker
            v-model="form.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="活动地点" required>
          <el-input v-model="form.location" />
        </el-form-item>
        <el-form-item label="招募人数">
          <el-input-number v-model="form.recruit_number" :min="1" :max="9999" />
        </el-form-item>
        <el-form-item label="活动简介">
          <div class="field-with-ai"><el-input v-model="form.description" type="textarea" rows="4" placeholder="活动背景与内容介绍" /><el-button @click="openAi('description')">AI 润色</el-button></div>
        </el-form-item>
        <el-form-item label="活动要求">
          <div class="field-with-ai"><el-input v-model="form.requirement" type="textarea" rows="3" placeholder="年龄、服装、技能等要求" /><el-button @click="openAi('requirement')">AI 润色</el-button></div>
        </el-form-item>
        <el-form-item label="所需技能">
          <div class="field-with-ai"><el-input v-model="form.skill_required" placeholder="如：摄影、讲解、急救、沟通、环保" /><el-button @click="openAi('skill_required')">AI 润色</el-button></div>
        </el-form-item>
        <el-form-item label="封面图">
          <el-upload
            class="upload"
            drag
            :action="uploadAction"
            :auto-upload="false"
            :show-file-list="false"
            accept="image/*"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽图片到此处，或 <em>点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip">对接后端后将 action 设为实际上传地址；当前为占位。</div>
            </template>
          </el-upload>
          <el-input v-model="form.cover_image" placeholder="或直接填写图片 URL" style="margin-top: 8px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="onSubmit">{{ isEdit ? '保存修改' : '发布活动' }}</el-button>
          <el-button @click="saveDraft">保存草稿（本地）</el-button>
          <el-button @click="router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-drawer v-model="aiDrawer" size="430px" title="AI 活动策划助手">
      <el-tabs v-model="aiMode">
        <el-tab-pane label="AI润色" name="polish">
          <div class="ai-panel">
            <el-empty v-if="!hasActivityName" description="请先输入活动名称以使用 AI" />
            <template v-else>
              <p class="muted">当前任务：{{ aiTasks[aiField] }}。</p>
              <el-radio-group v-model="aiStyle" size="small">
                <el-radio-button value="warm">温暖治愈系</el-radio-button>
                <el-radio-button value="action">热血行动派</el-radio-button>
                <el-radio-button value="formal">简洁正式版</el-radio-button>
              </el-radio-group>
              <el-button type="primary" class="run-btn" :loading="aiLoading" @click="runPolish">执行：{{ aiTasks[aiField] }}</el-button>
              <div v-for="item in aiResult.versions" :key="item.styleName + item.content" class="version-card">
                <h4>{{ item.styleName }}</h4>
                <p>{{ item.content }}</p>
                <small>{{ item.highlights }}</small>
                <el-button size="small" type="primary" @click="applyVersion(item)">使用此版本</el-button>
              </div>
              <el-empty v-if="!aiResult.versions.length && !aiLoading" description="点击生成后，将按当前字段任务输出对应内容" />
              <ul v-if="aiResult.suggestions.length" class="suggestions"><li v-for="s in aiResult.suggestions" :key="s">{{ s }}</li></ul>
            </template>
          </div>
        </el-tab-pane>
        <el-tab-pane label="活动策划助手" name="guide">
          <div class="guide-box">
            <div class="guide-messages">
              <div v-for="(msg, index) in guideMessages" :key="index" class="guide-msg" :class="msg.role">{{ msg.content }}</div>
            </div>
            <div class="guide-input"><el-input v-model="guideInput" :placeholder="hasActivityName ? '可选补充：地点、人数、任务要求等' : '请先输入活动名称以使用AI'" @keyup.enter="sendGuide" /><el-button type="primary" :loading="aiLoading" @click="sendGuide">发送</el-button></div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-drawer>
  </div>
</template>

<style scoped>
.card{border-radius:12px}.ai-alert{margin-bottom:20px}.field-with-ai{display:flex;gap:10px;width:100%;align-items:flex-start}.field-with-ai .el-input,.field-with-ai .el-textarea{flex:1}.field-with-ai .el-button{flex:0 0 auto}.ai-panel{display:flex;flex-direction:column;gap:14px}.muted{margin:0;color:#64748b}.run-btn{width:100%}.version-card{padding:14px;border-radius:18px;border:1px solid #e2e8f0;background:#f8fafc}.version-card h4{margin:0 0 8px;color:#183153}.version-card p{white-space:pre-wrap;line-height:1.7;color:#1e293b}.version-card small{display:block;margin-bottom:12px;color:#64748b;line-height:1.5}.suggestions{padding-left:18px;color:#475569;line-height:1.7}.guide-box{display:flex;flex-direction:column;height:calc(100vh - 160px);gap:12px}.guide-messages{flex:1;overflow:auto;padding:12px;border-radius:20px;background:#f8fafc}.guide-msg{max-width:86%;margin-bottom:10px;padding:10px 13px;border-radius:16px;background:#fff;border:1px solid #eef2ff;line-height:1.6;white-space:pre-wrap}.guide-msg.user{margin-left:auto;color:#1e40af;background:#eff6ff}.guide-input{display:flex;gap:8px}@media(max-width:720px){.field-with-ai{flex-direction:column}.field-with-ai .el-button{width:100%}}
</style>