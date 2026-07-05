<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getUserInfo, updateUser } from '@/api/user'
import { useUserStore } from '@/store/user'
import ExportRecordDialog from '@/components/ExportRecordDialog.vue'
import MySignup from './MySignup.vue'
import VolunteerArchive from './VolunteerArchive.vue'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const profile = reactive({ username: '', real_name: '', phone: '', college: '', major: '', skill_tags: '' })
const dialogVisible = ref(false)
const exportVisible = ref(false)
const saving = ref(false)
const form = reactive({ ...profile })

/**
 * 函数说明：`normalizeUserInfo` 用于把原始数据转换为页面或接口需要的统一格式。
 * 输入：参数 `user` 由调用方、页面表单、路由或接口回调传入。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回格式化后的数据给调用处继续渲染或提交。
 */
function normalizeUserInfo(user = {}) {
  const skillTags = user.skill_tags ?? user.skillTags ?? ''
  return {
    ...user,
    skill_tags: skillTags,
    skillTags,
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
    const u = await getUserInfo()
    Object.assign(profile, normalizeUserInfo(u))
  } catch {
    Object.assign(profile, normalizeUserInfo(userStore.user || {}))
  } finally {
    loading.value = false
  }
}

/**
 * 函数说明：`openEdit` 用于完成当前模块中的业务处理逻辑。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：返回处理结果，或通过响应式变量、接口请求、页面提示体现执行结果。
 */
function openEdit() {
  Object.assign(form, normalizeUserInfo(profile))
  dialogVisible.value = true
}

/**
 * 函数说明：`saveProfile` 用于收集输入数据并提交新增或保存操作。
 * 输入：无显式参数，主要从页面响应式状态、路由参数、浏览器环境或接口回调中读取数据。
 * 功能：执行业务校验、数据处理、接口调用或页面状态更新。
 * 输出：通常更新页面响应式状态、弹出提示，或把请求结果返回给调用处。
 */
