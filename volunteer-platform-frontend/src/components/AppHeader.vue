<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const active = computed(() => route.path)
const nav = computed(() => {
  const items = [
    { path: '/', label: '首页' },
    { path: '/activities', label: '志愿活动' },
  ]
  if (userStore.role === 'student') {
    items.push(
      { path: '/map', label: '活动地图' },
      { path: '/student/attendance', label: '签到签退' },
      { path: '/student/center', label: '个人中心' }
    )
  }
  if (userStore.role === 'organizer' || userStore.role === 'admin') {
    items.push({ path: '/organizer', label: '负责人工作台' })
  }
  if (userStore.role === 'admin') {
    items.push(
      { path: '/admin', label: '管理后台' }
    )
  }
  return items
})
/**
 * 函数说明：`go` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `path` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function go(path) { router.push(path) }
/**
 * 函数说明：`logout` 用于处理登录态、令牌或用户认证相关逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function logout() { userStore.logout(); router.push('/') }
</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <div class="brand" @click="go('/')">
        <span class="brand-icon" aria-hidden="true">芒</span>
        <span class="brand-copy"><span class="brand-text">青芒志愿</span><span class="brand-subtitle">高校志愿者互动平台</span></span>
      </div>
      <nav class="nav">
        <button v-for="item in nav" :key="item.path" type="button" class="nav-link" :class="{ active: active === item.path || (item.path !== '/' && active.startsWith(item.path)) }" @click="go(item.path)">{{ item.label }}</button>
      </nav>
      <div class="actions">
        <template v-if="userStore.isLogin">
          <span class="user-name">{{ userStore.displayName }}</span>
          <el-tag size="small" type="info" effect="plain">{{ userStore.role }}</el-tag>
          <el-button size="small" @click="logout">退出</el-button>
        </template>
        <template v-else>
          <el-button class="auth-btn login-btn" type="primary" @click="go('/login')">登录</el-button>
          <el-button class="auth-btn register-btn" @click="go('/register')">注册</el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<style scoped>
.app-header{position:fixed;top:0;left:0;right:0;z-index:100;background:rgba(255,255,255,.9);backdrop-filter:blur(14px);border-bottom:1px solid rgba(226,232,240,.8);box-shadow:0 10px 30px rgba(15,23,42,.05)}.header-inner{max-width:1200px;margin:0 auto;padding:0 20px;height:64px;display:flex;align-items:center;gap:18px}.brand{display:flex;align-items:center;gap:10px;cursor:pointer;flex-shrink:0}.brand-icon{width:32px;height:32px;border-radius:12px;display:grid;place-items:center;color:#fff;font-weight:900;background:linear-gradient(135deg,#3b82f6,#8b5cf6);box-shadow:0 8px 18px rgba(59,130,246,.28)}.brand-copy{display:flex;flex-direction:column;gap:1px;line-height:1.1}.brand-text{font-weight:800;font-size:17px;color:#183153}.brand-subtitle{font-size:11px;color:#64748b;white-space:nowrap}.nav{display:flex;align-items:center;gap:6px;flex:1;flex-wrap:wrap}.nav-link{border:none;background:transparent;padding:8px 12px;border-radius:999px;font-size:14px;color:#475569;cursor:pointer;transition:.15s}.nav-link:hover{color:#2563eb;background:#eff6ff}.nav-link.active{color:#2563eb;font-weight:700;background:#dbeafe}.actions{display:flex;align-items:center;gap:10px;flex-shrink:0}.auth-btn{height:38px!important;min-width:76px!important;padding:0 20px!important;border-radius:999px!important;font-weight:800!important}.login-btn{border:none!important;color:#fff!important;background:linear-gradient(95deg,#3b82f6,#8b5cf6)!important;box-shadow:0 10px 22px rgba(59,130,246,.22)!important}.login-btn:hover,.login-btn:focus{color:#fff!important}.register-btn{color:#fff!important;border:none!important;background:linear-gradient(95deg,#3b82f6,#8b5cf6)!important;box-shadow:0 10px 22px rgba(59,130,246,.18)!important}.register-btn:hover,.register-btn:focus{color:#fff!important}.user-name{font-size:13px;color:var(--vp-text);max-width:120px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}@media(max-width:720px){.header-inner{height:auto;min-height:64px;align-items:flex-start;flex-direction:column;padding-top:10px;padding-bottom:10px}.nav,.actions{width:100%}.actions{justify-content:flex-end}}
</style>
