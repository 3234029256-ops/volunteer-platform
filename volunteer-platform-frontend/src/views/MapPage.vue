<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Location } from '@element-plus/icons-vue'
import { getActivityLocation, getMyActivityLocations, getRecruitingActivityLocations, getRouteOrigin } from '@/api/map'
import { listActivityTypes } from '@/api/activity'
import { demoActivityTypes } from '@/utils/demoData'

const AK = 'NckI4NGfxjFlRigmLpAGPWaCkYkOOu2i'
const CENTER = { lng: 110.359377, lat: 21.270708 }
const SEARCH_CITY = '湛江市'
const SEARCH_CITY_WITH_PROVINCE = '广东省湛江市'
const ADDRESS_FIELDS = ['address', 'location', 'placeName', 'venue']
const PLACE_ALIASES = {
  图书馆: '湛江科技学院图书馆',
  操场: '湛江科技学院操场',
  田径场: '湛江科技学院田径场',
  体育馆: '湛江科技学院体育馆',
  教学楼: '湛江科技学院教学楼',
  实验楼: '湛江科技学院实验楼',
  南门: '湛江科技学院南门',
  北门: '湛江科技学院北门',
  食堂: '湛江科技学院食堂',
  宿舍: '湛江科技学院宿舍',
}
const route = useRoute()
const router = useRouter()
const mapRef = ref()
const loading = ref(false)
const mapError = ref('')
const activities = ref([])
const activityTypes = ref([])
const selectedTypeId = ref(null)
const active = ref()
const scope = ref('joined')
const routeTargets = ref([])
const selectedActivityIds = ref([])
const navigationStarted = ref(false)
const origin = ref({ name: '学校出发点' })
const routeInfo = ref()
const map = shallowRef()
const routeLine = shallowRef()
const routeSearches = shallowRef([])
const markers = shallowRef([])
const originMarker = shallowRef(null)
const infoOverlays = shallowRef({})
const originInfoOverlay = shallowRef(null)
const originInfoVisible = ref(false)
const cache = new Map()

const scopeOptions = [{ label: '已报名地点', value: 'joined' }, { label: '报名中全部地点', value: 'recruiting' }]
const targetIds = computed(() => routeTargets.value.map((item) => item.activityId))
const typeFilters = computed(() => [{ id: null, name: '全部' }, ...activityTypes.value.map((item) => ({
  id: item.id ?? item.typeId ?? item.type_id,
  name: item.type_name || item.typeName || item.name || '未分类',
}))])
const selectedType = computed(() => typeFilters.value.find((item) => String(item.id) === String(selectedTypeId.value)))
const activityKeyword = ref('')
const currentScopeLabel = computed(() => scopeOptions.find((item) => item.value === scope.value)?.label || '当前地点')
const filteredActivities = computed(() => {
  if (scope.value !== 'recruiting' || !selectedTypeId.value) return activities.value
  const typeName = selectedType.value?.name
  return activities.value.filter((item) => {
    const itemTypeId = item.typeId ?? item.type_id
    const itemTypeName = item.typeName || item.type_name
    return String(itemTypeId ?? '') === String(selectedTypeId.value) || (!!typeName && itemTypeName === typeName)
  })
})
const searchedActivities = computed(() => {
  const keyword = activityKeyword.value.trim().toLowerCase()
  if (!keyword) return filteredActivities.value
  return filteredActivities.value.filter((item) => String(item.title || '').toLowerCase().includes(keyword))
})

/**
 * 函数说明：`getTypeName` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `typeId`、`fallback` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
function getTypeName(typeId, fallback = '未分类') {
  const type = activityTypes.value.find((item) => String(item.id ?? item.typeId ?? item.type_id) === String(typeId))
  return type?.type_name || type?.typeName || type?.name || fallback
}
/**
 * 函数说明：`normalizeActivityTypeInfo` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeActivityTypeInfo(item) {
  const typeId = item?.typeId ?? item?.type_id
  return {
    ...item,
    typeId,
    type_id: typeId,
    typeName: getTypeName(typeId, item?.typeName || item?.type_name || '未分类'),
  }
}
/**
 * 函数说明：`normalizeActivityList` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `list` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeActivityList(list) {
  return Array.isArray(list) ? list.map(normalizeActivityTypeInfo) : []
}
/**
 * 函数说明：`activityTypeName` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityTypeName(item) {
  return getTypeName(item?.typeId ?? item?.type_id, item?.typeName || item?.type_name || '未分类')
}
/**
 * 函数说明：`loadActivityTypes` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function loadActivityTypes() {
  try {
    const data = await listActivityTypes()
    activityTypes.value = Array.isArray(data) ? data : []
  } catch {
    activityTypes.value = [...demoActivityTypes]
  }
}
/**
 * 函数说明：`selectTypeFilter` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `typeId` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function selectTypeFilter(typeId) {
  selectedTypeId.value = typeId
  active.value = searchedActivities.value[0]
  routeTargets.value = []
  selectedActivityIds.value = []
  navigationStarted.value = false
  routeInfo.value = null
  clearRoute()
  renderMarkers()
}
/**
 * 函数说明：`getRawAddress` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回接口数据或处理后的结果给页面/调用函数使用。
 */
