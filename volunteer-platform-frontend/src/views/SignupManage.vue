<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listAllApprovedSignups } from '@/api/signup'

const loading = ref(false)
const rows = ref([])
const total = computed(() => rows.value.length)

/**
 * 加载所有审核通过的报名记录（成功报名的学生）。
 * 管理员可查看全部，组织者仅可查看自己发布活动的报名记录。
 * 每条记录包含：学号、姓名、学院、联系方式、参加的活动名称。
 */
async function load() {
  loading.value = true
  try {
    const data = await listAllApprovedSignups()
    const list = data?.records ?? data?.list ?? data
    rows.value = Array.isArray(list) ? list : []
  } catch {
    rows.value = []
    ElMessage.warning('加载数据失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-shell">
    <div class="page-header">
      <h1 class="page-title">活动报名管理</h1>
      <p class="sub">成功报名的学生列表 · 共 <strong>{{ total }}</strong> 条记录</p>
    </div>

    <el-card shadow="never" class="table-card">
      <el-table
        v-loading="loading"
        :data="rows"
        stripe
        style="width: 100%"
        :header-cell-style="{
          background: '#f5f7fa',
          color: '#303133',
          fontWeight: 600,
          fontSize: '14px',
        }"
        :cell-style="{
          fontSize: '14px',
          color: '#606266',
        }"
        empty-text="暂无成功报名的学生记录"
        :default-sort="{ prop: 'signup_time', order: 'descending' }"
      >
        <el-table-column
          prop="student_no"
          label="学号"
          width="130"
          align="center"
        />
        <el-table-column
          prop="real_name"
          label="姓名"
          width="110"
          align="center"
        />
        <el-table-column
          prop="college"
          label="学院"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column
          prop="phone"
          label="联系方式"
          width="140"
          align="center"
        />
        <el-table-column
          label="参加的活动名称"
          min-width="260"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <el-tag type="success" size="small" effect="plain">
              {{ row.activity_title || '未命名活动' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          prop="signup_time"
          label="报名时间"
          width="180"
          align="center"
          sortable
        />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 8px;
}

.sub {
  color: #909399;
  font-size: 14px;
  margin: 0;
}

.sub strong {
  color: #409eff;
}

.table-card {
  border-radius: 8px;
  border: 1px solid #ebeef5;
}

.table-card :deep(.el-card__body) {
  padding: 20px;
}
</style>