async function saveProfile() {
  saving.value = true
  try {
    const payload = {
      real_name: form.real_name,
      phone: form.phone,
      college: form.college,
      major: form.major,
      skill_tags: form.skill_tags ?? form.skillTags ?? '',
      skillTags: form.skill_tags ?? form.skillTags ?? '',
    }
    await updateUser(payload)
    const latest = normalizeUserInfo(await getUserInfo())
    Object.assign(profile, latest)
    Object.assign(form, latest)
    userStore.patchUser(latest)
    ElMessage.success('保存成功')
    dialogVisible.value = false
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page-shell student-center" v-loading="loading">
    <section class="profile-header">
      <div>
        <p class="eyebrow">VOLUNTEER PROFILE</p>
        <h1>我的志愿空间</h1>
        <p>汇总个人资料、报名活动、成长足迹与服务图表。</p>
      </div>
      <el-button class="profile-action-btn" type="primary" @click="openEdit">编辑资料</el-button>
    </section>

    <el-row :gutter="20" class="profile-grid">
      <el-col :xs="24" :lg="9">
        <el-card shadow="never" class="info-card full-height-card">
          <template #header>
            <div class="card-head"><span>基本信息</span><el-button class="profile-action-btn" type="primary" @click="openEdit">修改信息</el-button></div>
          </template>
          <div class="info-content">
            <div class="info-row"><span>学号/账号</span><strong>{{ profile.username || '-' }}</strong></div>
            <div class="info-row"><span>姓名</span><strong>{{ profile.real_name || '-' }}</strong></div>
            <div class="info-row"><span>手机号</span><strong>{{ profile.phone || '-' }}</strong></div>
            <div class="info-row"><span>学院</span><strong>{{ profile.college || '-' }}</strong></div>
            <div class="info-row"><span>专业</span><strong>{{ profile.major || '-' }}</strong></div>
            <div class="info-row"><span>个人特长</span><strong>{{ profile.skill_tags || profile.skillTags || '-' }}</strong></div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" class="enroll-card full-height-card signup-card">
          <template #header>
            <div class="card-head signup-head">
              <span>我的报名</span>
              <el-space wrap>
                <el-button type="success" plain @click="router.push('/student/attendance')">签到签退</el-button>
                <el-button class="profile-action-btn" type="primary" @click="router.push('/activities')">继续报名</el-button>
                <el-button @click="exportVisible = true">导出档案</el-button>
              </el-space>
            </div>
          </template>
          <div class="embedded-panel signup-panel"><MySignup embedded /></div>
        </el-card>
      </el-col>
    </el-row>

    <section class="archive-section">
      <div class="section-title-row">
        <div>
          <h2 class="section-title">志愿档案 · 成长足迹</h2>
          <p>服务时长、成长时间轴、足迹地图、志愿服务趋势与服务类型图表。</p>
        </div>
        <el-button @click="exportVisible = true">导出档案记录</el-button>
      </div>
      <div class="embedded-panel archive-panel"><VolunteerArchive /></div>
    </section>

    <el-dialog v-model="dialogVisible" title="修改个人信息" width="520px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="姓名"><el-input v-model="form.real_name" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="form.phone" maxlength="11" /></el-form-item>
        <el-form-item label="学院"><el-input v-model="form.college" /></el-form-item>
        <el-form-item label="专业"><el-input v-model="form.major" /></el-form-item>
        <el-form-item label="个人特长"><el-input v-model="form.skill_tags" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="例如：摄影、视频剪辑、沟通表达" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <ExportRecordDialog v-model:visible="exportVisible" role="student" />
  </div>
</template>

<style scoped>
.student-center{max-width:1400px}.profile-header{display:flex;justify-content:space-between;align-items:center;gap:18px;margin-bottom:24px;padding:30px 34px;border-radius:38px;background:rgba(255,255,255,.76);border:1px solid rgba(255,255,255,.72);box-shadow:0 22px 42px rgba(15,23,42,.08);backdrop-filter:blur(12px)}.eyebrow{margin:0 0 10px;color:#3b82f6;font-size:12px;font-weight:900;letter-spacing:2px}.profile-header h1{margin:0;font-size:clamp(34px,5vw,52px);font-weight:900;line-height:1.1;background:linear-gradient(125deg,#0f2b3d,#3b82f6);background-clip:text;-webkit-background-clip:text;color:transparent}.profile-header p{margin:10px 0 0;color:#64748b}.profile-grid{align-items:stretch;margin-bottom:24px}.full-height-card{height:100%}.info-card,.enroll-card{border-radius:32px!important;background:rgba(255,255,255,.78)!important;border:1px solid rgba(255,255,255,.72)!important;box-shadow:0 18px 34px rgba(15,23,42,.07)!important;backdrop-filter:blur(12px);overflow:hidden}.card-head,.section-title-row{display:flex;justify-content:space-between;align-items:center;gap:16px}.card-head span{color:#0f2b3d;font-size:20px;font-weight:900}.signup-head{flex-wrap:wrap}.signup-card :deep(.el-card__body){padding-top:0}.info-content{padding:4px 2px}.info-row{display:flex;gap:18px;padding:14px 0;border-bottom:1px solid #eef2ff}.info-row span{width:96px;flex:0 0 96px;color:#475569;font-weight:800}.info-row strong{min-width:0;color:#1e293b;font-weight:700}.archive-section{margin-top:26px}.section-title-row{margin-bottom:16px}.section-title{margin:0;color:#0f2b3d;font-size:28px;font-weight:900}.section-title-row p{margin:8px 0 0;color:#64748b}.embedded-panel{margin-top:14px}.embedded-panel :deep(.page-shell),.embedded-panel :deep(.archive){padding:0}.embedded-panel :deep(.page-title){display:none}.archive-panel{padding:22px;border-radius:34px;background:rgba(255,255,255,.78);border:1px solid rgba(255,255,255,.72);box-shadow:0 20px 36px rgba(15,23,42,.07);backdrop-filter:blur(12px)}.archive-panel :deep(.overview-card),.archive-panel :deep(.archive-card){border-radius:28px!important;background:rgba(255,255,255,.82)!important;border:1px solid rgba(255,255,255,.72)!important;box-shadow:0 14px 28px rgba(15,23,42,.06)!important}.archive-panel :deep(.trend-card),.archive-panel :deep(.archive-card:last-child){min-height:360px}@media(max-width:768px){.profile-header,.section-title-row{align-items:flex-start;flex-direction:column}.info-row{flex-direction:column;gap:4px}.info-row span{width:auto;flex:auto}.archive-panel{padding:14px}}

.profile-action-btn {
  min-width: 92px !important;
  height: 36px !important;
  padding: 0 18px !important;
  border: none !important;
  border-radius: 999px !important;
  color: #fff !important;
  font-weight: 800 !important;
  background: linear-gradient(95deg, #3b82f6, #8b5cf6) !important;
  box-shadow: 0 10px 22px rgba(59, 130, 246, 0.22) !important;
}

.profile-action-btn:hover,
.profile-action-btn:focus {
  color: #fff !important;
}

.profile-action-btn :deep(span) {
  color: #fff !important;
}
</style>