function getRawAddress(item) {
  return ADDRESS_FIELDS.map((field) => String(item?.[field] || '').trim()).find(Boolean) || ''
}
/**
 * 函数说明：`buildAddressQueries` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `address` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function buildAddressQueries(address) {
  const text = String(address || '').trim()
  if (!text) return []
  const compactText = text.replace(/\s+/g, '')
  const matchedAlias = PLACE_ALIASES[compactText] || Object.entries(PLACE_ALIASES).find(([key]) => compactText.includes(key))?.[1]
  const withoutProvince = text.replace(/^广东省?/, '')
  const withoutCity = text.replace(/^广东省?湛江市?/, '').replace(/^湛江市?/, '')
  const candidates = [
    text,
    matchedAlias,
    withoutProvince,
    withoutCity,
    /湛江|广东/.test(text) ? text : `${SEARCH_CITY}${text}`,
    /广东/.test(text) ? text : `${SEARCH_CITY_WITH_PROVINCE}${withoutCity || text}`,
  ]
  return Array.from(new Set(candidates.map((item) => String(item || '').trim()).filter(Boolean)))
}
/**
 * 函数说明：`place` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function place(item) { return getRawAddress(item) }
/**
 * 函数说明：`fmtTime` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `v` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fmtTime(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '时间待定' }
/**
 * 函数说明：`fmtDistance` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `v` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fmtDistance(v) { return Number(v) > 0 ? Number(v) >= 1000 ? `${(Number(v) / 1000).toFixed(1)} 公里` : `${Math.round(Number(v))} 米` : '-' }
/**
 * 函数说明：`fmtDuration` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `v` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fmtDuration(v) {
  if (typeof v === 'string' && v.trim()) return v
  const m = Math.round(Number(v) / 60)
  if (!Number.isFinite(m) || m <= 0) return '-'
  return m < 60 ? `${m} 分钟` : `${Math.floor(m / 60)} 小时${m % 60 ? ` ${m % 60} 分钟` : ''}`
}
/**
 * 函数说明：`loadBMap` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function loadBMap() {
  if (window.BMap?.Map) return Promise.resolve(window.BMap)
  if (window.__bmapPromise) return window.__bmapPromise
  window.__bmapPromise = new Promise((resolve, reject) => {
    const callbackName = '__initBaiduMapForVolunteer'
    window[callbackName] = () => {
      window.BMap?.Map ? resolve(window.BMap) : reject(new Error('百度地图初始化失败'))
      delete window[callbackName]
    }
    const script = document.createElement('script')
    script.src = `https://api.map.baidu.com/api?v=3.0&ak=${AK}&callback=${callbackName}`
    script.onerror = () => reject(new Error('百度地图加载失败'))
    document.head.appendChild(script)
  })
  return window.__bmapPromise
}
/**
 * 函数说明：`geocodeAddressPoint` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `query` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function geocodeAddressPoint(query) {
  return new Promise((resolve) => {
    const geocoder = new window.BMap.Geocoder()
    geocoder.getPoint(query, (point) => resolve(point || null), SEARCH_CITY)
  })
}
/**
 * 函数说明：`localSearchAddressPoint` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `query` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function localSearchAddressPoint(query) {
  return new Promise((resolve) => {
    const local = new window.BMap.LocalSearch(SEARCH_CITY, {
      onSearchComplete: (results) => {
        if (local.getStatus() !== window.BMAP_STATUS_SUCCESS || !results?.getCurrentNumPois?.()) {
          resolve(null)
          return
        }
        resolve(results.getPoi(0)?.point || null)
      },
    })
    local.search(query)
  })
}
/**
 * 函数说明：`searchAddressPoint` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `address` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function searchAddressPoint(address) {
  const queries = buildAddressQueries(address)
  for (const query of queries) {
    const point = await geocodeAddressPoint(query)
    if (point) {
      console.info('[MapPage] Geocoder 地址解析成功', address, query, point)
      return point
    }
  }
  for (const query of queries) {
    const point = await localSearchAddressPoint(query)
    if (point) {
      console.info('[MapPage] LocalSearch 地址检索成功', address, query, point)
      return point
    }
  }
  console.warn('[MapPage] 地址检索失败', address, queries)
  return null
}
/**
 * 函数说明：`resolvePointByAddress` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：参数 `address` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function resolvePointByAddress(address) {
  const text = String(address || '').trim()
  if (!text || !window.BMap) return null
  const key = buildAddressQueries(text).join('|').replace(/\s+/g, '')
  if (cache.has(key)) return cache.get(key)
  const point = await searchAddressPoint(text)
  if (!point) return null
  const result = { lng: point.lng, lat: point.lat }
  cache.set(key, result)
  return result
}
/**
 * 函数说明：`resolvePoint` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function resolvePoint(item) {
  return resolvePointByAddress(place(item))
}
/**
 * 函数说明：`initMap` 用于处理地图、定位、地址或坐标相关数据。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function initMap() {
  if (map.value || !mapRef.value) return
  try {
    const BMap = await loadBMap()
    map.value = new BMap.Map(mapRef.value)
    map.value.centerAndZoom(new BMap.Point(CENTER.lng, CENTER.lat), 13)
    map.value.enableScrollWheelZoom(true)
    map.value.addControl(new BMap.ScaleControl())
    map.value.addControl(new BMap.NavigationControl())
    mapError.value = ''
  } catch (e) {
    mapError.value = e?.message || '百度地图初始化失败'
    throw e
  }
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
    await loadActivityTypes()
    origin.value = await getRouteOrigin().catch(() => ({ name: '学校出发点' }))
    if (route.query.activityId) {
      const item = await getActivityLocation(route.query.activityId)
      activities.value = item ? normalizeActivityList([item]) : []
    } else {
      if (scope.value !== 'recruiting') selectedTypeId.value = null
      const list = scope.value === 'recruiting' ? await getRecruitingActivityLocations() : await getMyActivityLocations()
      activities.value = normalizeActivityList(list)
    }
    active.value = null
    routeTargets.value = []
    selectedActivityIds.value = []
    navigationStarted.value = false
    routeInfo.value = null
  } finally {
    loading.value = false
  }
  await nextTick()
  try {
    await initMap()
  } catch {
    return
  }
  await renderMarkers()
}
/**
 * 函数说明：`clearRoute` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function clearRoute() {
  routeSearches.value.forEach((item) => item?.clearResults?.())
  routeSearches.value = []
  if (routeLine.value) map.value?.removeOverlay(routeLine.value)
  routeLine.value = null
}
/**
 * 函数说明：`clearMarkers` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function clearMarkers() {
  removeInfoOverlays()
  removeOriginInfoOverlay()
  map.value?.clearOverlays?.()
  markers.value = []
  originMarker.value = null
  routeLine.value = null
  routeSearches.value = []
  infoOverlays.value = {}
  originInfoOverlay.value = null
  originInfoVisible.value = false
}
/**
 * 函数说明：`renderOriginMarker` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `viewPoints` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function renderOriginMarker(viewPoints) {
  const originName = String(origin.value?.name || '').trim()
  if (!originName || originName === '学校出发点') return
  const p = await resolvePointByAddress(originName)
  if (!p) return
  const bp = new window.BMap.Point(p.lng, p.lat)
  const icon = new window.BMap.Symbol(window.BMap_Symbol_SHAPE_POINT, {
    scale: 1.6,
    fillColor: '#16a34a',
    fillOpacity: 1,
    strokeColor: '#ffffff',
    strokeWeight: 3,
  })
  originMarker.value = new window.BMap.Marker(bp, { icon })
  originMarker.value.setTitle(`当前位置：${originName}`)
  originMarker.value.addEventListener('click', () => toggleOriginInfo(originName, bp))
  map.value.addOverlay(originMarker.value)
  showOriginInfo(originName, bp)
  viewPoints.push(bp)
}
/**
 * 函数说明：`renderMarkers` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function renderMarkers() {
  if (!map.value || !window.BMap) return
  clearMarkers()
  const viewPoints = []
  await renderOriginMarker(viewPoints)
  let activityPointCount = 0
  const failedAddresses = []
  for (const item of searchedActivities.value) {
    const address = place(item)
    const p = await resolvePoint(item)
    if (!p) {
      failedAddresses.push(address || item.title || '未填写地址')
      continue
    }
    const bp = new window.BMap.Point(p.lng, p.lat)
    const marker = new window.BMap.Marker(bp)
    marker.addEventListener('click', () => toggleActivityInfo(item, bp))
    map.value.addOverlay(marker)
    markers.value.push(marker)
    showInfo(item, bp)
    viewPoints.push(bp)
    activityPointCount += 1
  }
  mapError.value = searchedActivities.value.length && !activityPointCount ? `未根据活动地址名称检索到位置：${failedAddresses.join('、')}。请补全更详细的活动地址` : ''
  if (viewPoints.length) map.value.setViewport(viewPoints, { margins: [130, 430, 260, 100] })
}
/**
 * 函数说明：`hideUnselectedInfoOverlays` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function hideUnselectedInfoOverlays() {
  Object.entries(infoOverlays.value).forEach(([key, overlay]) => {
    if (!selectedActivityIds.value.includes(key)) map.value?.removeOverlay(overlay)
  })
  infoOverlays.value = Object.fromEntries(Object.entries(infoOverlays.value).filter(([key]) => selectedActivityIds.value.includes(key)))
}
/**
 * 函数说明：`removeInfoOverlays` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function removeInfoOverlays() {
  Object.values(infoOverlays.value).forEach((overlay) => map.value?.removeOverlay(overlay))
  infoOverlays.value = {}
}
/**
 * 函数说明：`createInfoOverlay` 用于收集输入数据并提交新增或保存操作。
 * 输入：参数 `html`、`bp`、`onReady`、`className` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function createInfoOverlay(html, bp, onReady, className = 'map-info-overlay') {
  /**
   * 函数说明：`VolunteerInfoOverlay` 用于完成当前模块中的业务处理逻辑。
   * 输入：参数 `point` 由调用方、页面表单、路由或接口回调传入。
   * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
   * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
   */
  function VolunteerInfoOverlay(point) { this._point = point }
  VolunteerInfoOverlay.prototype = new window.BMap.Overlay()
  VolunteerInfoOverlay.prototype.initialize = function initialize(mapInstance) {
    this._map = mapInstance
    const div = document.createElement('div')
    div.className = className
    div.innerHTML = html
    div.addEventListener('click', (event) => event.stopPropagation())
    mapInstance.getPanes().labelPane.appendChild(div)
    this._div = div
    onReady?.(div)
    return div
  }
  VolunteerInfoOverlay.prototype.draw = function draw() {
    const pixel = this._map.pointToOverlayPixel(this._point)
    this._div.style.left = `${pixel.x}px`
    this._div.style.top = `${pixel.y}px`
  }
  return new VolunteerInfoOverlay(bp)
}
/**
 * 函数说明：`activityInfoKey` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function activityInfoKey(item) { return String(item.activityId ?? item.id ?? item.title ?? '') }
/**
 * 函数说明：`removeActivityInfo` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function removeActivityInfo(item) {
  const key = activityInfoKey(item)
  const overlay = infoOverlays.value[key]
  if (!overlay) return
  map.value?.removeOverlay(overlay)
  const next = { ...infoOverlays.value }
  delete next[key]
  infoOverlays.value = next
}
/**
 * 函数说明：`showInfo` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item`、`bp` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function showInfo(item, bp) {
  if (!map.value || !window.BMap) return
  const key = activityInfoKey(item)
  if (infoOverlays.value[key]) return
  const html = `<div class="info"><b>${item.title || '活动地点'}</b><p>${place(item)}</p><em>${fmtTime(item.startTime)}</em><button data-id="${item.activityId}">查看详情</button></div>`
  const overlay = createInfoOverlay(html, bp, (el) => {
    el.querySelector('button')?.addEventListener('click', () => router.push(`/activities/${item.activityId}`))
  })
  infoOverlays.value = { ...infoOverlays.value, [key]: overlay }
  map.value.addOverlay(overlay)
}
/**
 * 函数说明：`toggleActivityInfo` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item`、`bp` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function toggleActivityInfo(item, bp) {
  active.value = item
  selectActivity(item, bp)
}
/**
 * 函数说明：`focusActivity` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item`、`bp` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function focusActivity(item, bp) {
  active.value = item
  map.value.panTo(bp)
}
/**
 * 函数说明：`removeOriginInfoOverlay` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function removeOriginInfoOverlay() {
  if (originInfoOverlay.value) map.value?.removeOverlay(originInfoOverlay.value)
  originInfoOverlay.value = null
  originInfoVisible.value = false
}
/**
 * 函数说明：`showOriginInfo` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `originName`、`bp` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function showOriginInfo(originName, bp) {
  if (!map.value || !window.BMap) return
  removeOriginInfoOverlay()
  const html = `<div class="info origin-info"><b>用户当前位置</b><p>${originName}</p></div>`
  originInfoOverlay.value = createInfoOverlay(html, bp, null, 'origin-map-info-overlay')
  originInfoVisible.value = true
  map.value.addOverlay(originInfoOverlay.value)
}
/**
 * 函数说明：`toggleOriginInfo` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `originName`、`bp` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function toggleOriginInfo(originName, bp) {
  if (originInfoVisible.value) {
    removeOriginInfoOverlay()
    return
  }
  showOriginInfo(originName, bp)
}
/**
 * 函数说明：`removeTarget` 用于根据指定记录执行删除、移除或取消操作。
 * 输入：参数 `item` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
function removeTarget(item) {
  routeTargets.value = routeTargets.value.filter((target) => target.activityId !== item.activityId)
  selectedActivityIds.value = selectedActivityIds.value.filter((id) => id !== activityInfoKey(item))
  removeActivityInfo(item)
  if (active.value?.activityId === item.activityId) active.value = routeTargets.value[routeTargets.value.length - 1] || null
  if (!routeTargets.value.length) {
    navigationStarted.value = false
    routeInfo.value = null
    clearRoute()
    renderMarkers()
    return
  }
  if (navigationStarted.value) planRoute()
}
/**
 * 函数说明：`selectActivity` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `item`、`knownPoint` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function selectActivity(item, knownPoint) {
  active.value = item
  const key = activityInfoKey(item)
  if (!selectedActivityIds.value.includes(key)) selectedActivityIds.value = [...selectedActivityIds.value, key]
  if (!targetIds.value.includes(item.activityId)) routeTargets.value = [...routeTargets.value, item]
  hideUnselectedInfoOverlays()
  const p = knownPoint ? { lng: knownPoint.lng, lat: knownPoint.lat } : await resolvePoint(item)
  if (p) {
    const bp = knownPoint || new window.BMap.Point(p.lng, p.lat)
    map.value.centerAndZoom(bp, 16)
    showInfo(item, bp)
  }
  if (navigationStarted.value) await planRoute()
}
/**
 * 函数说明：`cleanText` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `v` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function cleanText(v) { return String(v || '').replace(/<[^>]+>/g, '').trim() }
/**
 * 函数说明：`parseRoutePlan` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `plan` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function parseRoutePlan(plan) {
  if (!plan) return { distance: 0, duration: 0, durationText: '', steps: [] }
  let distance = Number(plan.getDistance?.(false)) || 0
  let duration = Number(plan.getDuration?.(false)) || 0
  let durationText = cleanText(plan.getDuration?.(true))
  const steps = []
  for (let i = 0; i < plan.getNumRoutes(); i += 1) {
    const route = plan.getRoute(i)
    distance = distance || route?.getDistance?.(false) || 0
    duration = duration || route?.getDuration?.(false) || 0
    durationText = durationText || cleanText(route?.getDuration?.(true))
    for (let j = 0; j < (route?.getNumSteps?.() || 0); j += 1) {
      const step = route.getStep(j)
      const text = cleanText(step?.getDescription?.(false))
      if (text) steps.push(text)
    }
  }
  return { distance, duration, durationText, steps }
}
/**
 * 函数说明：`searchRoute` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `RouteClass`、`startPoint`、`endPoint`、`label` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function searchRoute(RouteClass, startPoint, endPoint, label) {
  return new Promise((resolve) => {
    const routeSearchInstance = new RouteClass(map.value, {
      renderOptions: { map: map.value, autoViewport: true },
      onSearchComplete: (results) => {
        if (routeSearchInstance.getStatus() !== window.BMAP_STATUS_SUCCESS) {
          resolve(null)
          return
        }
        const plan = results.getPlan(0)
        const parsed = parseRoutePlan(plan)
        routeSearches.value.push(routeSearchInstance)
        resolve({
          label,
          totalDistance: parsed.distance,
          totalDuration: parsed.duration,
          totalDurationText: parsed.durationText,
          steps: parsed.steps,
        })
      },
    })
    routeSearchInstance.search(startPoint, endPoint)
  })
}
/**
 * 函数说明：`startNavigation` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function startNavigation() {
  if (!routeTargets.value.length) {
    routeInfo.value = { steps: ['请先点击一个或多个活动地点，再开始导航。'] }
    return
  }
  navigationStarted.value = true
  await planRoute()
}
/**
 * 函数说明：`planRoute` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
async function planRoute() {
  if (!routeTargets.value.length) { routeInfo.value = null; return }
  const startAddress = String(origin.value?.name || '').trim()
  if (!startAddress) {
    routeInfo.value = { steps: ['起点学校为空，无法规划路线。'] }
    return
  }
  routeInfo.value = { steps: ['路线计算中...'] }
  clearRoute()

  const originPoint = await resolvePointByAddress(startAddress)
  if (!originPoint) {
    routeInfo.value = { steps: ['起点学校无法定位，请在个人资料中填写具体学校校区名称。'] }
    return
  }

  let currentAddress = startAddress
  let currentPoint = new window.BMap.Point(originPoint.lng, originPoint.lat)
  let totalDistance = 0
  let totalDuration = 0
  const segmentSteps = []
  const failedTargets = []

  for (let i = 0; i < routeTargets.value.length; i += 1) {
    const item = routeTargets.value[i]
    const nextAddress = place(item)
    const nextPointData = await resolvePoint(item)
    if (!nextAddress || !nextPointData) {
      failedTargets.push(item.title || nextAddress || `第 ${i + 1} 个目的地`)
      continue
    }
    const nextPoint = new window.BMap.Point(nextPointData.lng, nextPointData.lat)
    const result = await searchRoute(window.BMap.DrivingRoute, currentPoint, nextPoint, `第 ${i + 1} 段驾车路线`)
    if (!result) {
      failedTargets.push(item.title || nextAddress)
      continue
    }
    totalDistance += Number(result.totalDistance) || 0
    totalDuration += Number(result.totalDuration) || 0
    segmentSteps.push(`第 ${i + 1} 段：${currentAddress} → ${nextAddress}，${fmtDistance(result.totalDistance)}，约 ${result.totalDurationText || fmtDuration(result.totalDuration)}`)
    segmentSteps.push(...result.steps.map((step) => `  ${step}`))
    currentAddress = nextAddress
    currentPoint = nextPoint
  }

  if (!segmentSteps.length) {
    routeInfo.value = { steps: ['路线规划失败，但地图标点已根据地点名称显示。请检查起点学校或活动地址是否具体到校区、门口、道路。'] }
    return
  }
  routeInfo.value = {
    totalDistance,
    totalDuration,
    totalDurationText: fmtDuration(totalDuration),
    steps: failedTargets.length ? [...segmentSteps, `未成功规划：${failedTargets.join('、')}`] : segmentSteps,
  }
}
/**
 * 函数说明：`drawRoute` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `path` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function drawRoute(path) {
  if (!map.value || !Array.isArray(path) || path.length < 2) return
  if (routeLine.value) map.value.removeOverlay(routeLine.value)
  const points = path.map((p) => new window.BMap.Point(Number(p.lng), Number(p.lat))).filter((p) => Number.isFinite(p.lng) && Number.isFinite(p.lat))
  routeLine.value = new window.BMap.Polyline(points, { strokeColor: '#1677ff', strokeWeight: 6, strokeOpacity: 0.85 })
  map.value.addOverlay(routeLine.value)
  map.value.setViewport(points, { margins: [110, 430, 220, 80] })
}
watch(scope, () => { if (!route.query.activityId) load() })
watch(activityKeyword, () => {
  active.value = searchedActivities.value[0] || null
  routeTargets.value = routeTargets.value.filter((target) => searchedActivities.value.some((item) => item.activityId === target.activityId))
  selectedActivityIds.value = routeTargets.value.map(activityInfoKey)
  navigationStarted.value = false
  routeInfo.value = null
  clearRoute()
  renderMarkers()
})
onMounted(load)
onUnmounted(() => { map.value?.clearOverlays?.(); map.value = null })
</script>

<template>
  <div class="page" v-loading="loading">
    <div ref="mapRef" class="map"></div>
    <el-alert v-if="mapError" class="error" type="warning" :title="mapError" show-icon :closable="false" />
    <div class="title"><p>VOLUNTEER MAP</p><h1>志愿地图 · 探索身边的光</h1><span>点击活动地点，查看路线规划与活动详情。</span></div>
    <aside class="side"><el-card class="panel"><template #header><div class="head"><div><b>活动地点</b><p>{{ searchedActivities.length }} / {{ filteredActivities.length }} 个活动</p></div><el-icon><Location /></el-icon></div></template><el-segmented v-model="scope" :options="scopeOptions" block class="switch" /><el-input v-model="activityKeyword" class="activity-search" clearable :placeholder="`搜索${currentScopeLabel}中的活动名称`" /><div v-if="scope === 'recruiting'" class="type-filter"><button v-for="type in typeFilters" :key="type.id ?? 'all'" type="button" class="type-pill" :class="{ active: selectedTypeId === type.id }" @click="selectTypeFilter(type.id)">#{{ type.name }}</button></div><el-empty v-if="!searchedActivities.length" :description="activityKeyword ? '未找到匹配活动' : '暂无可展示活动'" :image-size="70" /><el-scrollbar v-else><div v-for="item in searchedActivities" :key="item.activityId" class="item" :class="{ active: active?.activityId === item.activityId }" @click="selectActivity(item)"><b>{{ item.title }}</b><span>{{ item.address || item.location }}</span><em>{{ fmtTime(item.startTime) }}</em><small class="type-name">#{{ activityTypeName(item) }}</small><small v-if="targetIds.includes(item.activityId)">当前导航目标</small></div></el-scrollbar></el-card></aside>
    <section class="route"><el-card class="panel"><template #header><div class="head"><div><b>地图路线规划</b><p>起点：{{ origin.name }}</p></div><div class="route-actions"><el-button size="small" @click="load">刷新</el-button><el-button size="small" type="primary" :disabled="!routeTargets.length" @click="startNavigation">开始导航</el-button></div></div></template><template v-if="routeTargets.length"><div class="stats"><div><b>{{ navigationStarted ? fmtDistance(routeInfo?.totalDistance) : '-' }}</b><span>总距离</span></div><div><b>{{ navigationStarted ? (routeInfo?.totalDurationText || fmtDuration(routeInfo?.totalDuration)) : '-' }}</b><span>预计耗时</span></div><div><b>{{ routeTargets.length }}</b><span>目标</span></div></div><div class="steps"><div class="target-tags"><el-tag v-for="item in routeTargets" :key="item.activityId" closable type="success" @close.stop="removeTarget(item)">{{ item.title }}</el-tag></div><span v-if="!navigationStarted">已选择活动地点，点击“开始导航”后展示路线。</span><span v-for="s in navigationStarted ? (routeInfo?.steps || []) : []" :key="s">{{ s }}</span></div></template><el-empty v-else description="请选择活动" :image-size="76" /></el-card></section>
  </div>
</template>

<style scoped>
.page{position:relative;height:calc(100vh - 72px);min-height:620px;overflow:hidden;background:#e5eef7}.map{position:absolute;inset:0}.panel{border:0;border-radius:28px;background:rgba(255,255,255,.9);box-shadow:0 20px 36px rgba(15,23,42,.16);backdrop-filter:blur(14px)}.title{position:absolute;top:18px;left:24px;z-index:10;max-width:520px;padding:18px 22px;border-radius:28px;background:rgba(255,255,255,.84);box-shadow:0 18px 36px rgba(15,23,42,.12)}.title p{margin:0 0 6px;color:#3b82f6;font-size:12px;font-weight:900;letter-spacing:2px}.title h1{margin:0;color:#183153;font-size:30px}.title span,.head p,.item span,.item em{color:#64748b;font-size:13px}.side{position:absolute;top:0;right:0;bottom:0;z-index:10;width:25vw;min-width:320px;max-width:460px;padding:18px 18px 18px 0;box-sizing:border-box}.side .panel{height:100%;display:flex;flex-direction:column;overflow:hidden}.side .panel :deep(.el-card__body){flex:1;min-height:0;display:flex;flex-direction:column;overflow:hidden}.head{display:flex;align-items:center;justify-content:space-between;gap:12px}.route-actions{display:flex;align-items:center;gap:8px;flex-wrap:wrap}.switch{margin-bottom:10px}.activity-search{margin-bottom:12px}.type-filter{display:flex;flex-wrap:wrap;gap:8px;margin:0 0 12px;padding:2px 0 4px}.type-pill{border:0;border-radius:999px;padding:8px 14px;background:#f1f5f9;color:#334155;font-size:12px;font-weight:900;cursor:pointer;box-shadow:0 8px 18px rgba(15,23,42,.06);transition:.18s}.type-pill.active,.type-pill:hover{color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);box-shadow:0 12px 22px rgba(59,130,246,.22);transform:translateY(-2px)}.item{padding:12px;border-radius:18px;display:flex;flex-direction:column;gap:6px;cursor:pointer;border:1px solid #eef2ff;background:rgba(255,255,255,.72);transition:.18s}.item+.item{margin-top:8px}.item em{font-style:normal}.item.active,.item:hover{background:#f5f9ff;border-color:#bfdbfe;transform:translateY(-3px);box-shadow:0 12px 22px rgba(59,130,246,.12)}.item small{color:#2563eb;font-size:12px;font-weight:800}.item .type-name{align-self:flex-start;color:#7c3aed;background:#f3e8ff;border-radius:999px;padding:2px 8px}.route{position:absolute;left:24px;right:calc(25vw + 48px);bottom:18px;z-index:10;height:25vh;min-height:180px}.route .panel{height:100%;overflow:hidden}.route .panel :deep(.el-card__body){display:grid;grid-template-columns:1fr 1.2fr;gap:12px;overflow-y:auto;padding:16px}.stats,.steps{padding:14px;border:1px solid rgba(226,232,240,.78);border-radius:24px;background:rgba(248,250,252,.82)}.stats{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}.stats div{padding:16px 10px;border-radius:22px;text-align:center;background:linear-gradient(145deg,#eef2ff,#fff)}.stats b{display:block;color:#2563eb;font-size:21px}.stats span{color:#64748b;font-size:12px;font-weight:800}.steps{display:flex;flex-direction:column;gap:8px}.target-tags{display:flex;flex-wrap:wrap;gap:6px;margin-bottom:4px}.steps span{padding:9px 12px;border-radius:16px;background:#fff;color:#475569;font-size:12px;font-weight:700}.error{position:absolute;left:50%;top:50%;z-index:12;width:min(520px,calc(100vw - 48px));transform:translate(-50%,-50%)}:deep(.map-info-overlay),:deep(.origin-map-info-overlay){position:absolute;z-index:20;transform:translate(-50%,calc(-100% - 34px));pointer-events:auto}:deep(.origin-map-info-overlay){z-index:19}:deep(.info){position:relative;width:300px;max-width:calc(100vw - 56px);padding:22px 22px 20px;border-radius:32px;background:linear-gradient(145deg,#fff,#f8fafc);border:1px solid #eef2ff;box-shadow:0 22px 40px rgba(15,23,42,.16);line-height:1.6;text-align:left;overflow:hidden}:deep(.info::before){content:"";position:absolute;top:-54px;right:-48px;width:130px;height:130px;border-radius:50%;background:rgba(139,92,246,.12);pointer-events:none}:deep(.info::after){content:"";position:absolute;left:50%;bottom:-8px;width:18px;height:18px;transform:translateX(-50%) rotate(45deg);background:#f8fafc;border-right:1px solid #eef2ff;border-bottom:1px solid #eef2ff}:deep(.info b){position:relative;display:block;margin:0 0 10px;color:#1e293b;font-size:18px;font-weight:900;line-height:1.35}:deep(.info p){position:relative;margin:0 0 10px;color:#64748b;font-size:13px;line-height:1.65}:deep(.info em){position:relative;display:inline-flex;align-items:center;margin-bottom:14px;padding:5px 12px;border-radius:999px;background:#e2e8f0;color:#475569;font-size:12px;font-style:normal;font-weight:800}:deep(.info button){position:relative;width:100%;margin-top:2px;border:1.5px solid #3b82f6;border-radius:999px;padding:10px 16px;color:#2563eb;background:transparent;font-weight:900;cursor:pointer;transition:.18s}:deep(.info button:hover){color:#fff;background:linear-gradient(95deg,#3b82f6,#8b5cf6);box-shadow:0 12px 22px rgba(59,130,246,.22)}:deep(.origin-info){padding-bottom:22px}:deep(.origin-info b){color:#2563eb}:deep(.origin-info p){margin-bottom:0}@media(max-width:900px){.title{left:12px;right:12px}.side{top:145px;right:12px;bottom:290px;width:calc(100vw - 24px);padding:0}.route{left:12px;right:12px}.route .panel :deep(.el-card__body){grid-template-columns:1fr}:deep(.info){width:280px}}
</style>
