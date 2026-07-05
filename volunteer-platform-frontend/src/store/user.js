import { defineStore } from 'pinia'
import { getToken, setToken, getStoredUser, setStoredUser, clearAuthStorage } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    user: getStoredUser(),
  }),
  getters: {
    isLogin: (s) => Boolean(s.token),
    role: (s) => s.user?.role || '',
    displayName: (s) => s.user?.real_name || s.user?.username || '用户',
  },
  actions: {
    /**
     * 函数说明：`setAuth` 用于完成当前模块中的业务处理逻辑。
     * 输入：参数 `}` 由调用方、页面表单、路由或接口回调传入。
     * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
     * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
     */
    setAuth({ token, user }) {
      if (token) {
        this.token = token
        setToken(token)
      }
      if (user) {
        this.user = user
        setStoredUser(user)
      }
    },
    /**
     * 函数说明：`logout` 用于处理登录态、令牌或用户认证相关逻辑。
     * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
     * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
     * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
     */
    logout() {
      this.token = ''
      this.user = null
      clearAuthStorage()
    },
    /**
     * 函数说明：`patchUser` 用于完成当前模块中的业务处理逻辑。
     * 输入：参数 `partial` 由调用方、页面表单、路由或接口回调传入。
     * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
     * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
     */
    patchUser(partial) {
      if (!this.user) return
      this.user = { ...this.user, ...partial }
      setStoredUser(this.user)
    },
  },
})
