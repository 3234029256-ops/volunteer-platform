<script setup>
import { computed, nextTick, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { registerChat } from '@/api/ai'
import { checkRegisterField } from '@/api/user'

const emit = defineEmits(['completed'])

const fieldMeta = [
  { key: 'real_name', label: '姓名', placeholder: '如：张三' },
  { key: 'phone', label: '手机号', placeholder: '11 位手机号' },
  { key: 'college', label: '学院', placeholder: '如：计算机工程学院' },
  { key: 'major', label: '专业 / 班级', placeholder: '如：2023级计算机科学与技术5班' },
  { key: 'username', label: '学号', placeholder: '作为登录账号' },
  { key: 'skill_tags', label: '技能特长', placeholder: '如：摄影、剪辑、Python、急救' },
]

const draftProfile = reactive({
  username: '',
  real_name: '',
  phone: '',
  college: '',
  major: '',
  skill_tags: '',
  register_mode: 'ai_chat',
})
const passwordForm = reactive({ password: '', password2: '' })
const messages = ref([{ role: 'assistant', content: '嗨！我是青芒志愿 AI 助手，会帮你完成注册。先告诉我你的姓名吧。' }])
const currentStep = ref('real_name')
const inputText = ref('')
const loading = ref(false)
const completed = ref(false)
const editingField = ref('')
const listRef = ref(null)
const sessionId = `ai-register-${Date.now()}-${Math.random().toString(16).slice(2)}`

const currentField = computed(() => fieldMeta.find((item) => item.key === currentStep.value) || fieldMeta[0])
const missingFields = computed(() => fieldMeta.filter((item) => !draftProfile[item.key]))
const progressText = computed(() => `${fieldMeta.length - missingFields.value.length}/${fieldMeta.length}`)
const inputPlaceholder = computed(() => {
  if (editingField.value) return `请输入新的${currentField.value.label}`
  if (completed.value) return '如需修改，请输入字段名：姓名 / 手机号 / 学院 / 专业 / 学号 / 技能特长'
  return `${currentField.value.label}：${currentField.value.placeholder}`
})

/**
 * 函数说明：`scrollToBottom` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function scrollToBottom() {
  nextTick(() => {
    if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
  })
}

/**
 * 函数说明：`pushMessage` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `role`、`content` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function pushMessage(role, content) {
  messages.value.push({ role, content })
  scrollToBottom()
}

/**
 * 函数说明：`validateStep` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field`、`value` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function validateStep(field, value) {
  if (!value) return '请先填写当前信息'
  if (field === 'phone' && !/^1\d{10}$/.test(value)) return '请输入正确的 11 位手机号'
  return ''
}

/**
 * 函数说明：`shouldCheckDuplicate` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `field` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function shouldCheckDuplicate(field) {
  return ['real_name', 'phone', 'username'].includes(field)
}

/**
 * 函数说明：`checkDuplicateNow` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field`、`value` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function checkDuplicateNow(field, value) {
  if (!shouldCheckDuplicate(field)) return false
  try {
    const res = await checkRegisterField({ field, value })
    if (res?.exists) {
      const meta = fieldMeta.find((item) => item.key === field)
      draftProfile[field] = ''
      editingField.value = ''
      completed.value = false
      currentStep.value = field
      pushMessage('assistant', `${res.message || `${meta?.label || '该信息'}已存在`}，请重新输入新的${meta?.label || '信息'}。`)
      return true
    }
  } catch {
    return false
  }
  return false
}

/**
 * 函数说明：`fallbackNextStep` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fallbackNextStep() {
  const currentIndex = fieldMeta.findIndex((item) => item.key === currentStep.value)
  const next = fieldMeta.slice(currentIndex + 1).find((item) => !draftProfile[item.key]) || missingFields.value[0]
  if (!next) {
    completed.value = true
    currentStep.value = 'completed'
    return summaryText('信息已经收集完整。')
  }
  currentStep.value = next.key
  return `已记录。接下来请填写${next.label}。`
}

/**
 * 函数说明：`mergeDraft` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `remoteDraft` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function mergeDraft(remoteDraft = {}) {
  Object.keys(draftProfile).forEach((key) => {
    const value = remoteDraft[key] ?? remoteDraft[toCamel(key)]
    if (value !== undefined && value !== null) draftProfile[key] = String(value)
  })
}

/**
 * 函数说明：`toCamel` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `key` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function toCamel(key) {
  return key.replace(/_([a-z])/g, (_, letter) => letter.toUpperCase())
}

/**
 * 函数说明：`findFieldByText` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `text` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function findFieldByText(text) {
  const value = String(text || '').trim()
  const aliases = [
    { key: 'real_name', words: ['姓名', '名字', 'real_name', 'name'] },
    { key: 'phone', words: ['手机号', '手机', '电话', 'phone'] },
    { key: 'college', words: ['学院', '院系', 'college'] },
    { key: 'major', words: ['专业', '班级', '专业班级', 'major'] },
    { key: 'username', words: ['学号', '用户名', '账号', '登录名', 'username'] },
    { key: 'skill_tags', words: ['技能', '特长', '技能特长', 'skill'] },
  ]
  const exact = fieldMeta.find((item) => item.label === value || item.key === value)
  if (exact) return exact.key
  const hit = aliases.find((item) => item.words.some((word) => value.toLowerCase().includes(word.toLowerCase())))
  return hit?.key || ''
}

/**
 * 函数说明：`summaryText` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `prefix` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function summaryText(prefix = '已整理好注册信息。') {
  return `${prefix}\n- 姓名：${draftProfile.real_name || '待填写'}\n- 手机：${draftProfile.phone || '待填写'}\n- 学院：${draftProfile.college || '待填写'}\n- 专业 / 班级：${draftProfile.major || '待填写'}\n- 学号：${draftProfile.username || '待填写'}\n- 技能：${draftProfile.skill_tags || '待填写'}\n如需修改，请继续输入字段名，例如“姓名”“手机号”“学号”；确认无误后在下方设置密码并提交。`
}

/**
 * 函数说明：`startEditField` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function startEditField(field) {
  const meta = fieldMeta.find((item) => item.key === field)
  if (!meta) return false
  editingField.value = field
  currentStep.value = field
  inputText.value = ''
  pushMessage('assistant', `好的，我们来修改${meta.label}。请重新输入新的${meta.label}。`)
  return true
}

/**
 * 函数说明：`saveEditedField` 用于收集输入数据并提交新增或保存操作。
 * 输入：参数 `value` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function saveEditedField(value) {
  const field = editingField.value
  const meta = fieldMeta.find((item) => item.key === field)
  const message = validateStep(field, value)
  if (message) {
    ElMessage.warning(message)
    return
  }
  draftProfile[field] = value
  pushMessage('user', value)
  inputText.value = ''
  loading.value = true
  const duplicated = await checkDuplicateNow(field, value)
  loading.value = false
  if (duplicated) return
  editingField.value = ''
  currentStep.value = 'completed'
  completed.value = true
  pushMessage('assistant', summaryText(`${meta?.label || '信息'}已修改完成。`))
}

/**
 * 函数说明：`handleCompletedInput` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `value` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function handleCompletedInput(value) {
  const field = findFieldByText(value)
  pushMessage('user', value)
  inputText.value = ''
  if (!field) {
    pushMessage('assistant', '我没有识别到要修改的字段。你可以输入：姓名、手机号、学院、专业、学号、技能特长。')
    return
  }
  startEditField(field)
}

/**
 * 函数说明：`send` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function send() {
  const value = inputText.value.trim()
  if (!value) {
    ElMessage.warning('请先填写当前信息')
    return
  }
  if (editingField.value) {
    await saveEditedField(value)
    return
  }
  if (completed.value) {
    handleCompletedInput(value)
    return
  }

  const field = currentStep.value
  const message = validateStep(field, value)
  if (message) {
    ElMessage.warning(message)
    return
  }

  draftProfile[field] = value
  pushMessage('user', value)
  inputText.value = ''
  loading.value = true

  const duplicated = await checkDuplicateNow(field, value)
  if (duplicated) {
    loading.value = false
    return
  }

  try {
    const res = await registerChat({ sessionId, step: field, userMessage: value, draftProfile: { ...draftProfile } })
    mergeDraft(res?.draftProfile)
    if (res?.nextStep && fieldMeta.some((item) => item.key === res.nextStep)) currentStep.value = res.nextStep
    if (res?.completed || !missingFields.value.length) {
      completed.value = true
      currentStep.value = 'completed'
    }
    pushMessage('assistant', res?.assistantMessage || fallbackNextStep())
  } catch {
    pushMessage('assistant', fallbackNextStep())
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`fillChip` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `text` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fillChip(text) {
  inputText.value = text
}

/**
 * 函数说明：`submitProfile` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function submitProfile() {
  const miss = missingFields.value
  if (miss.length) {
    completed.value = false
    currentStep.value = miss[0].key
    ElMessage.warning(`还缺少：${miss.map((item) => item.label).join('、')}`)
    return
  }
  if (!passwordForm.password) {
    ElMessage.warning('请设置登录密码')
    return
  }
  if (passwordForm.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (passwordForm.password !== passwordForm.password2) {
    ElMessage.warning('两次密码不一致')
    return
  }
  emit('completed', { ...draftProfile, password: passwordForm.password })
}

/**
 * 函数说明：`reaskField` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `field`、`reason` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function reaskField(field, reason) {
  const meta = fieldMeta.find((item) => item.key === field)
  if (!meta) return false
  draftProfile[field] = ''
  completed.value = false
  editingField.value = ''
  currentStep.value = field
  inputText.value = ''
  pushMessage('assistant', `${reason}请重新提供新的${meta.label}。`)
  return true
}

/**
 * 函数说明：`handleRegisterError` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `message` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function handleRegisterError(message = '') {
  const text = String(message || '')
  if (text.includes('手机号')) return reaskField('phone', '这个手机号已被注册，')
  if (text.includes('姓名')) return reaskField('real_name', '这个姓名已被注册，')
  if (text.includes('用户名') || text.includes('学号') || text.includes('登录名')) return reaskField('username', '这个学号 / 登录名已被注册，')
  pushMessage('assistant', text || '注册提交失败，请检查信息后再试。')
  return false
}

defineExpose({ handleRegisterError })
</script>

<template>
  <section class="ai-chat-container">
    <div class="chat-header">
      <div class="bot-avatar">AI</div>
      <div>
        <h3>青芒志愿 · AI智能注册助手</h3>
        <p>对话采集资料 · 填写后即时检查重复</p>
      </div>
      <span class="progress-pill">{{ progressText }}</span>
    </div>

    <div ref="listRef" class="chat-messages">
      <div v-for="(msg, index) in messages" :key="index" class="message" :class="msg.role">
        <div class="avatar">{{ msg.role === 'assistant' ? 'AI' : '我' }}</div>
        <div class="bubble">{{ msg.content }}</div>
      </div>
      <div v-if="loading" class="message assistant">
        <div class="avatar">AI</div>
        <div class="bubble typing">正在检查并整理你的信息...</div>
      </div>
    </div>

    <div v-if="!completed" class="quick-chips">
      <button v-for="chip in ['摄影', '视频剪辑', 'Python', '急救证', '沟通表达']" :key="chip" type="button" @click="fillChip(chip)">{{ chip }}</button>
    </div>

    <div class="chat-input-area">
      <el-input v-model="inputText" :placeholder="inputPlaceholder" @keyup.enter="send" />
      <el-button type="primary" :loading="loading" @click="send">发送</el-button>
    </div>

    <div v-if="completed" class="submit-area">
      <div class="password-grid">
        <el-input v-model="passwordForm.password" type="password" show-password placeholder="设置登录密码（至少 6 位）" />
        <el-input v-model="passwordForm.password2" type="password" show-password placeholder="再次确认密码" @keyup.enter="submitProfile" />
      </div>
      <el-button type="primary" size="large" @click="submitProfile">确认提交注册</el-button>
    </div>
  </section>
</template>

<style scoped>
.ai-chat-container{display:flex;flex-direction:column;width:100%;height:100%;min-height:560px;background:rgba(255,255,255,.96);border-radius:28px;overflow:hidden;box-shadow:0 8px 28px rgba(0,0,0,.05)}.chat-header{padding:1.2rem 1.5rem;background:linear-gradient(135deg,#f8fafc,#fff);border-bottom:1px solid #eef2ff;display:flex;align-items:center;gap:12px}.bot-avatar,.avatar{display:grid;place-items:center;flex:0 0 auto;border-radius:50%;font-weight:900}.bot-avatar{width:46px;height:46px;color:#fff;background:linear-gradient(135deg,#3b82f6,#8b5cf6)}.chat-header h3{margin:0;font-weight:900;color:#0f2b3d}.chat-header p{margin:4px 0 0;color:#64748b;font-size:12px}.progress-pill{margin-left:auto;font-size:12px;background:#eef2ff;color:#2563eb;padding:5px 12px;border-radius:40px;font-weight:900}.chat-messages{flex:1;overflow-y:auto;padding:1rem 1.2rem;display:flex;flex-direction:column;gap:12px;background:#fefefe}.message{display:flex;align-items:flex-start;gap:10px;animation:message-pop .25s ease}.message.user{flex-direction:row-reverse}.avatar{width:34px;height:34px;background:#eef2ff;color:#3b82f6;font-size:12px}.message.user .avatar{background:linear-gradient(135deg,#3b82f6,#8b5cf6);color:white}.bubble{max-width:76%;background:white;padding:9px 14px;border-radius:20px;font-size:.86rem;line-height:1.5;color:#1e293b;box-shadow:0 1px 2px rgba(0,0,0,.05);border:1px solid #eef2ff;white-space:pre-wrap}.message.user .bubble{background:#eff6ff;border-top-right-radius:4px}.message.assistant .bubble{background:#f8fafc;border-top-left-radius:4px}.typing{color:#64748b}.chat-input-area{padding:1rem;background:#fff;border-top:1px solid #eef2ff;display:flex;gap:10px}.chat-input-area .el-button{padding:0 18px}.quick-chips{display:flex;flex-wrap:wrap;gap:8px;padding:0 1rem 1rem}.quick-chips button{border:none;background:#f1f5f9;color:#475569;padding:6px 14px;border-radius:30px;font-size:.75rem;font-weight:800;cursor:pointer;transition:.2s}.quick-chips button:hover{background:#e2e8f0;transform:translateY(-1px)}.submit-area{padding:1rem;background:#fff;border-top:1px solid #eef2ff;display:flex;flex-direction:column;gap:10px}.submit-area .el-button{width:100%}.password-grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}@keyframes message-pop{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:translateY(0)}}@media(max-width:560px){.chat-input-area{flex-direction:column}.chat-input-area .el-button{width:100%}.progress-pill{display:none}.bubble{max-width:84%}.password-grid{grid-template-columns:1fr}}
</style>
