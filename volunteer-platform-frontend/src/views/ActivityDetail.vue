<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getActivityDetail } from '@/api/activity'
import { addSignup, cancelSignup, listSignupsByActivity } from '@/api/signup'
import { useUserStore } from '@/store/user'
import { demoActivities, formatActivityRange } from '@/utils/demoData'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const activity = ref(null)
const feedbackList = ref([
  { id: 1, real_name: '张同学', score: 5, content: '组织有序，很有意义。', create_time: '2026-04-21' },
  { id: 2, real_name: '李同学', score: 4, content: '希望下次能增加饮水补给点。', create_time: '2026-04-22' },
])

const signupStatus = ref(null)
const feedbackScore = ref(5)
const feedbackText = ref('')
const chatDraft = ref('')
const broadcastDraft = ref('')
const studentPeers = ref([])
const selectedPeerId = ref('organizer')
const chatThreads = ref({})
const announcements = ref([])

const fallbackPeers = [
  { id: 's-2023001', name: '王小明', subtitle: '计算机学院 · 2023001' },
  { id: 's-2023002', name: '赵小红', subtitle: '外语学院 · 2023002' },
]

const id = computed(() => Number(route.params.id))

const organizerName = computed(() => {
  const organizer = activity.value?.organizer
  return organizer?.real_name || organizer?.realName || organizer?.username || activity.value?.organizer_name || '暂无负责人信息'
})

const feedbackLocked = computed(() => activity.value?.status === '报名中')
const isStudent = computed(() => userStore.role === 'student')
const canUseChat = computed(() => userStore.isLogin)
const chatPeers = computed(() => {
  if (!userStore.isLogin) return []
  if (isStudent.value) return [{ id: 'organizer', name: organizerName.value, subtitle: '活动发起人' }]
  return studentPeers.value
})
const activePeer = computed(() => chatPeers.value.find((item) => String(item.id) === String(selectedPeerId.value)) || chatPeers.value[0] || null)
const currentThread = computed(() => chatThreads.value[String(selectedPeerId.value)] || [])

const canSignup = computed(() => {
  if (!userStore.isLogin || userStore.role !== 'student') return false
  const a = activity.value
  if (!a) return false
  if (a.status === '已结束') return false
  if ((a.current_number ?? 0) >= (a.recruit_number ?? 0)) return false
  return true
})

/**
 * 函数说明：`timeText` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function timeText() {
  return new Date().toLocaleString().slice(0, 16).replace(',', '')
}

/**
 * 函数说明：`ensureThread` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `peerId`、`peerName` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function ensureThread(peerId, peerName = '') {
  const key = String(peerId)
  if (!chatThreads.value[key]) {
    chatThreads.value[key] = [
      {
        id: `${key}-welcome`,
        sender: 'system',
        content: peerName ? `你可以在这里与${peerName}交流活动细节、纠错或补充说明。` : '你可以在这里交流活动细节、纠错或补充说明。',
        time: timeText(),
      },
    ]
  }
}

/**
 * 函数说明：`normalizeSignupPeer` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeSignupPeer(row) {
  const student = row?.student || {}
  const name = row?.real_name || student.real_name || student.realName || student.username || `学生${row?.student_id || row?.id || ''}`
  const subtitle = [student.college || row?.college, student.major || row?.major, row?.student_id || row?.student_no]
    .filter(Boolean)
    .join(' · ')
  return { id: String(row?.student_id || student.id || row?.id), name, subtitle: subtitle || '已报名学生' }
}

/**
 * 函数说明：`loadChatPeers` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadChatPeers() {
  if (!userStore.isLogin) {
    selectedPeerId.value = 'organizer'
    ensureThread('organizer', organizerName.value)
    return
  }
  if (isStudent.value) {
    selectedPeerId.value = 'organizer'
    ensureThread('organizer', organizerName.value)
    return
  }

  try {
    const data = await listSignupsByActivity(id.value)
    const list = data?.records ?? data?.list ?? data ?? []
    const peers = Array.isArray(list) ? list.map(normalizeSignupPeer).filter((item) => item.id && item.name) : []
    studentPeers.value = peers.length ? peers : fallbackPeers
  } catch {
    studentPeers.value = fallbackPeers
  }
  studentPeers.value.forEach((peer) => ensureThread(peer.id, peer.name))
  selectedPeerId.value = studentPeers.value[0]?.id || 'broadcast'
}

/**
 * 函数说明：`selectPeer` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `index` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function selectPeer(index) {
  const peer = chatPeers.value[index]
  if (!peer) return
  selectedPeerId.value = String(peer.id)
  ensureThread(peer.id, peer.name)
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
    activity.value = await getActivityDetail(id.value)
  } catch {
    activity.value = demoActivities.find((x) => x.id === id.value) || demoActivities[0]
  } finally {
    loading.value = false
  }
  await loadChatPeers()
}

/**
 * 函数说明：`goLogin` 用于处理登录态、令牌或用户认证相关逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

/**
 * 函数说明：`onSignup` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onSignup() {
  if (!userStore.isLogin) {
    goLogin()
    return
  }
  try {
    await addSignup({ activity_id: id.value })
    ElMessage.success('报名成功')
    signupStatus.value = 'pending'
  } catch {
    ElMessage.info('后端未就绪时仅演示流程')
    signupStatus.value = 'pending'
  }
}

/**
 * 函数说明：`onCancel` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCancel() {
  try {
    await ElMessageBox.confirm('确定取消该活动的报名吗？', '提示', { type: 'warning' })
    await cancelSignup({ activity_id: id.value })
    ElMessage.success('已取消报名')
    signupStatus.value = null
  } catch {
    /* cancel */
  }
}

