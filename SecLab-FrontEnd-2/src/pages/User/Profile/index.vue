<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import type { User } from '../../../types/user'
import { getUserInfo, updateUserInfoByToken } from '../../../api'
import { showToast, useCookie } from '../../../common'

const router = useRouter()
router.currentRoute;
// 移除模拟用户数据，使用空对象初始化
const user = ref<User>({
  userId: 0,
  userStudentNumber: "",
  userTel: "",
  userImage: "/example.png",
  userName: "",
  userAcademy: "",
  userClass: "",
  userEmail: "",
  userGender: 1,
  classId: 0,
  createTime: ""
})

const cookie = useCookie()

const displayUserImage = computed(() => {
  const img = user.value.userImage;
  if (!img || img === 'null' || img === 'undefined' || img.trim() === '') {
    return '/example.png';
  }
  return img;
})

const editedUser = ref<User>({ ...user.value })

// 添加加载状态和重试次数
const isLoadingUserData = ref(false)
const retryCount = ref(0)
const maxRetries = 3

// 获取用户数据的函数
const fetchUserData = async () => {
  if (retryCount.value >= maxRetries) {
    console.log('已达到最大重试次数，使用默认数据')
    showToast('获取用户数据失败，使用默认数据')
    return
  }
  
  isLoadingUserData.value = true
  try {
    console.log(`尝试获取用户数据，第${retryCount.value + 1}次尝试`)
    const token = cookie.get('token')
    console.log('当前token:', token)
    
    if (!token) {
      console.log('未找到token，无法获取用户数据')
      showToast('请先登录')
      router.push('/')
      return
    }
    
    const res = await getUserInfo(token)
    if (res && res.data) {
      console.log('个人中心获取到用户数据:', res.data)
      console.log('用户性别:', res.data.userGender, typeof res.data.userGender)
      // 确保返回的数据如果有头像没有的话用回默认
      res.data.userImage = res.data.userImage || '/example.png'
      user.value = res.data
      editedUser.value = { ...res.data }
      showToast('用户数据加载成功')
    } else {
      throw new Error('获取用户数据失败，响应不包含有效数据')
    }
  } catch (err) {
    console.error('获取用户信息失败:', err)
    retryCount.value++
    
    // 延迟重试
    setTimeout(() => {
      fetchUserData()
    }, 1000)
  } finally {
    isLoadingUserData.value = false
  }
}

// 在组件挂载后延迟获取用户数据
onMounted(() => {
  // 延迟500ms再获取数据，确保cookie已经设置好
  setTimeout(() => {
    fetchUserData()
  }, 500)
})

// 性别显示
const genderText = (gender: number | undefined | null) => {
  console.log('转换性别显示:', gender, typeof gender)
  // 确保性别是数字类型
  const genderValue = typeof gender === 'number' ? gender : 1
  return genderValue === 1 ? '男' : '女'
}

// 编辑模式
const isEditing = ref(false)
const showProfileModal = ref(false)

const openProfileModal = () => {
  editedUser.value = { ...user.value }
  showProfileModal.value = true
}

const closeProfileModal = () => {
  showProfileModal.value = false
  isEditing.value = false
}

// 开始编辑
const startEdit = () => {
  isEditing.value = true
}

// 保存编辑
const isLoading = ref(false)
const saveEdit = async () => {
  isLoading.value = true
  try {
    const token = cookie.get('token')
    if (!token) {
      showToast('请先登录')
      return
    }
    const res = await updateUserInfoByToken(editedUser.value, token)
    if (res && res.data) {
      // 防止后端返回 'null' 字符串
      let newImage = res.data.userImage;
      if (!newImage || newImage === 'null' || newImage === 'undefined' || newImage.trim() === '') {
        newImage = user.value.userImage;
        if (!newImage || newImage === 'null' || newImage === 'undefined' || newImage.trim() === '') {
          newImage = '/example.png';
        }
      }
      res.data.userImage = newImage;
      user.value = { ...res.data }
    } else {
      let fallbackImage = editedUser.value.userImage || user.value.userImage;
      if (!fallbackImage || fallbackImage === 'null' || fallbackImage === 'undefined' || fallbackImage.trim() === '') {
        fallbackImage = '/example.png';
      }
      user.value = { ...editedUser.value, userImage: fallbackImage }
    }
    isEditing.value = false
    showProfileModal.value = false
    showToast('保存成功')
  } catch (error) {
    console.error('保存失败:', error)
    showToast('保存失败' + error)
  } finally {
    isLoading.value = false
  }
}

// 取消编辑
const cancelEdit = () => {
  isEditing.value = false
  editedUser.value = { ...user.value }
}

// 添加动画控制
const isLoaded = ref(false)
onMounted(() => {
  setTimeout(() => {
    isLoaded.value = true
  }, 100)
})

// 添加统计卡片
const userStats = ref({
  completedCourses: 18,
  totalScore: 847,
  ranking: 3,
  activeStreak: 10
})

// 定义解题记录类型
interface SolveRecord {
  id: number;
  experiment: string;
  module: string;
  time: string;
  result: string;
  score: number;
}

