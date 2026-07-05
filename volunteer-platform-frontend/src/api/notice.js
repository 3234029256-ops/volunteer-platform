import request from './request'

/**
 * 函数说明：`listNotices` 用于按查询条件获取公告列表。
 * 输入：参数 `params` 由公告管理或首页页面传入，通常包含分页、关键词等查询条件。
 * 功能：调用 `/notice/list` 接口读取公告数据，供页面列表或通知区域展示。
 * 输出：返回公告列表或分页结果给调用页面渲染。
 */
export function listNotices(params) {
  return request.get('/notice/list', { params })
}

/**
 * 函数说明：`addNotice` 用于提交新增公告。
 * 输入：参数 `body` 由公告发布表单传入，通常包含公告标题、内容和发布时间等信息。
 * 功能：调用 `/notice/add` 接口，把公告数据提交到后端保存。
 * 输出：返回后端新增结果给调用页面，页面再展示提示或刷新公告列表。
 */
export function addNotice(body) {
  return request.post('/notice/add', body)
}

/**
 * 函数说明：`updateNotice` 用于提交公告修改内容。
 * 输入：参数 `body` 由公告编辑表单传入，通常包含公告编号以及需要更新的字段。
 * 功能：调用 `/notice/update` 接口，把修改后的公告数据提交到后端更新。
 * 输出：返回后端更新结果给调用页面，页面再展示提示或刷新公告列表。
 */
export function updateNotice(body) {
  return request.put('/notice/update', body)
}

/**
 * 函数说明：`deleteNotice` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
export function deleteNotice(id) {
  return request.delete(`/notice/delete/${id}`)
}
