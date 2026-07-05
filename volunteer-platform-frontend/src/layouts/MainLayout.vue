<script setup>
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'
import AppHeader from '@/components/AppHeader.vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const showHeader = computed(() => !route.meta?.hideHeader)
const padTop = computed(() => (showHeader.value ? '72px' : '0'))
/**
 * 函数说明：`goLogin` 用于处理登录态、令牌或用户认证相关逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function goLogin() { router.push({ path: '/login', query: { redirect: route.fullPath } }) }
</script>

<template>
  <div class="main-layout">
    <AppHeader v-if="showHeader" />
    <main class="main-body" :style="{ paddingTop: padTop }">
      <router-view v-slot="{ Component }">
        <transition name="page-flow" mode="out-in"><component :is="Component" /></transition>
      </router-view>
    </main>
    <footer v-if="showHeader" class="site-footer">
      <span>青芒志愿 · 高校志愿者互动平台</span>
      <span v-if="!userStore.isLogin" class="foot-link" @click="goLogin">登录后使用完整功能</span>
    </footer>
  </div>
</template>

<style scoped>
.main-layout{min-height:100vh;display:flex;flex-direction:column}.main-body{flex:1}.site-footer{margin:8px auto 18px;width:min(1120px,calc(100% - 32px));text-align:center;padding:18px 24px;color:#64748b;font-size:13px;display:flex;gap:12px;justify-content:center;flex-wrap:wrap;border:1px solid rgba(255,255,255,.72);border-radius:999px;background:rgba(255,255,255,.62);box-shadow:0 18px 36px rgba(15,23,42,.06);backdrop-filter:blur(12px)}.foot-link{color:var(--vp-primary);cursor:pointer;font-weight:700;transition:.16s}.foot-link:hover{color:var(--vp-accent);transform:translateY(-1px)}.page-flow-enter-active,.page-flow-leave-active{transition:opacity .24s ease,transform .24s ease,filter .24s ease}.page-flow-enter-from{opacity:0;transform:translateY(18px) scale(.985);filter:blur(4px)}.page-flow-leave-to{opacity:0;transform:translateY(-8px) scale(.99);filter:blur(2px)}
</style>