// 解题记录 - 使用硬编码数据
const solveRecords = ref<SolveRecord[]>([
  {
    id: 1,
    experiment: "以下哪种XSS攻击类型会将恶意代码永久存储在服务器上？",
    module: "XSS基础",
    time: "2026-03-14 10:23:45",
    result: "正确",
    score: 10
  },
  {
    id: 2,
    experiment: "以下哪些是有效的存储型XSS防护措施？",
    module: "XSS防范",
    time: "2026-03-16 14:10:20",
    result: "错误",
    score: 0
  },
  {
    id: 3,
    experiment: "为什么存储型XSS比反射型XSS更具危险性？",
    module: "XSS基础",
    time: "2026-03-16 14:15:33",
    result: "正确",
    score: 15
  },
  {
    id: 4,
    experiment: "以下哪项是防御存储型XSS最有效的单一措施？",
    module: "防御策略",
    time: "2026-03-17 09:05:11",
    result: "错误",
    score: 0
  },
  {
    id: 5,
    experiment: "以下哪些是防御存储型XSS的有效方法？",
    module: "防御进阶",
    time: "2026-03-17 09:12:40",
    result: "正确",
    score: 10
  },
  {
    id: 6,
    experiment: "为什么在防御存储型XSS时需要同时使用输入验证和输出编码？",
    module: "进阶理论",
    time: "2026-03-18 11:30:22",
    result: "正确",
    score: 15
  },
  {
    id: 7,
    experiment: "在实现富文本编辑器时，如何处理用户输入的HTML内容以防止XSS攻击？",
    module: "实战应用",
    time: "2026-03-18 11:45:00",
    result: "错误",
    score: 0
  }
]);

// 学习画像数据 (本地测试用)
const learningProfile = ref({
  skills: [
    { name: 'Web安全', score: 85, color: 'text-primary' },
    { name: '系统安全', score: 70, color: 'text-secondary' },
    { name: '密码学', score: 60, color: 'text-accent' },
    { name: '逆向工程', score: 45, color: 'text-info' },
    { name: '网络实战', score: 92, color: 'text-success' }
  ],
  tags: [
    { text: 'Web渗透达人', type: 'badge-primary' },
    { text: '实战派', type: 'badge-secondary' },
    { text: '夜猫子', type: 'badge-accent' },
    { text: '勤奋好学', type: 'badge-info' }
  ],
  recentFocus: 'SQL注入漏洞分析与利用',
  comprehensiveScore: 82,
  evaluation: '该同学在Web安全和网络实战方面表现突出，具备较强的动手实践能力。建议在后续学习中加强逆向工程和密码学基础的积累，以达到更全面的安全能力体系。'
})

// AI 自动出题推荐数据 (本地测试用)
const aiRecommendedTasks = ref({
  analysisDimensions: [
    { icon: 'fa-clock', label: '做题用时瓶颈', desc: '在"命令执行"相关实验中，平均耗时超出基准线 40%' },
    { icon: 'fa-times-circle', label: '试错行为分析', desc: '单题平均尝试恶意 payload 达 6 次，存在过度 Fuzzing 倾向' },
    { icon: 'fa-comments', label: 'AI 交互倾向', desc: '频繁向助教提问“WAF正则绕过思路”及“空格替换技巧”' },
    { icon: 'fa-bug', label: '核心薄弱点', desc: '针对 PHP 反序列化魔法函数链的理解经常出现断层缺漏' }
  ],
  generatedQuestions: [
    {
      id: 201,
      title: '针对性训练：无字母数字与空格的命令执行绕过',
      type: '靶向推演',
      difficulty: '困难',
      tags: ['命令执行', 'WAF绕过', '异或构造'],
      reason: '我们发现你在命令注入实验中重试次数偏高，且向 AI 重点询问了空格和正则绕过，特生成本题强化你的异或绕过底层能力。'
    },
    {
      id: 202,
      title: '针对性训练：PHP 反序列化 POP 链构造排错',
      type: '代码审计',
      difficulty: '中等',
      tags: ['反序列化', 'PHP', 'POP Chain'],
      reason: '我们发现你的反序列化链条构造极易在 __wakeup 阶段异常，本题为你提供渐进式漏洞靶场。'
    }
  ]
})


// 训练界面状态与数据
const showTrainingView = ref(false)

const startTraining = () => {
  showTrainingView.value = true
  window.scrollTo(0, 0)
}

const exitTraining = () => {
  showTrainingView.value = false
}

