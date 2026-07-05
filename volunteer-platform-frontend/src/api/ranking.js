import request from './request'

/**
 * 函数说明：`getHomeOverview` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getHomeOverview() {
  return request.get('/ranking/home-overview')
}

/**
 * 函数说明：`getVolunteerHoursRanking` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `limit` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getVolunteerHoursRanking(limit = 10) {
  return request.get('/ranking/volunteer-hours', { params: { limit } })
}
