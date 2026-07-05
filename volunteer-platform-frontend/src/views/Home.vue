<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listActivities } from '@/api/activity'
import { listNotices } from '@/api/notice'
import { getHomeOverview } from '@/api/ranking'
import { demoActivities, demoNotices, demoStats, formatActivityRange } from '@/utils/demoData'

const router = useRouter()
const stats = ref({ ...demoStats })
const activities = ref([])
const notices = ref([])
const clapCount = ref(2456)
const wallInput = ref('')
const wallMessages = ref([
  { id: 1, name: '小芒同学', content: '今天参加了环保活动，看到河岸变干净太有成就感了！', likes: 12 },
  { id: 2, name: '阳光志愿者', content: '线上支教让我收获了孩子们的纯真笑容。', likes: 8 },
  { id: 3, name: '爱心小陈', content: '希望平台越办越好，让志愿精神传遍校园！', likes: 21 },
])
const noticeVisible = ref(false)
const activeNotice = ref(null)
const displayActivities = computed(() => (activities.value.length ? activities.value : demoActivities).slice(0, 6))
const displayNotices = computed(() => (notices.value.length ? notices.value : demoNotices).slice(0, 4))
const statCards = computed(() => [
  { value: compact(stats.value.totalParticipants), label: '活跃志愿者' },
  { value: compact(stats.value.totalActivities), label: '进行中活动' },
  { value: compact(stats.value.totalHours), label: '志愿时数' },
])
/**
 * 函数说明：`compact` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `v` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function compact(v) { const n = Number(v) || 0; return n >= 1000 ? `${(n / 1000).toFixed(1)}k` : `${n}` }
/**
 * 函数说明：`load` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function load() {
  try {
    const o = await getHomeOverview()
    stats.value = { ...stats.value, totalActivities: o?.activityCount ?? o?.totalActivities ?? stats.value.totalActivities, totalParticipants: o?.participantCount ?? o?.totalParticipants ?? stats.value.totalParticipants, totalHours: o?.totalServiceHours ?? o?.totalHours ?? stats.value.totalHours }
  } catch { stats.value = { ...demoStats } }
  try {
    const list = await listActivities({ page: 1, size: 6, sort: 'hot' })
    const records = list?.records || list?.list || list
    activities.value = Array.isArray(records) ? records : demoActivities
  } catch { activities.value = demoActivities }
  try {
    const list = await listNotices({ page: 1, size: 4 })
    const records = list?.records || list?.list || list
    notices.value = Array.isArray(records) ? records : demoNotices
  } catch { notices.value = demoNotices }
}
/**
 * 函数说明：`goActivity` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goActivity(id) { router.push(`/activities/${id}`) }
/**
 * 函数说明：`publishMessage` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function publishMessage() { const content = wallInput.value.trim(); if (!content) return; wallMessages.value.unshift({ id: Date.now(), name: '新的志愿者', content, likes: 0 }); wallInput.value = '' }
/**
 * 函数说明：`openNotice` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `n` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function openNotice(n) { activeNotice.value = n; noticeVisible.value = true }
onMounted(load)
</script>

<template>
  <div class="home-page">
    <section class="hero-section">
      <div class="hero-copy">
        <h1>用热爱点亮<br />每一次奉献</h1>
        <p>全国高校志愿聚合平台，让青春在行动中发光。即刻参与，收获成长与社交影响力。</p>
        <div class="hero-stats"><div v-for="s in statCards" :key="s.label" class="hero-stat"><strong>{{ s.value }}</strong><span>{{ s.label }}</span></div></div>
        <el-button class="hero-action" type="primary" round @click="router.push('/activities')">探索动态活动</el-button>
      </div>
      <div class="hero-card"><div class="quote-mark">“</div><p>赠人玫瑰，手有余香 —— 今天你微笑了吗？</p><div class="interaction-index"><span>😊</span><strong>互动指数 +98%</strong></div></div>
    </section>
    <main class="home-shell">
      <section class="panel">
        <div class="section-head"><div><h2>热门志愿活动 · 等你接力</h2><p>活动数据实时来自平台数据库，点击卡片即可查看详情与报名信息。</p></div><el-button class="profile-action-btn" type="primary" @click="router.push('/activities')">查看全部</el-button></div>
        <div class="activity-grid">
          <article v-for="item in displayActivities" :key="item.id" class="activity-card" @click="goActivity(item.id)">
            <div class="activity-icon">{{ item.type_name?.slice(0, 1) || item.title?.slice(0, 1) || '志' }}</div>
            <div class="activity-body"><div class="activity-top"><h3>{{ item.title }}</h3><el-tag size="small" effect="plain">{{ item.status || '报名中' }}</el-tag></div><p>{{ item.description || item.requirement || '加入这场志愿接力，用行动传递校园温度。' }}</p><div class="tags"><span>{{ item.type_name || item.typeName || '综合志愿' }}</span><span>{{ item.location || '校内外联动' }}</span></div><div class="meta"><span>{{ formatActivityRange(item) }}</span><strong>{{ item.current_number ?? 0 }}/{{ item.recruit_number ?? '-' }} 人</strong></div></div>
          </article>
        </div>
      </section>
      <section class="panel wall-panel">
        <div class="wall-head"><h2>志愿心声 · 互动墙</h2><span>实时互动 传递温暖</span></div>
        <div class="feedback-list"><div v-for="m in wallMessages" :key="m.id" class="feedback-item"><div class="avatar">{{ m.name.slice(0, 1) }}</div><div class="feedback-text"><strong>{{ m.name }}：</strong>{{ m.content }}</div><button type="button" @click="m.likes++"><span>❤</span>{{ m.likes }}</button></div></div>
        <div class="message-form"><el-input v-model="wallInput" size="large" placeholder="写下你的志愿感言或者祝福语，点击发送，瞬间上墙！" @keyup.enter="publishMessage" /><el-button type="primary" round size="large" @click="publishMessage">发布</el-button></div><p class="tip">每一条留言都可以点赞，展现你的热心。</p>
      </section>
      <section class="motivation"><span>志愿能量站 · 击掌接力：</span><button type="button" @click="clapCount++">击掌助力 {{ clapCount }}</button><span>互动值飙升中！</span></section>
      <section v-if="displayNotices.length" class="panel notice-panel">
        <div class="section-head compact"><div><h2>平台公告</h2><p>保留原公告入口，统一升级为轻量卡片风格。</p></div></div>
        <div class="notice-list"><button v-for="n in displayNotices" :key="n.id" type="button" class="notice-item" @click="openNotice(n)"><span>{{ n.title }}</span><small>{{ n.create_time || n.createTime || '最新发布' }}</small></button></div>
      </section>
    </main>
    <el-drawer v-model="noticeVisible" title="公告详情" size="400px"><p v-if="activeNotice" class="notice-time">{{ activeNotice.create_time || activeNotice.createTime }}</p><p class="notice-body">{{ activeNotice?.content || '此处展示公告正文。' }}</p></el-drawer>
  </div>
</template>

<style scoped>
.home-page{min-height:100vh;background:radial-gradient(circle at 20% 0%,rgba(59,130,246,.12),transparent 34%),linear-gradient(145deg,#f6f9fc,#eef2f5)}.hero-section,.home-shell{max-width:1200px;margin:0 auto;padding:0 20px}.hero-section{padding-top:46px;padding-bottom:34px;display:grid;grid-template-columns:1.05fr .95fr;gap:48px;align-items:center}.hero-copy h1{margin:0;font-size:clamp(42px,6vw,70px);line-height:1.08;letter-spacing:-2px;color:#183153;font-weight:900}.hero-copy p{margin:22px 0 0;max-width:540px;color:#475569;font-size:17px;line-height:1.8}.hero-stats{display:flex;flex-wrap:wrap;gap:18px;margin-top:28px}.hero-stat{min-width:120px;padding:14px 18px;text-align:center;border-radius:28px;background:rgba(255,255,255,.7);box-shadow:0 14px 32px rgba(15,23,42,.06)}.hero-stat strong{display:block;color:#2563eb;font-size:28px}.hero-stat span{display:block;margin-top:4px;color:#334155;font-size:14px;font-weight:600}.hero-action{margin-top:24px;padding:18px 28px;border:none;background:linear-gradient(95deg,#3b82f6,#8b5cf6);box-shadow:0 12px 24px rgba(59,130,246,.28);font-weight:700}.hero-card{min-height:230px;border-radius:48px;padding:34px 38px;display:flex;flex-direction:column;justify-content:center;align-items:center;background:rgba(255,255,240,.86);box-shadow:0 28px 48px rgba(15,23,42,.18);animation:float 4s ease-in-out infinite}.quote-mark{height:42px;color:#f59e0b;font-size:76px;font-weight:900;line-height:.8}.hero-card p{margin:14px 0 22px;color:#475569;font-weight:700;text-align:center}.interaction-index{display:flex;align-items:center;gap:12px}.interaction-index span{width:48px;height:48px;display:grid;place-items:center;border-radius:50%;color:#fff;background:#f59e0b;font-size:28px;font-weight:900}.home-shell{padding-bottom:48px}.panel{border-radius:48px;background:rgba(255,255,255,.88);box-shadow:0 22px 42px rgba(15,23,42,.08);border:1px solid rgba(255,255,255,.74);padding:30px}.notice-panel,.wall-panel,.motivation{margin-top:26px}.section-head,.wall-head{display:flex;align-items:flex-start;justify-content:space-between;gap:18px;margin-bottom:22px}.section-head h2,.wall-head h2{margin:0;color:#183153;font-size:24px;font-weight:900}.section-head p{margin:8px 0 0;color:#64748b}.activity-grid,.notice-list{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px}.activity-card{display:flex;gap:16px;padding:20px;border-radius:28px;background:linear-gradient(145deg,#fff,#f8fafc);border:1px solid #eef2ff;cursor:pointer;transition:.2s}.activity-card:hover{transform:translateY(-8px);border-color:#bfdbfe;box-shadow:0 24px 36px rgba(59,130,246,.16)}.activity-icon{width:58px;height:58px;flex:0 0 58px;border-radius:20px;display:grid;place-items:center;color:#fff;background:linear-gradient(135deg,#3b82f6,#8b5cf6);font-weight:900;font-size:22px}.activity-body{min-width:0;flex:1}.activity-top,.meta{display:flex;justify-content:space-between;gap:10px}.activity-top h3{margin:0;color:#1e293b;font-size:18px}.activity-body p{min-height:44px;margin:10px 0 12px;color:#64748b;line-height:1.55;display:-webkit-box;overflow:hidden;-webkit-line-clamp:2;-webkit-box-orient:vertical}.tags{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px}.tags span{padding:5px 12px;border-radius:999px;color:#475569;background:#e2e8f0;font-size:12px;font-weight:700}.meta{color:#64748b;font-size:13px}.meta strong{color:#2563eb;white-space:nowrap}.notice-item{width:100%;border:none;border-radius:20px;padding:16px 18px;display:flex;justify-content:space-between;gap:16px;background:#f8fafc;color:#1e293b;text-align:left;cursor:pointer}.notice-item:hover{background:#eef2ff;transform:translateX(4px)}.notice-item span{font-weight:800}.notice-item small{color:#64748b;white-space:nowrap}.wall-head span{color:#3b82f6;font-weight:800}.feedback-list{display:grid;gap:14px;max-height:300px;overflow-y:auto}.feedback-item{display:flex;align-items:center;gap:14px;padding:16px 18px;border-radius:999px;background:#f1f5f9}.feedback-item:hover{background:#e2e8f0;transform:translateX(6px)}.avatar{width:44px;height:44px;flex:0 0 44px;border-radius:50%;display:grid;place-items:center;color:#fff;background:linear-gradient(135deg,#3b82f6,#6366f1);font-weight:900}.feedback-text{flex:1;color:#334155}.feedback-text strong{color:#1e293b}.feedback-item button{border:none;background:transparent;color:#475569;font-weight:800;cursor:pointer}.feedback-item button span{margin-right:6px;color:#ef4444}.message-form{display:flex;gap:12px;margin-top:22px}.message-form :deep(.el-input__wrapper){border-radius:999px;padding-left:18px}.tip,.notice-time{margin:12px 0 0;color:#64748b;font-size:13px}.motivation{padding:18px 26px;border-radius:999px;display:flex;align-items:center;justify-content:space-between;gap:16px;color:#fff;background:#0f172a;animation:pulse 3s infinite}.motivation button{border:none;border-radius:999px;padding:10px 24px;color:#fff;background:#334155;font-weight:900;cursor:pointer}.notice-body{line-height:1.7;color:var(--vp-text)}@keyframes float{0%,100%{transform:translateY(0)}50%{transform:translateY(-12px)}}@keyframes pulse{0%{box-shadow:0 0 0 0 rgba(59,130,246,.36)}70%{box-shadow:0 0 0 12px rgba(59,130,246,0)}100%{box-shadow:0 0 0 0 rgba(59,130,246,0)}}@media(max-width:900px){.hero-section{grid-template-columns:1fr}.activity-grid,.notice-list{grid-template-columns:1fr}}@media(max-width:640px){.hero-section{padding-top:28px}.panel{border-radius:28px;padding:20px}.section-head,.wall-head,.message-form,.motivation{flex-direction:column;align-items:stretch}.feedback-item{border-radius:24px;align-items:flex-start}.notice-item{flex-direction:column}}
</style>