const trainingQuestions = ref([
  {
    id: 1,
    title: '问题 1: 以下哪种XSS攻击类型会将恶意代码永久存储在服务器上？',
    type: 'single',
    options: [
      'A. 反射型XSS',
      'B. DOM型XSS',
      'C. 存储型XSS',
      'D. 基于DOM的XSS'
    ],
    answer: 2, // C
    answerText: '存储型XSS'
  },
  {
    id: 2,
    title: '问题 2: 以下哪些是有效的存储型XSS防护措施？',
    type: 'multiple',
    options: [
      'A. 输入过滤',
      'B. 禁用JavaScript',
      'C. 输出编码',
      'D. 实施内容安全策略(CSP)'
    ],
    answer: [0, 2, 3], // A, C, D
    answerText: '输入过滤, 输出编码, 实施内容安全策略(CSP)'
  },
  {
    id: 3,
    title: '问题 3: 为什么存储型XSS比反射型XSS更具危险性？',
    type: 'text',
    answerText: '存储型XSS更具危险性是因为：1) 恶意代码永久存储在服务器上，影响所有访问受影响页面的用户；2) 不需要诱骗用户点击特定链接；3) 攻击范围更广，持续时间更长；4) 更容易实现大规模攻击。'
  },
  {
    id: 4,
    title: '问题 4: 以下哪项是防御存储型XSS最有效的单一措施？',
    type: 'single',
    options: [
      'A. 仅使用输入验证',
      'B. 仅使用输出编码',
      'C. 仅配置CSP策略',
      'D. 采用多层次防御策略'
    ],
    answer: 3, // D
    answerText: '采用多层次防御策略'
  },
  {
    id: 5,
    title: '问题 5: 以下哪些是防御存储型XSS的有效方法？',
    type: 'multiple',
    options: [
      'A. 对所有用户输入进行白名单验证',
      'B. 在输出动态内容时进行HTML实体编码',
      'C. 设置Cookie的HttpOnly属性',
      'D. 允许用户上传任意HTML内容'
    ],
    answer: [0, 1, 2], // A, B, C
    answerText: '对所有用户输入进行白名单验证, 在输出动态内容时进行HTML实体编码, 设置Cookie的HttpOnly属性'
  },
  {
    id: 6,
    title: '问题 6: 为什么在防御存储型XSS时需要同时使用输入验证和输出编码？',
    type: 'text',
    answerText: '输入验证是第一道防线，可以过滤掉明显的恶意内容，但不能完全依赖，因为：1)验证规则可能被绕过；2)某些合法输入在特定上下文中可能变得危险。输出编码确保即使恶意内容通过了输入验证，在渲染时也不会被执行为代码。两者结合提供更全面的防护。'
  },
  {
    id: 7,
    title: '问题 7: 在实现富文本编辑器时，如何处理用户输入的HTML内容以防止XSS攻击？',
    type: 'text',
    answerText: '使用安全的HTML解析库（如DOMPurify）进行清洗，配置白名单标签和属性，过滤掉危险的<script>、<iframe>等标签以及on*事件处理器。此外配合后端过滤和输出时再校验。'
  }
])

const userAnswers = ref<Record<number, any>>({})
const answerSubmitted = ref<Record<number, boolean>>({})

// 初始化多选框和输入框的默认值
trainingQuestions.value.forEach(q => {
  if (q.type === 'multiple') {
    userAnswers.value[q.id] = []
  } else if (q.type === 'text') {
    userAnswers.value[q.id] = ''
  } else {
    userAnswers.value[q.id] = null
  }
  answerSubmitted.value[q.id] = false
})

const checkAnswer = (q: any) => {
  answerSubmitted.value[q.id] = true
}

const isCorrect = (q: any) => {
  if (q.type === 'single') {
    return userAnswers.value[q.id] === q.answer
  } else if (q.type === 'multiple') {
    const ua = userAnswers.value[q.id] as number[]
    const ca = q.answer as number[]
    if (ua.length !== ca.length) return false
    return ua.every(v => ca.includes(v))
  }
  return null // 主观题不直接判断对错，仅展示答案
}

</script>

