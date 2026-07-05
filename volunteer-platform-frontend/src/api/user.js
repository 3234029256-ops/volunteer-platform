import request from './request'

/**
 * 函数说明：`login` 用于提交用户登录信息。
 * 输入：参数 `body` 由登录页面表单传入，包含用户名、密码以及可选角色。
 * 功能：调用 `/user/login` 接口完成账号校验并获取登录态数据。
 * 输出：返回后端登录结果给调用页面，页面通常保存 token 并跳转到对应首页。
 */
export function login(body) {
  return request.post('/user/login', body)
}

/**
 * 函数说明：`register` 用于提交普通用户注册信息。
 * 输入：参数 `body` 由注册页面表单传入，通常包含账号、密码、姓名、联系方式和角色等信息。
 * 功能：调用 `/user/register` 接口，把注册资料提交到后端创建用户账号。
 * 输出：返回后端注册结果给调用页面，页面再展示注册成功或失败提示。
 */
export function register(body) {
  return request.post('/user/register', body)
}

/**
 * 函数说明：`registerAi` 用于提交 AI 辅助生成或补全后的注册信息。
 * 输入：参数 `body` 由 AI 注册组件或注册页面传入，包含用户确认后的注册资料。
 * 功能：调用 `/user/register-ai` 接口，把 AI 辅助整理后的注册信息提交到后端创建账号。
 * 输出：返回后端注册结果给调用页面，页面再展示提示或进入登录流程。
 */
export function registerAi(body) {
  return request.post('/user/register-ai', body)
}

/**
 * 函数说明：`checkRegisterField` 用于检查注册字段是否可用。
 * 输入：参数 `params` 由注册页面传入，包含需要检查的字段名 `field` 和字段值 `value`。
 * 功能：调用 `/user/register-check` 接口校验用户名、手机号等字段是否重复或合法。
 * 输出：返回校验结果给注册页面，用于提示用户修改输入内容。
 */
export function checkRegisterField(params) {
  return request.get('/user/register-check', { params })
}

/**
 * 函数说明：`getUserInfo` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export function getUserInfo() {
  return request.get('/user/info')
}

/**
 * 函数说明：`updateUser` 用于提交当前用户或管理员修改后的用户资料。
 * 输入：参数 `body` 由个人中心或用户管理页面传入，包含用户编号以及需要更新的字段。
 * 功能：调用 `/user/update` 接口，把用户资料变更提交到后端保存。
 * 输出：返回后端更新结果给调用页面，页面再刷新用户信息或展示提示。
 */
export function updateUser(body) {
  return request.put('/user/update', body)
}

/**
 * 函数说明：`listUsers` 用于按条件获取用户列表。
 * 输入：参数 `params` 由用户管理页面传入，通常包含分页、角色、关键词和状态等查询条件。
 * 功能：调用 `/user/list` 接口读取用户数据，供后台管理列表展示。
 * 输出：返回用户列表或分页结果给调用页面渲染。
 */
export function listUsers(params) {
  return request.get('/user/list', { params })
}

/**
 * 函数说明：`updateUserStatus` 用于根据输入内容更新已有业务数据或页面状态。
 * 输入：参数 `id`、`status` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
export function updateUserStatus(id, status) {
  return request.put(`/user/${id}/status`, { status })
}
