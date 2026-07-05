import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuthStorage } from '@/utils/auth'
import router from '@/router'

const baseURL = import.meta.env.VITE_API_BASE || '/api'

const request = axios.create({
  baseURL,
  timeout: 20000,
})

request.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (err) => Promise.reject(err)
)

request.interceptors.response.use(
  (res) => {
    const data = res.data
    if (data && typeof data === 'object' && Object.prototype.hasOwnProperty.call(data, 'code')) {
      if (data.code !== 0 && data.code !== 200) {
        ElMessage.error(data.message || '请求失败')
        return Promise.reject(new Error(data.message || '业务错误'))
      }
      return data.data !== undefined ? data.data : data
    }
    return data
  },
  (err) => {
    const status = err.response?.status
    if (status === 401) {
      clearAuthStorage()
      const path = router.currentRoute.value?.fullPath || '/'
      if (!path.startsWith('/login')) {
        router.replace({ path: '/login', query: { redirect: path } })
      }
      ElMessage.warning('登录已过期，请重新登录')
    } else {
      ElMessage.error(err.message || '网络异常')
    }
    return Promise.reject(err)
  }
)

export default request
