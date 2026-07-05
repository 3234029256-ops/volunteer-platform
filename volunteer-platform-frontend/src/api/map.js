import request from './request'

/**
 * 函数说明：`normalizeMapActivity` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeMapActivity(item) {
  if (!item || typeof item !== 'object') return item
  return {
    activityId: item.activityId ?? item.id,
    title: item.title,
    address: item.address ?? item.location,
    location: item.location ?? item.address,
    description: item.description,
    requirement: item.requirement,
    startTime: item.startTime ?? item.start_time,
    endTime: item.endTime ?? item.end_time,
    status: item.status,
    typeId: item.typeId ?? item.type_id,
    type_id: item.type_id ?? item.typeId,
    typeName: item.typeName ?? item.type_name,
    type_name: item.type_name ?? item.typeName,
    lng: item.lng ?? item.longitude ?? item.lon,
    lat: item.lat ?? item.latitude,
    longitude: item.longitude ?? item.lng ?? item.lon,
    latitude: item.latitude ?? item.lat,
  }
}

/**
 * 函数说明：`geocode` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `data` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function geocode(data) {
  return request.post('/map/geocode', data)
}

/**
 * 函数说明：`planRoute` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `data` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function planRoute(data) {
  return request.post('/map/route-plan', data)
}

/**
 * 函数说明：`getActivityPoints` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `params` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getActivityPoints(params) {
  return request.get('/map/activity-points', { params })
}

/**
 * 函数说明：`getActivityLocation` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getActivityLocation(activityId) {
  return request.get(`/map/activity/${activityId}`)
}

/**
 * 函数说明：`getMyActivityLocations` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getMyActivityLocations() {
  return request.get('/map/my-activity-locations')
}

/**
 * 函数说明：`getRecruitingActivityLocations` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getRecruitingActivityLocations() {
  return request.get('/map/recruiting-activity-locations')
}

/**
 * 函数说明：`getRouteOrigin` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getRouteOrigin() {
  return request.get('/map/route-origin')
}

export { normalizeMapActivity }