/**
 * 函数说明：`submitFeedback` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function submitFeedback() {
  if (feedbackLocked.value) {
    ElMessage.info('活动报名中，评价暂不可用')
    return
  }
  if (!feedbackText.value.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }
  feedbackList.value.unshift({
    id: Date.now(),
    real_name: userStore.displayName,
    score: feedbackScore.value,
    content: feedbackText.value,
    create_time: new Date().toISOString().slice(0, 10),
  })
  feedbackText.value = ''
  ElMessage.success('评价已提交（演示）')
}

/**
 * 函数说明：`pushMessage` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `peerId`、`message` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function pushMessage(peerId, message) {
  const peer = activePeer.value || { id: peerId, name: '对方' }
  ensureThread(peer.id, peer.name)
  chatThreads.value[String(peerId)].push(message)
}

/**
 * 函数说明：`sendChatMessage` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function sendChatMessage() {
  if (!canUseChat.value) {
    goLogin()
    return
  }
  const text = chatDraft.value.trim()
  if (!text) {
    ElMessage.warning('请输入聊天内容')
    return
  }
  const peer = activePeer.value
  if (!peer) {
    ElMessage.warning('暂无可聊天对象')
    return
  }
  pushMessage(peer.id, { id: Date.now(), sender: 'me', content: text, time: timeText() })
  if (isStudent.value) {
    pushMessage(peer.id, { id: `${Date.now()}-reply`, sender: 'peer', content: '已收到，我会核实并尽快回复。', time: timeText() })
  }
  chatDraft.value = ''
  ElMessage.success('消息已发送（演示）')
}

/**
 * 函数说明：`sendAnnouncement` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function sendAnnouncement() {
  if (!canUseChat.value) {
    goLogin()
    return
  }
  const text = broadcastDraft.value.trim()
  if (!text) {
    ElMessage.warning('请输入公告内容')
    return
  }
  const notice = { id: Date.now(), content: text, time: timeText() }
  announcements.value.unshift(notice)
  studentPeers.value.forEach((peer) => {
    ensureThread(peer.id, peer.name)
    chatThreads.value[String(peer.id)].push({ id: `${notice.id}-${peer.id}`, sender: 'system', content: `公告：${text}`, time: notice.time })
  })
  broadcastDraft.value = ''
  ElMessage.success('公告已群发（演示）')
}

onMounted(load)
</script>

<template>
  <div class="page-shell detail" v-loading="loading">
    <template v-if="activity">
      <el-page-header @back="router.push('/activities')">
        <template #content>
          <span class="page-title" style="margin: 0">{{ activity.title }}</span>
        </template>
      </el-page-header>

      <el-row :gutter="20" style="margin-top: 16px">
        <el-col :xs="24" :md="10">
          <div class="cover" :style="activity.cover_image ? { backgroundImage: `url(${activity.cover_image})` } : {}">
            <span v-if="!activity.cover_image" class="cover-placeholder">活动封面</span>
          </div>
        </el-col>
        <el-col :xs="24" :md="14">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="时间">{{ formatActivityRange(activity) }}</el-descriptions-item>
            <el-descriptions-item label="地点">{{ activity.location }}</el-descriptions-item>
            <el-descriptions-item label="招募/已报">
              {{ activity.current_number ?? 0 }} / {{ activity.recruit_number }}
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag size="small">{{ activity.status }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="负责人">{{ organizerName }}</el-descriptions-item>
          </el-descriptions>

          <div class="actions">
            <template v-if="!userStore.isLogin">
              <el-alert title="登录后可报名参与活动" type="info" show-icon :closable="false" />
              <el-button type="primary" @click="goLogin">去登录</el-button>
            </template>
            <template v-else-if="userStore.role === 'student'">
              <el-button v-if="canSignup && !signupStatus" type="primary" @click="onSignup">报名参加</el-button>
              <el-button v-else-if="signupStatus" type="warning" plain @click="onCancel">取消报名</el-button>
              <el-button v-else disabled>不可报名</el-button>
            </template>
            <template v-else>
              <el-text type="info">负责人/管理员请从工作台管理活动</el-text>
            </template>
          </div>
        </el-col>
      </el-row>

      <el-row :gutter="20" class="detail-grid">
        <el-col :xs="24" :lg="16">
          <el-card shadow="never" class="block">
            <template #header>活动说明</template>
            <p class="paragraph">{{ activity.description || '（暂无详细说明，后端返回 description 后展示。）' }}</p>
          </el-card>

          <el-card shadow="never" class="block">
            <template #header>注意事项</template>
            <p class="paragraph">请按时到场，穿着得体；若有特殊情况请提前联系负责人。</p>
          </el-card>

          <el-card shadow="never" class="block feedback-card" :class="{ locked: feedbackLocked }">
            <template #header>活动评价</template>
            <template v-if="feedbackLocked">
              <el-empty description="活动报名中，评价暂不可用" :image-size="84" />
              <div class="fb-form fb-form-disabled">
                <el-rate v-model="feedbackScore" disabled />
                <el-input v-model="feedbackText" type="textarea" rows="3" placeholder="活动报名中无法提交评价" disabled />
                <el-button type="primary" disabled>提交评价</el-button>
              </div>
            </template>
            <template v-else>
              <div v-if="userStore.role === 'student'" class="fb-form">
                <el-rate v-model="feedbackScore" />
                <el-input v-model="feedbackText" type="textarea" rows="3" placeholder="分享你的感受与建议" />
                <el-button type="primary" @click="submitFeedback">提交评价</el-button>
              </div>
              <el-divider />
              <div v-for="f in feedbackList" :key="f.id" class="fb-item">
                <div class="fb-head">
                  <strong>{{ f.real_name }}</strong>
                  <el-rate :model-value="f.score" disabled show-score />
                  <span class="muted">{{ f.create_time }}</span>
                </div>
                <p>{{ f.content }}</p>
              </div>
            </template>
          </el-card>
        </el-col>

        <el-col :xs="24" :lg="8">
          <el-card shadow="never" class="block chat-sidebar">
            <template #header>
              <div class="chat-header">
                <span>活动聊天框</span>
                <el-tag size="small" type="success">{{ isStudent ? '学生私聊' : '负责人沟通' }}</el-tag>
              </div>
            </template>
            <template v-if="!canUseChat">
              <el-empty description="登录后可使用聊天功能" :image-size="84">
                <el-button type="primary" @click="goLogin">去登录</el-button>
              </el-empty>
            </template>
            <template v-else>
              <p class="chat-tip">{{ isStudent ? '学生仅可与活动发起人聊天，用于咨询、纠错和补充说明。' : '负责人可滑动卡片选择学生回复，也可群发活动公告。' }}</p>
              <div v-if="isStudent" class="peer-card single">
                <strong>{{ organizerName }}</strong>
                <span>活动发起人</span>
              </div>
              <el-carousel v-else-if="chatPeers.length" height="120px" indicator-position="outside" @change="selectPeer">
                <el-carousel-item v-for="(peer, index) in chatPeers" :key="peer.id">
                  <div class="peer-card" :class="{ active: String(peer.id) === String(selectedPeerId) }" @click="selectPeer(index)">
                    <strong>{{ peer.name }}</strong>
                    <span>{{ peer.subtitle }}</span>
                  </div>
                </el-carousel-item>
              </el-carousel>
              <el-empty v-else description="暂无可回复的学生" :image-size="70" />

              <div class="chat-thread">
                <div v-for="msg in currentThread" :key="msg.id" class="msg" :class="msg.sender">
                  <small>{{ msg.sender === 'me' ? '我' : msg.sender === 'system' ? '系统' : activePeer?.name }} · {{ msg.time }}</small>
                  <p>{{ msg.content }}</p>
                </div>
              </div>
              <div class="chat-input">
                <el-input v-model="chatDraft" type="textarea" :rows="3" :placeholder="isStudent ? '输入问题、纠错内容或补充信息' : activePeer ? `回复 ${activePeer.name}` : '请选择学生后再回复'" />
                <el-button type="primary" :disabled="!activePeer" @click="sendChatMessage">{{ isStudent ? '发送给发起人' : '发送回复' }}</el-button>
              </div>
              <template v-if="!isStudent">
                <el-divider>群发公告</el-divider>
                <div class="chat-input">
                  <el-input v-model="broadcastDraft" type="textarea" :rows="3" placeholder="输入需要发送给全部学生的公告" />
                  <el-button type="success" :disabled="!chatPeers.length" @click="sendAnnouncement">群发公告</el-button>
                </div>
                <div v-for="n in announcements" :key="n.id" class="notice-item">
                  <strong>公告</strong><span>{{ n.time }}</span>
                  <p>{{ n.content }}</p>
                </div>
              </template>
            </template>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<style scoped>
.detail {
  padding-bottom: 40px;
}

.cover {
  border-radius: 12px;
  min-height: 220px;
  background: linear-gradient(145deg, #ccfbf1, #5eead4);
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  justify-content: center;
}

.cover-placeholder {
  color: rgba(255, 255, 255, 0.9);
  font-weight: 600;
}

.actions {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
}

.block {
  margin-top: 16px;
  border-radius: 12px;
}

.paragraph {
  margin: 0;
  line-height: 1.8;
  color: var(--vp-text);
}

.fb-form {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
  max-width: 520px;
}

.fb-item {
  padding: 12px 0;
  border-bottom: 1px solid #f1f5f9;
}

.fb-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.muted {
  color: var(--vp-muted);
  font-size: 13px;
}

.fb-form-disabled {
  opacity: 0.72;
  filter: grayscale(0.25);
}

.feedback-card.locked {
  background: linear-gradient(180deg, #f8fafc, #f1f5f9);
  border-color: #e2e8f0;
  color: #94a3b8;
}

.chat-sidebar {
  position: sticky;
  top: 88px;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.chat-tip {
  margin: 0 0 12px;
  color: var(--vp-muted);
  font-size: 13px;
  line-height: 1.7;
}

.peer-card {
  height: 88px;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 14px;
  background: #fff;
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.06);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
}

.peer-card.active,
.peer-card:hover {
  border-color: #7dd3fc;
  box-shadow: 0 14px 28px rgba(14, 165, 233, 0.12);
}

.peer-card.single {
  height: auto;
  margin-bottom: 12px;
  cursor: default;
}

.peer-card strong {
  color: #0f172a;
}

.peer-card span {
  font-size: 12px;
  color: #64748b;
}

.chat-thread {
  min-height: 220px;
  max-height: 320px;
  overflow: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 10px 2px;
}

.msg {
  display: flex;
  flex-direction: column;
  gap: 4px;
  align-items: flex-start;
}

.msg.me {
  align-items: flex-end;
}

.msg small {
  font-size: 12px;
  color: #94a3b8;
}

.msg p {
  max-width: 92%;
  margin: 0;
  padding: 10px 12px;
  border-radius: 14px;
  background: #eff6ff;
  color: #0f172a;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.msg.me p {
  background: linear-gradient(145deg, #0ea5e9, #14b8a6);
  color: #fff;
}

.msg.system p {
  background: #f8fafc;
  color: #64748b;
  border: 1px dashed #cbd5e1;
}

.chat-input {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  margin-top: 10px;
  border: 1px solid #dbeafe;
  background: #f8fbff;
  border-radius: 14px;
  padding: 10px 12px;
}

.notice-item span {
  float: right;
  color: #94a3b8;
  font-size: 12px;
}

.notice-item p {
  margin: 8px 0 0;
  line-height: 1.6;
}

@media (max-width: 991px) {
  .chat-sidebar {
    position: static;
  }
}
</style>
