import request from './request'

/**
 * 函数说明：`exportVolunteerRecords` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `payload` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
export function exportVolunteerRecords(payload) {
  return request.post('/export/volunteer-records', payload, { responseType: 'blob' })
}
