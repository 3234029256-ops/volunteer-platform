/** 无后端或接口失败时用于界面演示的静态数据 */
export const demoStats = {
  totalActivities: 128,
  totalParticipants: 3456,
  totalHours: 12880,
}

export const demoActivities = [
  {
    id: 1,
    title: '社区敬老志愿服务',
    location: '阳光社区服务中心',
    start_time: '2026-05-10 09:00:00',
    end_time: '2026-05-10 12:00:00',
    recruit_number: 30,
    current_number: 18,
    status: '报名中',
    type_id: 2,
    type_name: '社区服务',
    typeName: '社区服务',
    cover_image: '',
  },
  {
    id: 2,
    title: '校园开放日引导志愿',
    location: '主校区大礼堂',
    start_time: '2026-05-12 08:00:00',
    end_time: '2026-05-12 18:00:00',
    recruit_number: 50,
    current_number: 50,
    status: '进行中',
    type_id: 1,
    type_name: '校园服务',
    typeName: '校园服务',
    cover_image: '',
  },
  {
    id: 3,
    title: '河滩环保清洁行动',
    location: '滨江公园',
    start_time: '2026-04-20 14:00:00',
    end_time: '2026-04-20 17:00:00',
    recruit_number: 40,
    current_number: 40,
    status: '已结束',
    type_id: 3,
    type_name: '环保公益',
    typeName: '环保公益',
    cover_image: '',
  },
]

export const demoNotices = [
  { id: 1, title: '关于2026年志愿服务时长认定说明', create_time: '2026-04-28 10:00:00' },
  { id: 2, title: '五一假期志愿活动安全提示', create_time: '2026-04-25 15:30:00' },
]

export const demoActivityTypes = [
  { id: 1, type_name: '校园服务' },
  { id: 2, type_name: '社区服务' },
  { id: 3, type_name: '环保公益' },
  { id: 4, type_name: '支教助学' },
  { id: 5, type_name: '赛事服务' },
  { id: 6, type_name: '关爱老人' },
  { id: 7, type_name: '文化传承' },
  { id: 8, type_name: '应急救援' },
]

/**
 * 函数说明：`formatActivityRange` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
export function formatActivityRange(row) {
  if (!row?.start_time) return '-'
  const s = row.start_time?.slice?.(0, 16)?.replace('T', ' ') || row.start_time
  const e = row.end_time?.slice?.(0, 16)?.replace('T', ' ') || row.end_time
  return `${s} ~ ${e}`
}
