import request from './request'

/**
 * 函数说明：`checkin` 用于收集签到数据并提交学生签到操作。
 * 输入：参数 `body` 由签到页面传入，通常包含活动编号、定位坐标、地址等签到信息。
 * 功能：调用 `/attendance/checkin` 接口，把签到信息提交到后端进行校验和保存。
 * 输出：返回后端签到结果给调用页面，页面再根据结果展示提示或刷新签到状态。
 */
export function checkin(body) {
  return request.post('/attendance/checkin', body)
}

/**
 * 函数说明：`checkout` 用于收集签退数据并提交学生签退操作。
 * 输入：参数 `body` 由签退页面传入，通常包含活动编号、定位坐标、地址等签退信息。
 * 功能：调用 `/attendance/checkout` 接口，把签退信息提交到后端计算服务时长并保存记录。
 * 输出：返回后端签退结果给调用页面，页面再根据结果展示提示或刷新签到记录。
 */
export function checkout(body) {
  return request.post('/attendance/checkout', body)
}

/**
 * 函数说明：`getMyActivityAttendanceStatus` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getMyActivityAttendanceStatus(activityId) {
  return request.get(`/attendance/my/activity/${activityId}/status`)
}

/**
 * 函数说明：`myAttendanceRecords` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function myAttendanceRecords() {
  return request.get('/attendance/my/records')
}

/**
 * 函数说明：`listAllAttendance` 用于查询所有活动的签到记录（成功报名的学生），供活动报名管理页面展示。
 * 输入：无显式参数，管理员可查看全部，组织者仅可查看自己活动的记录。
 * 功能：调用 `/attendance/all` 接口，获取签到记录列表（含活动名称、学生信息）。
 * 输出：返回签到记录列表给调用页面，页面再展示学生及其参加的活动名称。
 */
export function listAllAttendance() {
  return request.get('/attendance/all')
}

/**
 * 函数说明：`listAttendanceByActivity` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function listAttendanceByActivity(activityId) {
  return request.get(`/attendance/list/${activityId}`)
}

/**
 * 函数说明：`listActivityAttendanceRecords` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function listActivityAttendanceRecords(activityId) {
  return request.get(`/attendance/activity/${activityId}/records`)
}

/**
 * 函数说明：`listActivityAttendanceVolunteers` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function listActivityAttendanceVolunteers(activityId) {
  return request.get(`/attendance/activity/${activityId}/volunteers`)
}

/**
 * 函数说明：`getActivityAttendanceStatistics` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getActivityAttendanceStatistics(activityId) {
  return request.get(`/attendance/statistics/activity/${activityId}`)
}

/**
 * 函数说明：`confirmAttendance` 用于提交活动组织者或管理员的考勤确认操作。
 * 输入：参数 `body` 由考勤管理页面传入，通常包含考勤记录编号、确认状态、服务时长或备注。
 * 功能：调用 `/attendance/confirm` 接口，把确认结果提交到后端更新考勤记录。
 * 输出：返回后端确认结果给调用页面，页面再刷新考勤列表或展示操作提示。
 */
export function confirmAttendance(body) {
  return request.put('/attendance/confirm', body)
}

/**
 * 函数说明：`exportAttendanceUrl` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function exportAttendanceUrl(activityId) {
  return `/api/attendance/activity/${activityId}/export`
}
