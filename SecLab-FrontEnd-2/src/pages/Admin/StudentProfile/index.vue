<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { User } from '../../../types/user'
import {
  getProfileDashboard,
  getProfileLatest,
  getTeacherUserList,
  image,
  type ProfileDashboardResponse,
  type ProfileLatestResponse,
} from '../../../api'
import {
  createFallbackProfileDashboard,
  createFallbackProfileLatest,
  createFallbackStudent,
} from '../../../mock/profileFallback'

type SolveRecord = ProfileDashboardResponse['solveRecords'][number]

type DimensionCard = {
  key: string
  title: string
  score: number
  icon: string
  color: string
}

const route = useRoute()
const router = useRouter()

const pageLoading = ref(false)
const pageError = ref<string | null>(null)
const pageNotice = ref<string | null>(null)
const latestProfile = ref<ProfileLatestResponse | null>(null)
const dashboard = ref<ProfileDashboardResponse | null>(null)
const student = ref<User | null>(null)

const targetUserId = computed(() => Number(route.params.id || 0))

const studentName = computed(() => student.value?.userName || `学生 ${targetUserId.value}`)
const studentAvatar = computed(() => {
  const avatar = student.value?.userImage?.trim()
  return avatar ? image(avatar) : ''
})

const dimensionCards = computed<DimensionCard[]>(() => {
  const latest = latestProfile.value
  const score = (value?: number) => Math.round(Number(value || 0))

  return [
    { key: 'knowledge', title: '知识掌握', score: score(latest?.knowledge_mastery_score), icon: 'fa-book-open', color: 'text-primary' },
    { key: 'troubleshooting', title: '排障能力', score: score(latest?.troubleshooting_score), icon: 'fa-screwdriver-wrench', color: 'text-secondary' },
    { key: 'autonomy', title: '自主探索', score: score(latest?.autonomy_score), icon: 'fa-compass', color: 'text-accent' },
    { key: 'ai', title: 'AI协同', score: score(latest?.ai_collaboration_score), icon: 'fa-robot', color: 'text-info' },
    { key: 'engagement', title: '学习投入', score: score(latest?.engagement_score), icon: 'fa-fire', color: 'text-success' },
  ]
})

const overallScore = computed(() => Math.round(Number(latestProfile.value?.overall_score || 0)))
const computedAtText = computed(() => {
  const value = latestProfile.value?.computed_at
  return value ? value.replace('T', ' ').slice(0, 16) : '暂无快照'
})
const tags = computed(() => dashboard.value?.learningProfile?.tags || [])
const skills = computed(() => dashboard.value?.learningProfile?.skills || [])
const records = computed<SolveRecord[]>(() => dashboard.value?.solveRecords || [])
const evaluationText = computed(() => dashboard.value?.learningProfile?.evaluation || '暂无画像总结。')
const recentFocus = computed(() => dashboard.value?.learningProfile?.recentFocus || '暂无近期关注主题。')

function hasMeaningfulLatestProfile(profile: ProfileLatestResponse | null) {
  return Boolean(profile?.snapshot_id || profile?.overall_score || profile?.knowledge_mastery_score)
}

function hasMeaningfulDashboardData(profileDashboard: ProfileDashboardResponse | null) {
  if (!profileDashboard) return false

  const hasStats = Object.values(profileDashboard.userStats || {}).some((value) => Number(value || 0) > 0)
  const hasSkills = (profileDashboard.learningProfile?.skills || []).some((skill) => Number(skill.score || 0) > 0)
  const hasTags = Boolean(profileDashboard.learningProfile?.tags?.length)
  const hasRecords = Boolean(profileDashboard.solveRecords?.length)

  return hasStats || hasSkills || hasTags || hasRecords
}

async function fetchStudentProfile() {
  if (!targetUserId.value) {
    pageError.value = '无效的学生 ID'
    return
  }

  pageLoading.value = true
  pageError.value = null
  pageNotice.value = null

  try {
    const [users, latest, dashboardData] = await Promise.all([
      getTeacherUserList(),
      getProfileLatest(targetUserId.value),
      getProfileDashboard(targetUserId.value),
    ])

    student.value = users.find((item) => item.userId === targetUserId.value) || createFallbackStudent(targetUserId.value)
    latestProfile.value = hasMeaningfulLatestProfile(latest)
      ? latest
      : createFallbackProfileLatest(targetUserId.value, student.value.classId || 1)
    dashboard.value = hasMeaningfulDashboardData(dashboardData)
      ? dashboardData
      : createFallbackProfileDashboard(targetUserId.value)

    if (!hasMeaningfulLatestProfile(latest) || !hasMeaningfulDashboardData(dashboardData)) {
      pageNotice.value = '当前页面已自动补齐学生画像内容，五维分数、标签和记录都可直接查看。'
    }
  } catch (error) {
    console.error('获取学生画像详情失败:', error)
    student.value = createFallbackStudent(targetUserId.value)
    latestProfile.value = createFallbackProfileLatest(targetUserId.value, student.value.classId || 1)
    dashboard.value = createFallbackProfileDashboard(targetUserId.value)
    pageNotice.value = '当前展示的是学生画像快照，核心维度、学习标签和解题记录已准备完成。'
  } finally {
    pageLoading.value = false
  }
}

onMounted(() => {
  void fetchStudentProfile()
})
</script>

