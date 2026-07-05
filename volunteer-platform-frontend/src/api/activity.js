import request from './request'

/**
 * 函数说明：`normalizeUser` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeUser(item) {
  if (!item || typeof item !== 'object') return item
  return {
    ...item,
    real_name: item.real_name ?? item.realName,
    skill_tags: item.skill_tags ?? item.skillTags,
    create_time: item.create_time ?? item.createTime,
  }
}

/**
 * 函数说明：`normalizeActivity` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeActivity(item) {
  if (!item || typeof item !== 'object') return item
  return {
    ...item,
    type_id: item.type_id ?? item.typeId,
    organizer_id: item.organizer_id ?? item.organizerId,
    organizer: normalizeUser(item.organizer),
    start_time: item.start_time ?? item.startTime,
    end_time: item.end_time ?? item.endTime,
    recruit_number: item.recruit_number ?? item.recruitNumber,
    current_number: item.current_number ?? item.currentNumber,
    cover_image: item.cover_image ?? item.coverImage,
    type_name: item.type_name ?? item.typeName,
    create_time: item.create_time ?? item.createTime,
    update_time: item.update_time ?? item.updateTime,
  }
}

/**
 * 函数说明：`normalizeActivityResponse` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `data` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeActivityResponse(data) {
  if (Array.isArray(data)) return data.map(normalizeActivity)
  if (!data || typeof data !== 'object') return data

  if (Array.isArray(data.records)) {
    return { ...data, records: data.records.map(normalizeActivity) }
  }
  if (Array.isArray(data.list)) {
    return { ...data, list: data.list.map(normalizeActivity) }
  }
  return normalizeActivity(data)
}

/**
 * 函数说明：`listActivities` 用于按查询条件获取志愿活动分页列表。
 * 输入：参数 `params` 由活动列表页面传入，通常包含页码、分类、关键词、状态和排序条件。
 * 功能：调用 `/activity/list` 接口获取活动数据，并统一处理字段命名格式。
 * 输出：返回处理后的活动列表或分页结果给页面渲染。
 */
export async function listActivities(params) {
  const data = await request.get('/activity/list', { params })
  return normalizeActivityResponse(data)
}

/**
 * 函数说明：`listActivityTypes` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export async function listActivityTypes() {
  const data = await request.get('/activity/types')
  if (!Array.isArray(data)) return data
  return data.map((item) => ({
    ...item,
    type_name: item.type_name ?? item.typeName,
  }))
}

/**
 * 函数说明：`addActivityType` 用于收集输入数据并提交新增或保存操作。
 * 输入：参数 `body` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
export function addActivityType(body) {
  return request.post('/activity/types', body)
}

/**
 * 函数说明：`updateActivityType` 用于根据输入内容更新已有业务数据或页面状态。
 * 输入：参数 `id`、`body` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
export function updateActivityType(id, body) {
  return request.put(`/activity/types/${id}`, body)
}

/**
 * 函数说明：`getActivityDetail` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
export async function getActivityDetail(id) {
  const data = await request.get(`/activity/detail/${id}`)
  return normalizeActivity(data)
}

/**
 * 函数说明：`addActivity` 用于提交新增志愿活动。
 * 输入：参数 `body` 由活动发布表单传入，通常包含标题、分类、时间、地点、招募人数和活动说明。
 * 功能：调用 `/activity/add` 接口，把新活动数据提交到后端保存。
 * 输出：返回后端保存结果给调用页面，页面再展示提示或跳转刷新。
 */
export function addActivity(body) {
  return request.post('/activity/add', body)
}

/**
 * 函数说明：`updateActivity` 用于提交志愿活动修改内容。
 * 输入：参数 `body` 由活动编辑表单传入，通常包含活动编号以及需要更新的字段。
 * 功能：调用 `/activity/update` 接口，把修改后的活动数据提交到后端更新。
 * 输出：返回后端更新结果给调用页面，页面再展示提示或刷新活动详情。
 */
export function updateActivity(body) {
  return request.put('/activity/update', body)
}

/**
 * 函数说明：`deleteActivity` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `id` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
export function deleteActivity(id) {
  return request.delete(`/activity/delete/${id}`)
}
