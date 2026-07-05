import request from './request'

/** @param {Record<string, unknown>} body */
export function registerChat(body) {
  return request.post('/ai/register-chat', body)
}

/** @param {Record<string, unknown>} body */
export function activityPolish(body) {
  return request.post('/ai/activity-polish', body)
}

/** @param {Record<string, unknown>} body */
export function activityGuideChat(body) {
  return request.post('/ai/activity-guide-chat', body)
}

/**
 * 函数说明：`recommendActivities` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function recommendActivities() {
  return request.get('/ai/recommend-activities')
}