<template>
  <div class="container-fluid px-4 py-6 overflow-x-hidden">
    
    <!-- 主页面内容 (当未进入训练界面时显示) -->
    <div v-if="!showTrainingView" class="space-y-6">
      
      <!-- 个人资料卡片 -->
      <div class="card bg-base-100 shadow-xl backdrop-blur-sm border border-base-200 
                  transition-all duration-500 overflow-hidden"
           :class="{ 'translate-y-0 opacity-100': isLoaded, 'translate-y-4 opacity-0': !isLoaded }">
      <div class="card-body p-0">
        <!-- 顶部背景装饰 -->
        <div class="h-32 bg-gradient-to-r from-primary/20 via-secondary/20 to-accent/20 relative">
          <div class="absolute inset-0 bg-[url('/pattern.svg')] opacity-15"></div>
          <div class="absolute inset-0 flex items-center justify-center opacity-20">
            <i class="fas fa-shield-alt text-7xl text-white"></i>
          </div>
        </div>

        <!-- 主要内容 -->
        <div class="px-6 pb-6 -mt-16">
          <!-- 头像和基本信息 -->
          <div class="flex flex-col md:flex-row items-start md:items-end gap-6 mb-8">
            <div class="relative group">
              <div class="avatar cursor-pointer tooltip tooltip-right tooltip-primary" data-tip="点击查看/编辑详细信息" @click="openProfileModal">
                <div class="w-32 h-32 md:w-36 md:h-36 rounded-full ring-4 ring-primary shadow-lg bg-base-100 flex items-center justify-center overflow-hidden">
                  <img src="/example.png" alt="用户头像"
                       class="transition-transform duration-300 group-hover:scale-105 w-full h-full object-cover" />
                </div>
              </div>
              <div class="absolute -bottom-2 -right-2 bg-base-100 rounded-full p-1 shadow-lg pointer-events-none">
                <div class="badge badge-primary">学生</div>
              </div>
            </div>

            <div class="flex-1">
              <h1 class="text-3xl font-bold mb-3 flex items-center gap-3 text-base-content/80">
                {{ user.userName }}
                <i class="fas fa-check-circle text-primary text-xl"></i>
              </h1>
              <div class="flex flex-wrap gap-4 text-base-content/70">
                <div class="flex items-center gap-2 bg-base-200/60 px-3 py-2 rounded-lg">
                  <i class="fas fa-id-card text-primary"></i>
                  <span class="font-medium">{{ user.userStudentNumber }}</span>
                </div>
                <div class="flex items-center gap-2 bg-base-200/60 px-3 py-2 rounded-lg">
                  <i class="fas fa-graduation-cap text-primary"></i>
                  <span class="font-medium">{{ user.userAcademy }}</span>
                </div>
                <div class="flex items-center gap-2 bg-base-200/60 px-3 py-2 rounded-lg">
                  <i class="fas fa-users text-primary"></i>
                  <span class="font-medium">{{ user.userClass }}</span>
                </div>
              </div>
            </div>
          </div>

          <!-- 统计卡片 -->
          <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
            <div class="stat bg-base-200/50 rounded-box p-4">
              <div class="stat-figure text-primary">
                <i class="fas fa-book-reader text-3xl"></i>
              </div>
              <div class="stat-title">完成课程</div>
              <div class="stat-value text-primary">{{ userStats.completedCourses }}</div>
            </div>
            <div class="stat bg-base-200/50 rounded-box p-4">
              <div class="stat-figure text-secondary">
                <i class="fas fa-star text-3xl"></i>
              </div>
              <div class="stat-title">总分</div>
              <div class="stat-value text-secondary">{{ userStats.totalScore }}</div>
            </div>
            <div class="stat bg-base-200/50 rounded-box p-4">
              <div class="stat-figure text-accent">
                <i class="fas fa-trophy text-3xl"></i>
              </div>
              <div class="stat-title">排名</div>
              <div class="stat-value text-accent">#{{ userStats.ranking }}</div>
            </div>
            <div class="stat bg-base-200/50 rounded-box p-4">
              <div class="stat-figure text-success">
                <i class="fas fa-fire text-3xl"></i>
              </div>
              <div class="stat-title">连续学习</div>
              <div class="stat-value text-success">{{ userStats.activeStreak }}天</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 学生学习画像分析板块 -->
    <div class="card bg-base-100 shadow-xl mt-6">
      <div class="card-body">
        <h2 class="text-xl font-semibold mb-6">
          <i class="fas fa-chart-pie text-secondary mr-2"></i>
          学生学习画像分析
        </h2>
        
        <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <!-- 综合得分与标签 -->
          <div class="flex flex-col items-center justify-center p-6 bg-base-200/50 rounded-box">
            <div class="radial-progress text-primary mb-6 bg-base-100 border-4 border-base-200" 
                 :style="`--value:${learningProfile.comprehensiveScore}; --size:9rem; --thickness: 0.8rem;`">
              <span class="text-3xl font-bold">{{ learningProfile.comprehensiveScore }}</span>
              <span class="text-sm opacity-70 block -mt-1">综合得分</span>
            </div>
            
            <h3 class="text-lg font-medium mb-4 w-full text-center border-b border-base-300 pb-2">独特徽章</h3>
            <div class="flex flex-wrap gap-2 justify-center w-full">
              <div v-for="(tag, index) in learningProfile.tags" :key="index" 
                   class="badge badge-outline shadow-sm p-3 font-medium" :class="tag.type">
                <i class="fas fa-tag mr-1 text-xs opacity-70"></i>
                {{ tag.text }}
              </div>
            </div>
          </div>
          
          <!-- 技能掌握度 -->
          <div class="lg:col-span-2 p-6 bg-base-200/50 rounded-box flex flex-col justify-center">
            <h3 class="text-lg font-medium mb-6 flex items-center">
              <i class="fas fa-layer-group text-primary mr-2"></i>
              技能掌握度
            </h3>
            <div class="space-y-5 w-full">
              <div v-for="(skill, index) in learningProfile.skills" :key="index" class="group">
                <div class="flex justify-between mb-2">
                  <span class="text-sm font-semibold opacity-80 group-hover:opacity-100 transition-opacity">{{ skill.name }}</span>
                  <span class="text-sm font-bold" :class="skill.color">{{ skill.score }}/100</span>
                </div>
                <!-- 进度条背景增加些微透明度以增加质感 -->
                <progress class="progress w-full h-3 bg-base-300" 
                          :class="skill.color.replace('text-', 'progress-')" 
                          :value="skill.score" max="100"></progress>
              </div>
            </div>
          </div>
        </div>
        
        <!-- 导师/系统评价 -->
        <div class="mt-6 p-5 bg-info/10 rounded-box border border-info/20 shadow-sm">
          <h3 class="text-md font-semibold text-info mb-3 flex items-center">
            <i class="fas fa-comment-dots mr-2 text-lg"></i> AI 学习建议与评价
          </h3>
          <p class="text-sm text-base-content/80 leading-relaxed indent-7">
            {{ learningProfile.evaluation }}
          </p>
          <div class="mt-4 pt-3 border-t border-info/20 text-sm flex items-center gap-2">
            <i class="fas fa-bullseye text-primary"></i>
            <span class="font-medium text-base-content/70">近期学习重点:</span>
            <span class="badge badge-primary badge-sm font-semibold">{{ learningProfile.recentFocus }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- AI 自动出题与画像反馈闭环板块 (学生端) -->
    <div class="card bg-base-100 shadow-xl mt-6 relative overflow-hidden border border-primary/20">
      <!-- 装饰用背景图标 -->
      <div class="absolute -right-16 -top-16 opacity-[0.03] pointer-events-none">
        <i class="fas fa-brain" style="font-size: 20rem;"></i>
      </div>
      
      <div class="card-body relative z-10">
        <div class="flex items-center justify-between mb-4">
          <h2 class="text-xl font-semibold flex items-center gap-2">
            <i class="fas fa-robot text-primary text-2xl animate-pulse"></i>
            AI 动态弱点题库 (闭环训练)
          </h2>
          <button class="btn btn-primary btn-sm badge-outline shadow-sm gap-2 p-3 font-medium transition-transform hover:-translate-y-1"
               @click="startTraining"
               title="完成专属挑战后，您的画像标签和能力槽将实时进化！">
            <i class="fas fa-rocket animate-pulse text-xs"></i> 启动训练
          </button>
        </div>
        
        <p class="text-sm text-base-content/80 mb-6 leading-relaxed">
          为了更鲜明地丰富您的学习画像，AI 助教已根据您的
          <span class="text-primary font-bold">做题耗时</span>、
          <span class="text-secondary font-bold">错题类别</span>、
          <span class="text-accent font-bold">薄弱题型</span>、
          <span class="text-info font-bold">与AI交互的疑问</span>及
          <span class="text-error font-bold">提交试错频率</span>，
          实时计算并生成了针对性演练。不断挑战突破，塑造更精确的学生画像！
        </p>

        <!-- 画像提取维度分析 -->
        <h3 class="text-sm font-bold text-base-content/60 uppercase tracking-widest mb-3">
          <i class="fas fa-chart-line mr-1"></i> 画像薄弱项诊断分析
        </h3>
        <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
          <div v-for="(dim, index) in aiRecommendedTasks.analysisDimensions" :key="index"
               class="bg-base-200/50 p-4 rounded-xl flex items-start gap-4 border-l-4 hover:bg-base-200/90 transition-all cursor-default shadow-sm"
               :class="{
                 'border-primary': index === 0,
                 'border-error': index === 1,
                 'border-info': index === 2,
                 'border-secondary': index === 3
               }">
            <i :class="['fas', dim.icon, 'text-xl mt-0.5 opacity-80', 
                   {'text-primary': index===0, 'text-error': index===1, 'text-info': index===2, 'text-secondary': index===3}]"></i>
            <div>
              <div class="font-bold text-sm mb-1.5">{{ dim.label }}</div>
              <div class="text-[0.7rem] text-base-content/70 leading-relaxed">{{ dim.desc }}</div>
            </div>
          </div>
        </div>

        <!-- 当前生成的专属题目 -->
        <h3 class="text-sm font-bold text-base-content/60 uppercase tracking-widest mb-3">
          <i class="fas fa-fire-alt text-error mr-1"></i>薄弱知识点再强化
        </h3>
        <div class="space-y-4">
          <div v-for="q in aiRecommendedTasks.generatedQuestions" :key="q.id"
               class="border border-base-200 hover:border-primary/50 transition-all p-5 rounded-box flex flex-col md:flex-row gap-5 items-start md:items-center bg-gradient-to-r from-base-100 to-base-200/30 hover:shadow-md group">
            
            <div class="flex-1 w-full relative">
              <div class="flex items-center gap-3 mb-2 flex-wrap">
                <h4 class="text-lg font-bold text-base-content/90">{{ q.title }}</h4>
                <div class="badge badge-sm font-medium" 
                     :class="q.difficulty === '困难' ? 'badge-error' : 'badge-warning'">{{ q.difficulty }}</div>
                <div class="badge badge-sm badge-ghost border-base-300">{{ q.type }}</div>
              </div>
              
              <!-- 出题原因 / 挂钩画像维度 -->
              <p class="text-xs md:text-sm text-base-content/80 mt-3 mb-4 bg-primary/5 p-3 rounded-lg border border-primary/10 leading-relaxed indent-1">
                <i class="fas fa-magic text-accent mr-1"></i>
                <strong class="text-base-content/90">错题特征分析：</strong>{{ q.reason }}
              </p>
              
              <div class="flex flex-wrap gap-2">
                <span v-for="tag in q.tags" :key="tag" 
                      class="text-[0.65rem] uppercase font-bold tracking-wider bg-base-200 text-base-content/60 px-2 py-1 rounded">
                  #{{ tag }}
                </span>
              </div>
            </div>
            
            <button class="btn btn-primary shadow-sm hover:shadow-lg transition-transform hover:-translate-y-1 w-full md:w-36 mt-2 md:mt-0 flex-shrink-0"
                    @click="$router.push('/user/training/cmd-inject-bypass')">
              <i class="fas fa-terminal"></i> 开始练习
            </button>
          </div>
        </div>
        
      </div>
    </div>

    <!-- 课程错题训练板块 -->
    <div class="card bg-base-100 shadow-xl mt-6 relative overflow-hidden border border-secondary/20">
      <div class="card-body relative z-10">
        <div class="flex items-center justify-between mb-4">
          <h2 class="text-xl font-semibold flex items-center gap-2">
            <i class="fas fa-book-open text-secondary text-2xl"></i>
            实战课程错题库
          </h2>
        </div>
        
        <p class="text-sm text-base-content/80 mb-6 leading-relaxed">
          这里收录了您在网络安全各实战演练中积累的错题。定期重温错题，稳固安全底层原理，构建坚不可摧的知识防线。
        </p>

        <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-6 hover:cursor-pointer">
          <!-- SQL注入攻击 -->
          <div class="card bg-base-100 shadow-md border hover:border-secondary transition-all hover:-translate-y-1">
            <figure class="px-4 pt-4 relative">
               <img src="/1.SQL注入攻防实战.png" alt="SQL注入" class="rounded-xl h-32 w-full object-cover opacity-90 hover:opacity-100 transition-opacity" />
               <div class="absolute top-6 right-6 badge badge-error font-bold shadow-sm">3道错题</div>
            </figure>
            <div class="card-body p-4 items-center text-center">
              <h2 class="card-title text-base font-bold">SQL注入攻击</h2>
              <p class="text-xs text-base-content/60 mt-1 line-clamp-2">盲注原理、联合查询闭合技巧及WAF宽字节绕过等相关错题回顾。</p>
              <div class="w-full mt-3">
                 <button class="btn btn-secondary btn-sm w-full btn-outline" @click="startTraining">去复习</button>
              </div>
            </div>
          </div>

          <!-- XSS与CSRF攻击 -->
          <div class="card bg-base-100 shadow-md border hover:border-secondary transition-all hover:-translate-y-1">
            <figure class="px-4 pt-4 relative">
               <img src="/2.XSS漏洞深度解析.png" alt="XSS与CSRF" class="rounded-xl h-32 w-full object-cover opacity-90 hover:opacity-100 transition-opacity" />
               <div class="absolute top-6 right-6 badge badge-error font-bold shadow-sm">5道错题</div>
            </figure>
            <div class="card-body p-4 items-center text-center">
              <h2 class="card-title text-base font-bold">XSS与CSRF攻击</h2>
              <p class="text-xs text-base-content/60 mt-1 line-clamp-2">DOM型XSS防御策略、CSRF Token校验机制理解的相关知识盲区。</p>
              <div class="w-full mt-3">
                 <button class="btn btn-secondary btn-sm w-full btn-outline" @click="startTraining">去复习</button>
              </div>
            </div>
          </div>

          <!-- IDS和IPS系统 -->
          <div class="card bg-base-100 shadow-md border hover:border-secondary transition-all hover:-translate-y-1">
            <figure class="px-4 pt-4 relative">
               <img src="/8.内网渗透技术.png" alt="IDS和IPS" class="rounded-xl h-32 w-full object-cover opacity-90 hover:opacity-100 transition-opacity" />
               <div class="absolute top-6 right-6 badge badge-error font-bold shadow-sm">2道错题</div>
            </figure>
            <div class="card-body p-4 items-center text-center">
              <h2 class="card-title text-base font-bold">IDS和IPS系统</h2>
              <p class="text-xs text-base-content/60 mt-1 line-clamp-2">入侵检测规则配置、特征库编写与误报率排查相关错题积累。</p>
              <div class="w-full mt-3">
                 <button class="btn btn-secondary btn-sm w-full btn-outline" @click="startTraining">去复习</button>
              </div>
            </div>
          </div>

          <!-- ARP欺骗攻击 -->
          <div class="card bg-base-100 shadow-md border hover:border-secondary transition-all hover:-translate-y-1">
             <figure class="px-4 pt-4 relative">
               <img src="/12.漏洞挖掘方法论.png" alt="ARP欺骗" class="rounded-xl h-32 w-full object-cover opacity-90 hover:opacity-100 transition-opacity" />
               <div class="absolute top-6 right-6 badge badge-error font-bold shadow-sm">4道错题</div>
            </figure>
            <div class="card-body p-4 items-center text-center">
              <h2 class="card-title text-base font-bold">ARP欺骗攻击</h2>
              <p class="text-xs text-base-content/60 mt-1 line-clamp-2">局域网中间人攻击原理、ARP缓存表投毒及防御机制盲区修复。</p>
              <div class="w-full mt-3">
                 <button class="btn btn-secondary btn-sm w-full btn-outline" @click="startTraining">去复习</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 解题记录板块（移动到页面最底部） -->
    <div class="card bg-base-100 shadow-xl mb-6 mt-8">
      <div class="card-body">
        <h2 class="text-xl font-semibold mb-4">
          <i class="fas fa-list-alt text-primary mr-2"></i>
          解题记录
        </h2>
        <div v-if="solveRecords.length > 0">
          <table class="table w-full">
            <thead>
              <tr>
                <th>实验/题目</th>
                <th>模块</th>
                <th>答题时间</th>
                <th>结果</th>
                <th>得分</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="record in solveRecords" :key="record.id">
                <td>{{ record.experiment }}</td>
                <td>{{ record.module }}</td>
                <td>{{ record.time }}</td>
                <td>
                  <span :class="record.result === '正确' ? 'text-success' : 'text-error'">
                    {{ record.result }}
                  </span>
                </td>
                <td>{{ record.score }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="text-base-content/60 text-center py-6">
          暂无解题记录，快去挑战实验吧！
        </div>
      </div>
    </div>
    
    <!-- 闭合主页面控制(v-if="!showTrainingView") -->
    </div>

    <!-- 题目练习界面 -->
    <div v-else class="space-y-6 animate-[fadeIn_0.5s_ease-out]">
      <!-- 训练头部 -->
      <div class="card bg-base-100 shadow-xl border-t-4 border-t-primary">
        <div class="card-body flex-row items-center justify-between">
          <div>
            <h2 class="text-2xl font-bold flex items-center gap-2">
              <i class="fas fa-laptop-code text-primary"></i>
              强化专项训练
            </h2>
            <p class="text-sm text-base-content/60 mt-1">
              完成本组精选题目，系统将重新综合评测您的安全画像。
            </p>
          </div>
          <button class="btn btn-outline btn-sm gap-2" @click="exitTraining">
            <i class="fas fa-sign-out-alt"></i> 退出训练
          </button>
        </div>
      </div>

      <!-- 题目列表 -->
      <div class="space-y-6">
        <div v-for="(q, index) in trainingQuestions" :key="q.id" class="card bg-base-100 shadow-md">
          <div class="card-body">
            <h3 class="text-lg font-semibold">{{ q.title }}</h3>
            
            <!-- 单选题 -->
            <div v-if="q.type === 'single'" class="mt-4 space-y-2">
              <label v-for="(opt, optIndex) in q.options" :key="optIndex" 
                     class="flex items-center gap-3 p-3 rounded-lg border cursor-pointer transition-colors"
                     :class="userAnswers[q.id] === optIndex ? 'border-primary bg-primary/5' : 'border-base-200 hover:bg-base-200/50'">
                <input type="radio" :name="'q'+q.id" class="radio radio-primary radio-sm" 
                       :value="optIndex" v-model="userAnswers[q.id]" :disabled="answerSubmitted[q.id]">
                <span class="text-base-content">{{ opt }}</span>
              </label>
            </div>
            
            <!-- 多选题 -->
            <div v-if="q.type === 'multiple'" class="mt-4 space-y-2">
              <label v-for="(opt, optIndex) in q.options" :key="optIndex" 
                     class="flex items-center gap-3 p-3 rounded-lg border cursor-pointer transition-colors"
                     :class="(userAnswers[q.id] || []).includes(optIndex) ? 'border-primary bg-primary/5' : 'border-base-200 hover:bg-base-200/50'">
                <input type="checkbox" class="checkbox checkbox-primary checkbox-sm" 
                       :value="optIndex" v-model="userAnswers[q.id]" :disabled="answerSubmitted[q.id]">
                <span class="text-base-content">{{ opt }}</span>
              </label>
            </div>
            
            <!-- 主观题 -->
            <div v-if="q.type === 'text'" class="mt-4">
              <textarea class="textarea textarea-bordered w-full h-24 text-base" 
                        placeholder="请输入您的解答..." 
                        v-model="userAnswers[q.id]" :disabled="answerSubmitted[q.id]"></textarea>
            </div>

            <!-- 操作与反馈区 -->
            <div class="mt-6 flex flex-col sm:flex-row gap-4 justify-between items-start sm:items-center">
              <div class="flex-1">
                <div v-if="answerSubmitted[q.id]" class="p-3 rounded-lg"
                     :class="{
                       'bg-success/10 text-success border border-success/20': isCorrect(q) === true,
                       'bg-error/10 text-error border border-error/20': isCorrect(q) === false,
                       'bg-info/10 text-info border border-info/20': isCorrect(q) === null
                     }">
                  <div class="font-bold mb-1">
                    <i class="fas" :class="isCorrect(q) === true ? 'fa-check-circle' : isCorrect(q) === false ? 'fa-times-circle' : 'fa-info-circle'"></i>
                    {{ isCorrect(q) === true ? '回答正确' : isCorrect(q) === false ? '回答错误' : '题目提示' }}
                  </div>
                  <div class="text-sm">
                    <strong>参考答案：</strong>{{ q.answerText }}
                  </div>
                </div>
              </div>
              <button v-if="!answerSubmitted[q.id]" 
                      class="btn btn-primary min-w-[100px]" 
                      @click="checkAnswer(q)">
                提交答案
              </button>
            </div>
            
          </div>
        </div>
      </div>
      
      <!-- 训练底部完成按钮 -->
      <div class="flex justify-center mt-8 pb-8">
        <button class="btn btn-success btn-wide shadow-lg text-white" @click="exitTraining">
          <i class="fas fa-flag-checkered"></i> 提交
        </button>
      </div>
    </div>

    <!-- 个人基本信息与编辑弹窗 -->
    <dialog class="modal" :class="{ 'modal-open': showProfileModal }">
      <div class="modal-box w-11/12 max-w-4xl bg-base-100/95 backdrop-blur-sm">
        <h3 class="font-bold text-2xl mb-6 flex items-center gap-3">
          <i class="fas fa-user-edit text-primary"></i>
          个人基本信息
        </h3>
        
        <!-- 个人信息表单 -->
        <div class="grid grid-cols-1 md:grid-cols-2 gap-x-8 gap-y-6">
          <div v-for="(field, key) in [
            { key: 'userName' as keyof User, label: '姓名', icon: 'fa-user', type: 'text' },
            { key: 'userStudentNumber' as keyof User, label: '学号', icon: 'fa-id-card', type: 'text', readonly: true },
            { key: 'userTel' as keyof User, label: '电话', icon: 'fa-phone', type: 'tel' },
            { key: 'userEmail' as keyof User, label: '邮箱', icon: 'fa-envelope', type: 'email' },
            { key: 'userAcademy' as keyof User, label: '学院', icon: 'fa-university', type: 'text' },
            { key: 'userClass' as keyof User, label: '班级', icon: 'fa-users', type: 'text' }
          ]" :key="key"
          class="form-control">
            <label class="label">
              <span class="label-text flex items-center gap-2">
                <i :class="['fas', field.icon, 'text-primary']"></i>
                {{ field.label }}
              </span>
            </label>
            <input 
              :type="field.type"
              class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-colors shadow-sm"
              v-model="editedUser[field.key]"
              :readonly="!isEditing || field.readonly"
              :class="{ 'input-disabled bg-base-200 opacity-60': !isEditing || field.readonly }"
            >
          </div>

          <!-- 性别选择 -->
          <div class="form-control">
            <label class="label">
              <span class="label-text flex items-center gap-2">
                <i class="fas fa-venus-mars text-primary"></i>
                性别
              </span>
            </label>
            <select 
              class="select select-bordered h-12 bg-base-200/50 shadow-sm text-left py-0 leading-normal"
              :disabled="!isEditing"
              :class="{ 'select-disabled bg-base-200 opacity-60': !isEditing }"
              v-model="editedUser.userGender"
            >
              <option :value="1">男</option>
              <option :value="0">女</option>
            </select>
          </div>
        </div>

        <div class="modal-action mt-8 flex justify-end gap-3">
          <button 
            v-if="!isEditing"
            class="btn btn-primary gap-2"
            @click="startEdit"
          >
            <i class="fas fa-edit"></i>
            编辑资料
          </button>
          <div v-else class="flex gap-2">
            <button 
              class="btn btn-primary" 
              @click="saveEdit" 
              :disabled="isLoading"
            >
              <i class="fas" :class="isLoading ? 'fa-spinner fa-spin' : 'fa-save'"></i>
              <span>{{ isLoading ? '保存中...' : '保存' }}</span>
            </button>
            <button class="btn btn-ghost" @click="cancelEdit">取消编辑</button>
          </div>
          <button class="btn btn-outline" @click="closeProfileModal">关闭</button>
        </div>
      </div>
      <!-- 点击遮罩外围关闭弹窗 -->
      <form method="dialog" class="modal-backdrop" @click="closeProfileModal">
        <button>close</button>
      </form>
    </dialog>
  </div>
