<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Location, Refresh, Timer, Finished } from '@element-plus/icons-vue'
import { mySignups } from '@/api/signup'
import { checkin, checkout, myAttendanceRecords } from '@/api/attendance'

const loading = ref(false)
const actionLoading = ref(false)
const signups = ref([])
const records = ref([])
const currentLocation = ref(null)
const currentAddress = ref('')
const addressLoading = ref(false)
const locationLoading = ref(false)

const AMAP_SECURITY_JS_CODE = import.meta.env.VITE_AMAP_SECURITY_JS_CODE || '128079cc22a1fb2f921153b08e7b7526'
const AMAP_KEY = import.meta.env.VITE_AMAP_KEY || '0ca25cbbb2d0b82b1369635ad8472d52'

const finishedStatusSet = new Set(['已结束', '结束', '已完成', 'completed', 'finished', 'ended'])

const activeApprovedSignups = computed(() =>
  signups.value.filter((item) => item.audit_status === 'approved' && !isActivityFinished(item))
)

const absentRecords = computed(() =>
  signups.value
    .filter((item) => item.audit_status === 'approved' && isActivityFinished(item) && !recordOf(item.activity_id)?.checkin_time)
    .map((item) => ({
      id: `absent-${item.id || item.activity_id}`,
      activity_id: item.activity_id,
      activity_title: activityTitle(item),
      activity_start_time: item.activity_start_time || item.activity?.start_time || '',
      activity_end_time: item.activity_end_time || item.activity?.end_time || '',
      activity_location: item.activity_location || item.activity?.location || '',
      checkin_time: '',
      checkout_time: '',
      service_hours: 0,
      confirm_status: 'absent',
      attendance_status: 'absent',
      remark: '活动已结束，未完成签到',
    }))
)

const historyRecords = computed(() => [...absentRecords.value, ...records.value])

const totalHours = computed(() =>
  records.value
    .filter((item) => item.confirm_status === 'confirmed')
    .reduce((sum, item) => sum + Number(item.service_hours || 0), 0)
    .toFixed(2)
)

