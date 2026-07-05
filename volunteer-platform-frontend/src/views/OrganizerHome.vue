<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { statOrganizer } from '@/api/stat'
import ExportRecordDialog from '@/components/ExportRecordDialog.vue'

const router = useRouter()
const exportVisible = ref(false)

const panel = reactive({
  myActivities: 6,
  recruiting: 2,
  ended: 4,
  totalSignups: 186,
})

/**
 * 函数说明：`load` 用于读取或加载业务数据，供页面展示或后续逻辑使用。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function load() {
  try {
    const data = await statOrganizer()
    if (data && typeof data === 'object') Object.assign(panel, data)
  } catch {
    /* 演示数据 */
  }
}

/**
 * 函数说明：`go` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `path`、`query` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function go(path, query) {
  if (query && Object.keys(query).length) router.push({ path, query })
  else router.push(path)
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <h1 class="page-title">负责人工作台</h1>
    <el-row :gutter="16" class="dash">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="tile">
          <el-statistic title="我发布的活动" :value="panel.myActivities" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="tile">
          <el-statistic title="招募中" :value="panel.recruiting" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="tile">
          <el-statistic title="已结束" :value="panel.ended" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="tile">
          <el-statistic title="累计报名人数" :value="panel.totalSignups" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="quick">
      <template #header>快捷入口</template>
      <el-space wrap size="large">
        <el-button type="primary" size="large" @click="go('/organizer/publish')">发布活动</el-button>
        <el-button size="large" @click="go('/organizer/signup-manage')">管理报名</el-button>
        <el-button size="large" @click="go('/organizer/attendance', { activityId: 1 })">签到与时长</el-button>
        <el-button size="large" @click="exportVisible = true">导出记录</el-button>
        <el-button size="large" @click="router.push('/activities')">浏览全部活动</el-button>
      </el-space>
      <p class="hint">管理报名展示所有审核通过的学生及其参加的活动；签到管理可按活动筛选查看。</p>
    </el-card>
    <ExportRecordDialog v-model:visible="exportVisible" role="organizer" />
  </div>
</template>

<style scoped>
.dash {
  margin-bottom: 16px;
}

.tile {
  border-radius: 12px;
  margin-bottom: 16px;
}

.quick {
  border-radius: 12px;
}

.hint {
  margin: 16px 0 0;
  font-size: 13px;
  color: var(--vp-muted);
}
</style>