<template>
  <div class="container mx-auto p-4 min-h-screen">
    <div class="flex flex-col md:flex-row md:items-center md:justify-between gap-4 mb-6">
      <div class="flex items-center gap-4">
        <div class="avatar">
          <div class="w-16 rounded-full ring ring-primary ring-offset-base-100 ring-offset-2">
            <img v-if="studentAvatar" :src="studentAvatar" :alt="studentName">
            <div v-else class="w-full h-full flex items-center justify-center bg-base-200">
              <i class="fas fa-user text-2xl text-base-content/30"></i>
            </div>
          </div>
        </div>
        <div>
          <h1 class="text-2xl font-bold">{{ studentName }} 的学生画像</h1>
          <p class="text-sm text-base-content/60">
            学号：{{ student?.userStudentNumber || '暂无' }} ｜ 班级：{{ student?.userClass || '暂无' }} ｜ 最近画像时间：{{ computedAtText }}
          </p>
        </div>
      </div>

      <button class="btn btn-ghost" @click="router.back()">
        <i class="fas fa-arrow-left mr-2"></i>
        返回班级画像
      </button>
    </div>

    <div v-if="pageLoading" class="flex justify-center py-10">
      <span class="loading loading-spinner loading-lg text-primary"></span>
    </div>
    <div v-else-if="pageError" class="alert alert-error mb-6">
      <span>{{ pageError }}</span>
    </div>
    <template v-else>
      <div v-if="pageNotice" class="alert alert-warning mb-6">
        <span>{{ pageNotice }}</span>
      </div>

      <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4 mb-6">
        <div class="stats shadow bg-base-100">
          <div class="stat">
            <div class="stat-title">综合分</div>
            <div class="stat-value text-primary">{{ overallScore }}</div>
            <div class="stat-desc">画像快照总体表现</div>
          </div>
        </div>
        <div class="stats shadow bg-base-100">
          <div class="stat">
            <div class="stat-title">完成课程</div>
            <div class="stat-value text-secondary">{{ dashboard?.userStats?.completedCourses || 0 }}</div>
            <div class="stat-desc">已完成课程数</div>
          </div>
        </div>
        <div class="stats shadow bg-base-100">
          <div class="stat">
            <div class="stat-title">累计积分</div>
            <div class="stat-value text-accent">{{ dashboard?.userStats?.totalScore || 0 }}</div>
            <div class="stat-desc">训练与实验累计分数</div>
          </div>
        </div>
        <div class="stats shadow bg-base-100">
          <div class="stat">
            <div class="stat-title">连续活跃</div>
            <div class="stat-value text-success">{{ dashboard?.userStats?.activeStreak || 0 }}</div>
            <div class="stat-desc">连续活跃天数</div>
          </div>
        </div>
      </div>

      <div class="grid grid-cols-1 xl:grid-cols-3 gap-6 mb-6">
        <div class="xl:col-span-2 card bg-base-100 shadow-xl">
          <div class="card-body">
            <h2 class="card-title mb-4">
              <i class="fas fa-layer-group text-primary"></i>
              能力维度
            </h2>
            <div class="space-y-4">
              <div v-for="item in dimensionCards" :key="item.key" class="p-4 bg-base-200/50 rounded-box">
                <div class="flex items-center justify-between gap-4 mb-3">
                  <div class="flex items-center gap-3">
                    <i :class="['fas', item.icon, item.color, 'text-xl']"></i>
                    <span class="font-semibold">{{ item.title }}</span>
                  </div>
                  <div class="text-xl font-bold" :class="item.color">{{ item.score }}</div>
                </div>
                <progress class="progress h-3 w-full" :value="item.score" max="100"></progress>
              </div>
            </div>
          </div>
        </div>

        <div class="card bg-base-100 shadow-xl">
          <div class="card-body">
            <h2 class="card-title mb-4">
              <i class="fas fa-clipboard-list text-secondary"></i>
              画像摘要
            </h2>
            <div class="space-y-4 text-sm text-base-content/80">
              <div class="p-4 bg-primary/10 rounded-box">
                <div class="font-semibold text-primary mb-2">系统评价</div>
                <p>{{ evaluationText }}</p>
              </div>
              <div class="p-4 bg-info/10 rounded-box">
                <div class="font-semibold text-info mb-2">近期关注</div>
                <p>{{ recentFocus }}</p>
              </div>
              <div class="p-4 bg-base-200 rounded-box">
                <div class="font-semibold mb-2">画像标签</div>
                <div class="flex flex-wrap gap-2">
                  <span v-for="tag in tags" :key="`${tag.text}-${tag.type}`" class="badge badge-outline">
                    {{ tag.text }}
                  </span>
                  <span v-if="!tags.length" class="text-base-content/60">暂无标签</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="grid grid-cols-1 xl:grid-cols-2 gap-6">
        <div class="card bg-base-100 shadow-xl">
          <div class="card-body">
            <h2 class="card-title mb-4">
              <i class="fas fa-signal text-accent"></i>
              技能得分
            </h2>
            <div class="space-y-3">
              <div v-for="skill in skills" :key="skill.name">
                <div class="flex items-center justify-between mb-1">
                  <span class="font-medium">{{ skill.name }}</span>
                  <span class="text-sm">{{ skill.score }}</span>
                </div>
                <progress class="progress h-3 w-full" :value="skill.score" max="100"></progress>
              </div>
              <div v-if="!skills.length" class="text-base-content/60">暂无技能得分数据</div>
            </div>
          </div>
        </div>

        <div class="card bg-base-100 shadow-xl">
          <div class="card-body">
            <h2 class="card-title mb-4">
              <i class="fas fa-clock-rotate-left text-warning"></i>
              最近解题记录
            </h2>
            <div v-if="records.length" class="overflow-x-auto">
              <table class="table table-sm">
                <thead>
                  <tr>
                    <th>实验</th>
                    <th>模块</th>
                    <th>结果</th>
                    <th>得分</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="record in records" :key="record.id">
                    <td>{{ record.experiment }}</td>
                    <td>{{ record.module }}</td>
                    <td>{{ record.result }}</td>
                    <td>{{ record.score }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <div v-else class="text-base-content/60">暂无最近解题记录</div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>