/**
 * 函数说明：`pendingRecordCount` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function pendingRecordCount() {
  return records.value.filter((item) => item.confirm_status !== 'confirmed').length
}

const pendingCount = computed(() => pendingRecordCount())

/**
 * 函数说明：`activityTitle` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityTitle(row) {
  return row.activity_title || row.activity?.title || row.title || '-'
}

/**
 * 函数说明：`activityTime` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityTime(row) {
  const start = row.activity_start_time || row.activity?.start_time || ''
  const end = row.activity_end_time || row.activity?.end_time || ''
  return start && end ? `${start} 至 ${end}` : '-'
}

/**
 * 函数说明：`activityStatus` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityStatus(row) {
  return row.activity_status || row.activity?.status || row.status || '-'
}

/**
 * 函数说明：`isActivityFinished` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function isActivityFinished(row) {
  const status = activityStatus(row)
  if (finishedStatusSet.has(status)) return true
  const end = row.activity_end_time || row.activity?.end_time || row.end_time || row.endTime || ''
  if (!end) return false
  const endTime = new Date(String(end).replace(' ', 'T')).getTime()
  return Number.isFinite(endTime) && endTime <= Date.now()
}

/**
 * 函数说明：`formatAddressFromGeocoderResult` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `result` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function formatAddressFromGeocoderResult(result) {
  const components = result?.addressComponents || result?.content?.address_detail || {}
  const detail = [components.province, components.city, components.district, components.street, components.streetNumber]
    .filter(Boolean)
    .join('')
  return result?.address || result?.content?.address || result?.formatted_address || detail
}

/**
 * 函数说明：`formatBaiduAddress` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `result` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function formatBaiduAddress(result) {
  const component = result?.addressComponent || {}
  const detail = [component.province, component.city, component.district, component.town, component.street, component.street_number]
    .filter(Boolean)
    .join('')
  const semantic = result?.sematic_description ? `（${result.sematic_description}）` : ''
  return `${result?.formatted_address || detail}${semantic}`.trim()
}

/**
 * 函数说明：`formatCoordinateAddress` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `location` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function formatCoordinateAddress(location) {
  return `当前位置：经度 ${Number(location.lng).toFixed(6)}，纬度 ${Number(location.lat).toFixed(6)}`
}

/**
 * 函数说明：`loadAmap` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function loadAmap() {
  if (window.AMap?.Geolocation) return Promise.resolve(window.AMap)
  if (window.__attendanceAmapPromise) return window.__attendanceAmapPromise

  window._AMapSecurityConfig = {
    securityJsCode: AMAP_SECURITY_JS_CODE,
  }

  window.__attendanceAmapPromise = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${AMAP_KEY}&plugin=AMap.Geolocation,AMap.Geocoder`
    script.async = true
    script.onload = () => {
      if (window.AMap?.Geolocation) {
        resolve(window.AMap)
      } else {
        reject(new Error('高德地图初始化失败'))
      }
    }
    script.onerror = () => reject(new Error('高德地图加载失败'))
    document.head.appendChild(script)
  })

  return window.__attendanceAmapPromise
}

/**
 * 函数说明：`getAmapLocation` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
async function getAmapLocation() {
  const AMap = await loadAmap()
  return new Promise((resolve, reject) => {
    const geolocation = new AMap.Geolocation({
      enableHighAccuracy: true,
      timeout: 10000,
      convert: true,
      showButton: false,
      buttonPosition: 'RB',
      useNative: false,
    })
    geolocation.getCurrentPosition((status, result) => {
      if (status !== 'complete' || !result?.position) {
        reject(new Error('高德地图定位失败'))
        return
      }
      const position = result.position
      const address = result.formattedAddress || result.address || result?.addressComponent?.streetNumber || ''
      resolve({
        lng: position.lng,
        lat: position.lat,
        accuracy: result.accuracy,
        address,
      })
    })
  })
}

/**
 * 函数说明：`formatAmapAddress` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `result` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function formatAmapAddress(result) {
  if (!result) return ''
  const detail = result.formattedAddress || result.address || ''
  const component = result.addressComponent || {}
  const fallback = [component.province, component.city, component.district, component.township, component.street, component.streetNumber]
    .filter(Boolean)
    .join('')
  return detail || fallback
}

/**
 * 函数说明：`formatBaiduLocationAddress` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `result` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function formatBaiduLocationAddress(result) {
  if (!result) return ''
  const address = result.address || {}
  const components = result.addressComponents || {}
  if (typeof address === 'string') return address
  const detail = [
    address.province || components.province,
    address.city || components.city,
    address.district || components.district,
    address.street || components.street,
    address.street_number || address.streetNumber || components.street_number || components.streetNumber,
  ]
    .filter(Boolean)
    .join('')
  return result.title || result.name || detail
}

/**
 * 函数说明：`loadBaiduMapGL` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function loadBaiduMapGL() {
  if (window.BMapGL?.Geolocation) return Promise.resolve(window.BMapGL)
  if (!BAIDU_MAP_AK) return Promise.reject(new Error('未配置百度地图 AK'))
  if (window.__attendanceBMapGLPromise) return window.__attendanceBMapGLPromise

  window.__attendanceBMapGLPromise = new Promise((resolve, reject) => {
    const callbackName = `__initAttendanceBMapGL_${Date.now()}`
    const script = document.createElement('script')
    window[callbackName] = () => {
      delete window[callbackName]
      window.BMapGL?.Geolocation ? resolve(window.BMapGL) : reject(new Error('百度地图初始化失败'))
    }
    script.onerror = () => {
      delete window[callbackName]
      script.remove()
      reject(new Error('百度地图加载失败'))
    }
    script.src = `https://api.map.baidu.com/api?v=1.0&type=webgl&ak=${BAIDU_MAP_AK}&callback=${callbackName}`
    document.head.appendChild(script)
  })

  return window.__attendanceBMapGLPromise
}

/**
 * 函数说明：`getBaiduLocation` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
async function getBaiduLocation() {
  const BMapGL = await loadBaiduMapGL()
  return new Promise((resolve, reject) => {
    const geolocation = new BMapGL.Geolocation()
    geolocation.enableSDKLocation?.()
    geolocation.getCurrentPosition(function onLocated(result) {
      const status = geolocation.getStatus?.()
      if (status !== undefined && status !== window.BMAP_STATUS_SUCCESS) {
        reject(new Error('百度地图定位失败'))
        return
      }
      const point = result?.point
      if (!point) {
        reject(new Error('百度地图未返回定位坐标'))
        return
      }
      resolve({
        lng: point.lng,
        lat: point.lat,
        accuracy: result?.accuracy,
        address: formatBaiduLocationAddress(result),
      })
    }, { enableHighAccuracy: true, timeout: 10000 })
  })
}

/**
 * 函数说明：`recordOf` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `activityId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function recordOf(activityId) {
  return records.value.find((item) => Number(item.activity_id) === Number(activityId)) || null
}

/**
 * 函数说明：`checkState` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function checkState(row) {
  const record = recordOf(row.activity_id)
  if (!record || !record.checkin_time) return { text: '待签到', type: 'info' }
  if (!record.checkout_time) return { text: '已签到，待签退', type: 'warning' }
  if (record.confirm_status === 'confirmed') return { text: '已完成并确认', type: 'success' }
  return { text: '已签退，待确认', type: 'primary' }
}

/**
 * 函数说明：`canCheckin` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function canCheckin(row) {
  const record = recordOf(row.activity_id)
  return row.audit_status === 'approved' && (!record || !record.checkin_time)
}

/**
 * 函数说明：`canCheckout` 用于根据当前数据判断业务条件是否成立。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回布尔值给调用处，用于控制按钮、页面状态或业务分支。
 */
