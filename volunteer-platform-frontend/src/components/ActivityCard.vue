<script setup>
import { Location, Clock } from '@element-plus/icons-vue'

defineProps({
  title: { type: String, default: '' },
  timeRange: { type: String, default: '' },
  location: { type: String, default: '' },
  recruit: { type: [Number, String], default: '-' },
  signed: { type: [Number, String], default: '-' },
  status: { type: String, default: '' },
  cover: { type: String, default: '' },
})
</script>

<template>
  <el-card class="act-card" shadow="hover">
    <div class="act-card__body">
      <div class="cover" :style="cover ? { backgroundImage: `url(${cover})` } : undefined" />
      <div class="content">
        <h3 class="title">{{ title }}</h3>
        <p class="meta">
          <el-icon><Location /></el-icon> {{ location }}
        </p>
        <p class="meta">
          <el-icon><Clock /></el-icon> {{ timeRange }}
        </p>
        <div class="row">
          <span class="num">已报 {{ signed }} / 招募 {{ recruit }}</span>
          <el-tag
            v-if="status"
            size="small"
            :type="status === '报名中' ? 'success' : status === '进行中' ? 'warning' : 'info'"
          >
            {{ status }}
          </el-tag>
        </div>
      </div>
    </div>
  </el-card>
</template>

<style scoped>
.act-card {
  border-radius: 26px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.74);
}

.act-card__body {
  display: flex;
  gap: 16px;
}

.cover {
  width: 124px;
  min-height: 104px;
  border-radius: 20px;
  background:
    radial-gradient(circle at 72% 22%, rgba(255, 255, 255, 0.72), transparent 24%),
    linear-gradient(145deg, #dbeafe, #c4b5fd);
  background-size: cover;
  background-position: center;
  flex-shrink: 0;
  transition: transform 0.22s ease, filter 0.22s ease;
}

.act-card:hover .cover {
  transform: rotate(2deg) scale(1.04);
  filter: saturate(1.12);
}

.content {
  flex: 1;
  min-width: 0;
}

.title {
  margin: 0 0 8px;
  font-size: 17px;
  font-weight: 800;
  line-height: 1.35;
  color: #183153;
}

.meta {
  margin: 5px 0;
  font-size: 13px;
  color: var(--vp-muted);
  display: flex;
  align-items: center;
  gap: 4px;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
}

.num {
  font-size: 12px;
  color: var(--vp-muted);
  font-weight: 700;
}
</style>