</template>

<style scoped>
.container-fluid {
  width: 100%;
  max-width: 100%;
  margin: 0 auto;
}

html, body {
  overflow-x: hidden;
  margin: 0;
  padding: 0;
  width: 100%;
}

/* 输入框动画 */
.input, .select {
  transition: all 0.3s ease;
}

.input:focus, .select:focus {
  transform: translateY(-1px);
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
}

/* 统计卡片动画 */
.stat {
  transition: all 0.3s ease;
}

.stat:hover {
  transform: translateY(-2px);
}

.stat-figure {
  transition: transform 0.3s ease;
}

.stat:hover .stat-figure {
  transform: scale(1.1);
}

/* 成就卡片动画 */
.achievement-card {
  transition: all 0.3s ease;
}

.achievement-card:hover:not(.opacity-50) {
  transform: translateY(-4px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
}

.achievement-card i {
  transition: transform 0.3s ease;
}

.achievement-card:hover:not(.opacity-50) i {
  transform: scale(1.2);
}

/* 头像悬浮效果 */
.avatar img {
  transition: all 0.3s ease;
}

.avatar:hover img {
  transform: scale(1.05);
}

/* 添加表单控件增强样式 */
.form-control .input,
.form-control .select {
  font-size: 1.05rem;
  padding: 0.75rem 1rem;
}

.label-text {
  font-weight: 500;
  font-size: 0.95rem;
}

.form-control i {
  font-size: 1.2rem;
}
</style> 