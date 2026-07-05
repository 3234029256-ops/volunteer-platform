import request from './request'

/**
 * 函数说明：`statOverview` 用于获取平台总览统计数据。
 * 输入：无显式参数。
 * 功能：调用 `/stat/overview` 接口，返回用户数、活动数、报名数、总时长等汇总数据。
 * 输出：返回包含 user_count、activity_count、signup_count、total_hours 等字段的对象。
 */
export async function statOverview() {
  return request.get('/stat/overview')
}

/**
 * 函数说明：`statCollegeHours` 用于按学院维度统计志愿时长。
 * 输入：无显式参数。
 * 功能：调用 `/stat/college-hours` 接口，返回各学院的累计志愿时长。
 * 输出：返回包含 college、hours 等字段的数组。
 */
export async function statCollegeHours() {
  return request.get('/stat/college-hours')
}

/**
 * 函数说明：`statActivityType` 用于按活动类型维度统计活动数量。
 * 输入：无显式参数。
 * 功能：调用 `/stat/activity-type` 接口，返回各活动分类下的活动数量。
 * 输出：返回包含 type_name、count 等字段的数组。
 */
export async function statActivityType() {
  return request.get('/stat/activity-type')
}

/**
 * 函数说明：`statMonthly` 用于按月度维度统计志愿时长趋势。
 * 输入：无显式参数。
 * 功能：调用 `/stat/monthly` 接口，返回各月的累计服务时长。
 * 输出：返回包含 month、hours 等字段的数组。
 */
export async function statMonthly() {
  return request.get('/stat/monthly')
}

/**
 * 函数说明：`statOrganizer` 用于获取负责人工作台统计数据。
 * 输入：无显式参数。
 * 功能：调用 `/stat/organizer` 接口，返回该负责人的活动数、报名数等汇总数据。
 * 输出：返回包含 myActivities、recruiting、ended、totalSignups 等字段的对象。
 */
export async function statOrganizer() {
  return request.get('/stat/organizer')
}
