<script setup>
import { nextTick, onMounted, onUnmounted, ref, shallowRef, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  data: {
    type: Array,
    default: () => [],
  },
})

const chartRef = ref(null)
const chart = shallowRef(null)

/**
 * 函数说明：`medalType` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `index` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function medalType(index) {
  return ['warning', 'success', 'primary'][index] || 'info'
}

/**
 * 函数说明：`render` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function render() {
  if (!chartRef.value) return
  if (!chart.value) chart.value = echarts.init(chartRef.value)
  const rows = props.data || []
  chart.value.setOption({
    grid: { left: 68, right: 24, top: 16, bottom: 24 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', splitLine: { lineStyle: { type: 'dashed' } } },
    yAxis: {
      type: 'category',
      inverse: true,
      data: rows.map((x) => x.name || x.realName || '匿名'),
    },
    series: [
      {
        name: '志愿时长',
        type: 'bar',
        data: rows.map((x) => Number(x.totalHours || x.hours || 0)),
        barWidth: 16,
        itemStyle: {
          color: (p) => ['#f59e0b', '#10b981', '#3b82f6'][p.dataIndex] || '#14b8a6',
          borderRadius: [0, 8, 8, 0],
        },
      },
    ],
  })
}

/**
 * 函数说明：`resize` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function resize() {
  chart.value?.resize()
}

watch(() => props.data, async () => {
  await nextTick()
  render()
}, { deep: true })

onMounted(async () => {
  await nextTick()
  render()
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  window.removeEventListener('resize', resize)
  chart.value?.dispose()
})
</script>

<template>
  <el-card shadow="never" class="ranking-card">
    <template #header>
      <div class="ranking-head">
        <div>
          <span class="section-title">志愿时间排行榜</span>
          <p>按已确认志愿服务时长统计全站贡献值</p>
        </div>
        <el-tag type="success" effect="plain">TOP {{ data.length || 10 }}</el-tag>
      </div>
    </template>
    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <el-table :data="data" height="300" empty-text="暂无已确认服务时长记录">
          <el-table-column label="排名" width="76" align="center">
            <template #default="{ $index }">
              <el-tag :type="medalType($index)" round>{{ $index + 1 }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="志愿者" min-width="100" />
          <el-table-column prop="college" label="学院" min-width="140" show-overflow-tooltip />
          <el-table-column label="时长" width="96" align="right">
            <template #default="{ row }">{{ row.totalHours || 0 }} h</template>
          </el-table-column>
          <el-table-column prop="activityCount" label="活动" width="76" align="center" />
        </el-table>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div ref="chartRef" class="ranking-chart" />
      </el-col>
    </el-row>
  </el-card>
</template>

<style scoped>
.ranking-card {
  border-radius: 12px;
  margin-bottom: 16px;
}

.ranking-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.ranking-head p {
  margin: 6px 0 0;
  color: var(--vp-muted);
  font-size: 13px;
}

.section-title {
  font-size: 18px;
  font-weight: 700;
}

.ranking-chart {
  height: 300px;
  width: 100%;
}
</style>
