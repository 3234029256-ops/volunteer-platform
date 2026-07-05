<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { exportVolunteerRecords } from '@/api/export'

const props = defineProps({
  role: { type: String, default: 'student' },
})

const visible = defineModel('visible', { type: Boolean, default: false })
const loading = ref(false)
const form = reactive({
  format: 'excel',
  range: [],
  fields: ['basic', 'activity', 'attendance', 'hours', 'audit'],
  activityId: '',
  college: '',
  activityTypeId: '',
})

/**
 * 函数说明：`fileNameFrom` 用于完成当前模块中的业务处理逻辑。
 * 输入：参数 `headers` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function fileNameFrom(headers) {
  const disposition = headers?.['content-disposition'] || ''
  const match = disposition.match(/filename\*=UTF-8''([^;]+)/)
  return match ? decodeURIComponent(match[1]) : `志愿服务记录.${form.format === 'pdf' ? 'html' : 'csv'}`
}

/**
 * 函数说明：`submit` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function submit() {
  loading.value = true
  try {
    const res = await exportVolunteerRecords({
      format: form.format,
      startDate: form.range?.[0],
      endDate: form.range?.[1],
      fields: form.fields,
      activityId: form.activityId || undefined,
      college: form.college || undefined,
      activityTypeId: form.activityTypeId || undefined,
    })
    const blob = res instanceof Blob ? res : new Blob([res?.data || res])
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = fileNameFrom(res?.headers)
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
    ElMessage.success('导出完成')
    visible.value = false
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="导出志愿服务记录" width="560px" destroy-on-close>
    <el-form :model="form" label-width="92px">
      <el-form-item label="导出格式">
        <el-radio-group v-model="form.format">
          <el-radio-button label="excel">Excel/CSV</el-radio-button>
          <el-radio-button label="pdf">PDF打印版</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker
          v-model="form.range"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="导出内容">
        <el-checkbox-group v-model="form.fields">
          <el-checkbox label="basic">基本信息</el-checkbox>
          <el-checkbox label="activity">活动信息</el-checkbox>
          <el-checkbox label="attendance">签到信息</el-checkbox>
          <el-checkbox label="hours">服务时长</el-checkbox>
          <el-checkbox label="audit">审核信息</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <template v-if="role !== 'student'">
        <el-form-item label="活动ID">
          <el-input v-model="form.activityId" placeholder="可选，指定活动" />
        </el-form-item>
      </template>
      <template v-if="role === 'admin'">
        <el-form-item label="学院">
          <el-input v-model="form.college" placeholder="可选，按学院筛选" />
        </el-form-item>
        <el-form-item label="活动类型ID">
          <el-input v-model="form.activityTypeId" placeholder="可选，按活动类型筛选" />
        </el-form-item>
      </template>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">确认导出</el-button>
    </template>
  </el-dialog>
</template>
