<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { login, registerAi } from '@/api/user'
import AIAssistantRegister from '@/components/AIAssistantRegister.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const form = reactive({ username: '', password: '', role: 'student' })
const loading = ref(false)
const registerLoading = ref(false)
const initialRegister = route.path === '/register'
const chatMode = ref(false)
const contentMode = ref('login')
const aiRegisterRef = ref(null)

/**
 * 函数说明：`onSubmit` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onSubmit() {
  if (!form.username || !form.password) { ElMessage.warning('请输入用户名和密码'); return }
  loading.value = true
  try {
    const data = await login({ username: form.username, password: form.password, role: form.role })
    const token = data?.token || data?.accessToken
    const user = data?.user || data
    if (token && user) userStore.setAuth({ token, user })
    else { ElMessage.error('登录响应格式异常，请检查后端返回'); return }
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/'
    router.replace(typeof redirect === 'string' ? redirect : '/')
  } catch {
  } finally { loading.value = false }
}

/**
 * 函数说明：`demoLogin` 用于处理登录态、令牌或用户认证相关逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function demoLogin() {
  const roles = {
    student: { role: 'student', username: 'demo_student', real_name: '演示学生', college: '计算机学院', skill_tags: '摄影、视频剪辑、沟通表达' },
    organizer: { role: 'organizer', username: 'demo_org', real_name: '演示负责人', college: '团委' },
    admin: { role: 'admin', username: 'demo_admin', real_name: '演示管理员', college: '信息中心' },
  }
  userStore.setAuth({ token: 'demo-token', user: roles[form.role] })
  ElMessage.success('已使用演示账号登录（本地）')
  const red = route.query.redirect
  router.replace(typeof red === 'string' ? red : '/')
}

/**
 * 函数说明：`goRegister` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goRegister() {
  contentMode.value = 'register'
  nextTick(() => {
    chatMode.value = true
  })
}

/**
 * 函数说明：`goLogin` 用于处理登录态、令牌或用户认证相关逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goLogin() {
  chatMode.value = false
  window.setTimeout(() => {
    contentMode.value = 'login'
  }, 260)
}

/**
 * 函数说明：`goHome` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goHome() {
  router.push('/')
}

/**
 * 函数说明：`onAiCompleted` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `profile` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onAiCompleted(profile) {
  if (!profile.username || !profile.real_name || !profile.phone || !profile.password || !profile.skill_tags) {
    ElMessage.warning('注册信息还不完整')
    return
  }
  registerLoading.value = true
  try {
    await registerAi({ ...profile, role: 'student', register_mode: 'ai_chat' })
    ElMessage.success('注册成功，请登录')
    goLogin()
  } catch (err) {
    const message = err?.message || '注册提交失败，请稍后重试'
    aiRegisterRef.value?.handleRegisterError?.(message)
  } finally {
    registerLoading.value = false
  }
}

onMounted(() => {
  if (initialRegister) {
    contentMode.value = 'register'
    window.setTimeout(() => {
      chatMode.value = true
    }, 120)
  }
})
</script>

<template>
  <div class="auth-page">
    <button class="home-exit" type="button" @click="goHome">退出至首页</button>
    <div class="container">
      <div class="form-box" :class="{ 'chat-mode': chatMode }" v-loading="registerLoading">
        <div v-show="contentMode === 'login'" class="login-box">
          <h1>登录</h1>
          <p class="sub">高校志愿者服务平台</p>
          <el-form :model="form" label-position="top" class="form" @submit.prevent>
            <el-form-item label="身份">
              <el-radio-group v-model="form.role">
                <el-radio-button value="student">学生</el-radio-button>
                <el-radio-button value="organizer">负责人</el-radio-button>
                <el-radio-button value="admin">管理员</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="用户名"><el-input v-model="form.username" placeholder="学号 / 工号 / 账号" clearable /></el-form-item>
            <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password placeholder="请输入密码" @keyup.enter="onSubmit" /></el-form-item>
            <el-button type="primary" class="btn-block" :loading="loading" @click="onSubmit">登录</el-button>
            <el-button class="btn-block" plain @click="demoLogin">演示登录（无后端）</el-button>
          </el-form>
        </div>
        <AIAssistantRegister ref="aiRegisterRef" v-show="contentMode === 'register'" class="ai-register-panel" @completed="onAiCompleted" />
      </div>

      <div class="con-box left">
        <h2>欢迎来到<span>青芒志愿</span></h2>
        <p>汇聚高校热忱 · 点亮志愿微光</p>
        <div class="deco-icon">志</div>
        <p>已有账号？</p>
        <button type="button" @click="goLogin">去登录</button>
      </div>
      <div class="con-box right">
        <h2>开启你的<span>志愿旅程</span></h2>
        <p>记录服务时长 · 参与公益活动 · 结识伙伴</p>
        <div class="deco-icon">AI</div>
        <p>没有账号？</p>
        <button type="button" @click="goRegister">去注册</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page{min-height:100vh;width:100%;display:flex;justify-content:center;align-items:center;padding:24px;background:radial-gradient(circle at 12% 4%,rgba(59,130,246,.12),transparent 28%),radial-gradient(circle at 88% 12%,rgba(139,92,246,.1),transparent 26%),linear-gradient(145deg,#f4f9fe 0%,#eef2f8 100%);background-attachment:fixed}.home-exit{position:fixed;top:22px;left:22px;z-index:10;border:1px solid rgba(59,130,246,.35);border-radius:999px;padding:9px 18px;color:#2563eb;background:rgba(255,255,255,.78);font-weight:900;cursor:pointer;box-shadow:0 12px 24px rgba(15,23,42,.08);backdrop-filter:blur(12px);transition:.2s}.home-exit:hover{color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);transform:translateY(-2px)}.container{background:rgba(255,255,255,.75);backdrop-filter:blur(14px);width:960px;max-width:90vw;height:620px;position:relative;border-radius:40px;box-shadow:0 25px 45px -12px rgba(0,0,0,.25),0 0 0 1px rgba(255,255,255,.6);overflow:hidden;transition:.3s}.form-box{position:absolute;top:0;left:0;width:50%;height:100%;background:linear-gradient(145deg,rgba(255,255,255,.98),rgba(255,255,255,.94));backdrop-filter:blur(20px);box-shadow:0 0 24px rgba(59,130,246,.12);transition:width .62s cubic-bezier(.2,.9,.4,1.1),transform .62s cubic-bezier(.2,.9,.4,1.1),border-radius .62s ease,box-shadow .62s ease;z-index:3;display:flex;justify-content:center;align-items:center;border-right:1px solid rgba(226,232,240,.6);overflow:hidden;will-change:transform,width}.form-box.chat-mode{width:60%;transform:translateX(66.66%);border-radius:32px 0 0 32px;border-right:none;box-shadow:-10px 0 30px rgba(0,0,0,.08)}.login-box{display:flex;flex-direction:column;align-items:center;width:100%;padding:0 2rem;animation:content-fade .24s ease both}.ai-register-panel{width:100%;height:100%;animation:content-fade .24s ease both}.login-box h1{text-align:center;margin:0 0 8px;text-transform:uppercase;background:linear-gradient(135deg,#2563eb,#7c3aed);background-clip:text;-webkit-background-clip:text;color:transparent;font-weight:900;letter-spacing:3px;font-size:2rem}.sub{text-align:center;margin:0 0 24px;color:#64748b;font-size:14px}.form{width:100%}.btn-block{width:100%;margin-top:8px}.form :deep(.el-button + .el-button){margin-left:0}.con-box{width:50%;height:100%;display:flex;flex-direction:column;justify-content:center;align-items:center;position:absolute;top:0;text-align:center;padding:1.5rem;z-index:1;pointer-events:auto;background:transparent}.con-box.left{left:0}.con-box.right{right:0}.con-box h2{font-size:1.8rem;font-weight:900;letter-spacing:-.5px;margin-bottom:12px;background:linear-gradient(125deg,#0f2b3d,#3b82f6);background-clip:text;-webkit-background-clip:text;color:transparent}.con-box span{display:block;background:linear-gradient(135deg,#2563eb,#7c3aed);background-clip:text;-webkit-background-clip:text;color:transparent}.con-box p{font-size:.9rem;color:#475569;margin:12px 0 10px;line-height:1.5;max-width:260px}.deco-icon{font-size:1.7rem;font-weight:900;margin:20px 0 16px;color:#fff;background:linear-gradient(135deg,#3b82f6,#8b5cf6);width:80px;height:80px;display:flex;align-items:center;justify-content:center;border-radius:34px;box-shadow:0 18px 28px rgba(59,130,246,.24)}.con-box button{margin-top:16px;background:transparent;border:1.5px solid #3b82f6;color:#3b82f6;padding:8px 28px;border-radius:40px;font-weight:900;cursor:pointer;transition:.2s}.con-box button:hover{background:#3b82f6;color:white;transform:translateY(-2px)}@keyframes content-fade{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:translateY(0)}}@media(max-width:720px){.container{width:92vw;height:620px}.form-box.chat-mode{width:72%;transform:translateX(38.88%)}.con-box h2{font-size:1.3rem}.home-exit{top:12px;left:12px}}@media(max-width:560px){.auth-page{padding:12px}.container{height:auto;min-height:760px;border-radius:28px}.form-box,.form-box.chat-mode{position:relative;width:100%;height:auto;min-height:560px;transform:none;border-radius:0;z-index:2}.con-box{display:none}}
</style>