function canCheckout(row) {
  const record = recordOf(row.activity_id)
  return row.audit_status === 'approved' && record?.checkin_time && !record?.checkout_time
}

/**
 * 函数说明：`load` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function load() {
  loading.value = true
  try {
    const [signupData, recordData] = await Promise.all([mySignups(), myAttendanceRecords()])
    const signupList = signupData?.records ?? signupData?.list ?? signupData
    signups.value = Array.isArray(signupList) ? signupList.filter((item) => item.audit_status !== 'canceled') : []
    records.value = Array.isArray(recordData) ? recordData : []
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`resolveCurrentAddress` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `location` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function resolveCurrentAddress(location) {
  currentAddress.value = ''
  if (!location) return

  addressLoading.value = true
  try {
    if (window.AMap) {
      const address = await new Promise((resolve) => {
        window.AMap.plugin('AMap.Geocoder', () => {
          const geocoder = new window.AMap.Geocoder({ city: '全国' })
          geocoder.getAddress([location.lng, location.lat], (status, result) => {
            if (status === 'complete' && result?.regeocode) {
              resolve(formatAmapAddress(result.regeocode))
            } else {
              resolve('')
            }
          })
        })
      })
      currentAddress.value = address || formatCoordinateAddress(location)
      return
    }

    if (window.BMapGL) {
      const address = await new Promise((resolve) => {
        const point = new window.BMapGL.Point(location.lng, location.lat)
        const geocoder = new window.BMapGL.Geocoder()
        geocoder.getLocation(point, (result) => {
          resolve(formatAddressFromGeocoderResult(result))
        })
      })
      currentAddress.value = address || formatCoordinateAddress(location)
      return
    }

    currentAddress.value = formatCoordinateAddress(location)
  } catch {
    currentAddress.value = formatCoordinateAddress(location)
  } finally {
    addressLoading.value = false
  }
}

/**
 * 函数说明：`getBrowserLocation` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
async function getBrowserLocation() {
  if (!navigator.geolocation) return null
  const pos = await new Promise((resolve, reject) => {
    navigator.geolocation.getCurrentPosition(resolve, reject, {
      enableHighAccuracy: true,
      timeout: 8000,
      maximumAge: 30000,
    })
  })
  return {
    lng: pos.coords.longitude,
    lat: pos.coords.latitude,
    accuracy: pos.coords.accuracy,
  }
}

/**
 * 函数说明：`getLocation` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
async function getLocation() {
  if (!navigator.geolocation && !AMAP_KEY) {
    ElMessage.warning('当前浏览器不支持定位，将使用按钮签到模式')
    return null
  }
  locationLoading.value = true
  try {
    try {
      const amapLocation = await getAmapLocation()
      currentLocation.value = {
        lng: amapLocation.lng,
        lat: amapLocation.lat,
        accuracy: amapLocation.accuracy,
      }
      currentAddress.value = amapLocation.address || ''
      if (!currentAddress.value) await resolveCurrentAddress(currentLocation.value)
      ElMessage.success(currentAddress.value ? '已通过高德地图获取当前位置' : '定位获取成功')
      return currentLocation.value
    } catch {
      const browserLocation = await getBrowserLocation()
      if (!browserLocation) throw new Error('定位不可用')
      currentLocation.value = browserLocation
      await resolveCurrentAddress(currentLocation.value)
      ElMessage.success('定位获取成功')
      return currentLocation.value
    }
  } catch {
    ElMessage.warning('定位获取失败，将使用按钮签到模式')
    return null
  } finally {
    locationLoading.value = false
  }
}

/**
 * 函数说明：`buildPayload` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row`、`method` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function buildPayload(row, method = 'button') {
  const location = currentLocation.value || (await getLocation())
  return {
    activity_id: row.activity_id,
    method: location ? 'gps' : method,
    lng: location?.lng,
    lat: location?.lat,
  }
}

/**
 * 函数说明：`onCheckin` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCheckin(row) {
  actionLoading.value = true
  try {
    await checkin(await buildPayload(row))
    ElMessage.success('签到成功')
    await load()
  } finally {
    actionLoading.value = false
  }
}

/**
 * 函数说明：`onCheckout` 用于响应页面按钮、表单或组件事件并触发对应业务流程。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function onCheckout(row) {
  actionLoading.value = true
  try {
    await checkout(await buildPayload(row))
    const record = recordOf(row.activity_id)
    ElMessage.success(record?.service_hours ? `签退成功，本次服务 ${record.service_hours} 小时` : '签退成功')
    await load()
  } finally {
    actionLoading.value = false
  }
}

/**
 * 函数说明：`showAppealTip` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `row` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function showAppealTip(row) {
  ElMessageBox.alert(
    `如需补签，请联系活动负责人或管理员处理。活动：${activityTitle(row)}`,
    '补签申请说明',
    { type: 'info' }
  )
}

onMounted(load)
</script>

<template>
  <div class="page-shell attendance-check" v-loading="loading">
    <div class="hero-card">
      <div>
        <p class="eyebrow">ATTENDANCE SYSTEM</p>
        <h1 class="page-title">签到签退系统</h1>
        <p class="hero-sub">实时记录服务时长 · 精准定位确认 · 志愿轨迹全留存</p>
      </div>
      <el-space wrap>
        <el-button :icon="Location" :loading="locationLoading" @click="getLocation">获取位置</el-button>
        <el-button :icon="Refresh" class="profile-action-btn" type="primary" @click="load">刷新状态</el-button>
      </el-space>
    </div>

    <el-row :gutter="16" class="summary-row">
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="summary-card">
          <el-icon><Finished /></el-icon>
          <div><strong>{{ activeApprovedSignups.length }}</strong><span>待签到活动</span></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="summary-card">
          <el-icon><Timer /></el-icon>
          <div><strong>{{ totalHours }}</strong><span>累计确认时长 (h)</span></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="8">
        <el-card shadow="never" class="summary-card location-summary-card">
          <el-icon><Location /></el-icon>
          <div class="location-summary-content">
            <strong>{{ currentLocation ? '已定位' : '未定位' }}</strong>
            <span>{{ currentLocation ? `精度约 ${Math.round(currentLocation.accuracy || 0)} 米` : '可使用按钮签到' }}</span>
            <span v-if="currentLocation" class="location-address">
            {{ addressLoading ? '地址解析中...' : currentAddress || formatCoordinateAddress(currentLocation) }}
            </span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="main-card">
      <template #header>
        <div class="card-head">
          <span>我的志愿活动 · 签到管理</span>
          <el-tag type="warning" effect="plain">{{ pendingCount }} 条待确认记录</el-tag>
        </div>
      </template>

      <el-empty v-if="!activeApprovedSignups.length" description="暂无可签到的审核通过活动" />
      <div v-else class="activity-list">
        <div v-for="row in activeApprovedSignups" :key="row.id || row.activity_id" class="activity-item">
          <div class="activity-main">
            <div class="activity-title-row">
              <h3>{{ activityTitle(row) }}</h3>
              <el-tag :type="checkState(row).type" size="small">{{ checkState(row).text }}</el-tag>
            </div>
            <p class="muted">{{ activityTime(row) }}</p>
            <p class="muted">地点：{{ row.activity_location || row.activity?.location || '-' }} ｜ 状态：{{ activityStatus(row) }}</p>
            <div v-if="recordOf(row.activity_id)" class="record-line">
              <span>签到：{{ recordOf(row.activity_id)?.checkin_time || '-' }}</span>
              <span>签退：{{ recordOf(row.activity_id)?.checkout_time || '-' }}</span>
              <span>时长：{{ recordOf(row.activity_id)?.service_hours || 0 }} 小时</span>
            </div>
          </div>
          <el-space wrap class="activity-actions">
            <el-button type="primary" :disabled="!canCheckin(row)" :loading="actionLoading" @click="onCheckin(row)">签到</el-button>
            <el-button type="success" :disabled="!canCheckout(row)" :loading="actionLoading" @click="onCheckout(row)">签退</el-button>
            <el-button plain @click="showAppealTip(row)">补签说明</el-button>
          </el-space>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="main-card">
      <template #header>历史签到记录</template>
      <el-table :data="historyRecords" stripe>
        <el-table-column prop="activity_title" label="活动名称" min-width="180" />
        <el-table-column label="活动时间" min-width="230">
          <template #default="{ row }">
            {{ row.activity_start_time && row.activity_end_time ? `${row.activity_start_time} 至 ${row.activity_end_time}` : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="checkin_time" label="签到时间" width="170" />
        <el-table-column prop="checkout_time" label="签退时间" width="170" />
        <el-table-column prop="service_hours" label="服务时长" width="100" />
        <el-table-column prop="remark" label="备注" min-width="160" />
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="row.attendance_status === 'absent' ? 'danger' : row.confirm_status === 'confirmed' ? 'success' : 'info'" size="small">
              {{ row.attendance_status === 'absent' ? '缺勤' : row.confirm_status === 'confirmed' ? '已确认' : '待确认' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.attendance-check { padding-bottom: 40px; }
.hero-card {
  border-radius: 18px;
  padding: 24px;
  background: linear-gradient(135deg, #ecfdf5, #ccfbf1);
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
.hero-sub { margin: 8px 0 0; color: var(--vp-muted); }
.summary-row { margin-bottom: 16px; }
.summary-card :deep(.el-card__body) { display: flex; align-items: center; gap: 14px; }
.summary-card .el-icon { width: 42px; height: 42px; border-radius: 12px; background: #d1fae5; color: #0f766e; font-size: 22px; }
.summary-card strong { display: block; font-size: 24px; color: #0f766e; }
.summary-card span { color: var(--vp-muted); font-size: 13px; }
.location-summary-content { min-width: 0; flex: 1; }


.location-summary-card .location-address {


  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

}
.main-card { border-radius: 14px; margin-top: 16px; }
.card-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.activity-list { display: flex; flex-direction: column; gap: 14px; }
.activity-item { border: 1px solid #e2e8f0; border-radius: 14px; padding: 16px; display: flex; justify-content: space-between; gap: 16px; align-items: center; }
.activity-main { min-width: 0; }
.activity-title-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.activity-title-row h3 { margin: 0; font-size: 18px; color: var(--vp-text); }
.muted { color: var(--vp-muted); margin: 6px 0 0; }
.record-line { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 10px; color: #0f766e; font-size: 13px; }
.activity-actions { flex-shrink: 0; justify-content: flex-end; }
@media (max-width: 768px) { .hero-card, .activity-item { flex-direction: column; align-items: flex-start; } }

.attendance-check{max-width:1400px;margin:0 auto;padding:30px 32px 56px!important}.hero-card{display:flex!important;justify-content:space-between!important;align-items:flex-end!important;gap:24px!important;margin:0 0 24px!important;padding:30px 34px!important;border-radius:38px!important;background:rgba(255,255,255,.76)!important;border:1px solid rgba(255,255,255,.72)!important;box-shadow:0 22px 42px rgba(15,23,42,.08)!important;backdrop-filter:blur(12px)}.eyebrow{margin:0 0 10px;color:#3b82f6;font-size:12px;font-weight:900;letter-spacing:2px}.hero-card .page-title{margin:0!important;font-size:clamp(34px,5vw,52px)!important;font-weight:900!important;line-height:1.1;background:linear-gradient(125deg,#0f2b3d,#3b82f6);background-clip:text;-webkit-background-clip:text;color:transparent!important}.hero-sub{margin:10px 0 0!important;color:#64748b!important}.summary-row{margin:22px 0!important}.summary-card{min-height:170px;border-radius:30px!important;background:rgba(255,255,255,.78)!important;border:1px solid rgba(255,255,255,.72)!important;box-shadow:0 16px 30px rgba(15,23,42,.06)!important;transition:.2s}.summary-card:hover{transform:translateY(-4px);border-color:#bfdbfe!important;box-shadow:0 24px 36px rgba(59,130,246,.14)!important}.summary-card :deep(.el-card__body){height:100%;display:flex!important;align-items:center!important;gap:18px!important;padding:24px!important}.summary-card .el-icon{width:56px!important;height:56px!important;flex:0 0 56px;border-radius:24px!important;background:#eef2ff!important;color:#3b82f6!important;font-size:26px!important}.summary-card strong{display:block!important;color:#1e293b!important;font-size:34px!important;line-height:1.1}.summary-card span{color:#64748b!important;font-weight:600!important}.location-summary-content strong{font-size:22px!important}.location-summary-card .location-address{display:block;margin-top:6px;color:#64748b!important;font-size:13px!important}.main-card{margin:22px 0!important;border-radius:34px!important;background:rgba(255,255,255,.82)!important;border:1px solid rgba(255,255,255,.72)!important;box-shadow:0 20px 36px rgba(15,23,42,.07)!important;overflow:hidden;backdrop-filter:blur(12px)}.main-card :deep(.el-card__header){padding:22px 28px!important;background:transparent!important;border-bottom:1px solid #eef2ff!important}.card-head span,.main-card :deep(.el-card__header){color:#0f2b3d;font-size:22px;font-weight:900}.card-head{display:flex!important;justify-content:space-between!important;align-items:center!important;gap:14px!important}.activity-list{display:flex!important;flex-direction:column!important;gap:0!important}.activity-item{display:flex!important;justify-content:space-between!important;align-items:center!important;gap:18px!important;padding:20px 28px!important;border:none!important;border-bottom:1px solid #f0f4fe!important;border-radius:0!important;transition:.18s!important}.activity-item:hover{background:rgba(239,246,255,.62);transform:translateX(4px)}.activity-main{min-width:0;flex:1}.activity-title-row h3{margin:0!important;color:#1e293b!important;font-size:18px!important;font-weight:900!important}.muted{color:#64748b!important;margin:8px 0 0!important}.record-line{display:flex!important;gap:12px!important;flex-wrap:wrap!important;margin-top:10px!important;color:#2563eb!important;font-size:13px!important;font-weight:700!important}.activity-actions{display:flex!important;gap:10px!important;flex-wrap:wrap!important;justify-content:flex-end!important}.motivation-strip{margin:24px 0 0;padding:16px 28px;border-radius:999px;background:#0f172a;color:#fff;display:flex;align-items:center;justify-content:space-between;gap:14px;flex-wrap:wrap;box-shadow:0 0 0 0 rgba(59,130,246,.45);animation:pulseGlow 3s infinite}.motivation-strip strong{padding:8px 18px;border-radius:999px;background:#334155}@keyframes pulseGlow{0%{box-shadow:0 0 0 0 rgba(59,130,246,.45)}70%{box-shadow:0 0 0 12px rgba(59,130,246,0)}100%{box-shadow:0 0 0 0 rgba(59,130,246,0)}}@media(max-width:900px){.attendance-check{padding:22px 14px 42px!important}.hero-card,.activity-item{flex-direction:column!important;align-items:flex-start!important}.summary-card{min-height:auto}.activity-actions{justify-content:flex-start!important}}
</style>
