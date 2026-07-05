import request from './request'

/**
 * 函数说明：`addSignup` 用于提交学生报名志愿活动的申请。
 * 输入：参数 `body` 由活动详情或报名页面传入，通常包含活动编号、报名说明等信息。
 * 功能：调用 `/signup/add` 接口，把报名申请提交到后端保存并进入审核流程。
 * 输出：返回后端报名结果给调用页面，页面再展示报名成功或失败提示。
 */
export function addSignup(body) {
  return request.post('/signup/add', body)
}

/**
 * 函数说明：`cancelSignup` 用于提交取消活动报名操作。
 * 输入：参数 `body` 由我的报名或活动详情页面传入，通常包含报名编号或活动编号。
 * 功能：调用 `/signup/cancel` 接口，把取消报名请求提交到后端更新报名状态。
 * 输出：返回后端取消结果给调用页面，页面再刷新报名列表或状态。
 */
export function cancelSignup(body) {
  return request.put('/signup/cancel', body)
}

/**
 * 函数说明：`mySignups` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function mySignups() {
  return request.get('/signup/my')
}

/**
 * 函数说明：`auditSignup` 用于提交组织者或管理员对报名申请的审核结果。
 * 输入：参数 `body` 由报名管理页面传入，通常包含报名编号、审核状态和审核备注。
 * 功能：调用 `/signup/audit` 接口，把通过或拒绝的审核结果提交到后端更新报名记录。
 * 输出：返回后端审核结果给调用页面，页面再刷新报名管理列表或展示提示。
 */
export function auditSignup(body) {
  return request.put('/signup/audit', body)
}

/**
 * 函数说明：`listAllApprovedSignups` 用于查询所有审核通过的报名记录（成功报名的学生）。
 * 输入：无显式参数，管理员可查看全部，组织者仅可查看自己活动的记录。
 * 功能：调用 `/signup/all-approved` 接口，获取审核通过的报名列表（含活动名称、学生信息）。
 * 输出：返回报名记录列表给调用页面，每条包含学号、姓名、学院、联系方式、参加的活动名称。
 */
export function listAllApprovedSignups() {
  return request.get('/signup/all-approved')
}

/**
 * 函数说明：`listSignupsByActivity` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function listSignupsByActivity(activityId) {
  return request.get(`/signup/list/${activityId}`)
}
