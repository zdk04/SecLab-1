<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { DEMO_ADMIN_CLASS_VIEWS } from '../../../mock/adminPresentation'

const router = useRouter()
const selectedClass = ref<string | null>(null)

type ClassActivity = {
  date: string
  event: string
}

type QuestionItem = {
  question: string
  options: string[]
  answer: string
  explanation: string
}

type RiskStudent = {
  userId: number
  name: string
  score: number
  level: 'high' | 'medium' | 'low'
  focus: string[]
  suggestion: string
}

type ClassViewData = {
  name: string
  courseName: string
  stats: {
    totalStudents: number
    avgScore: number
    completedCourses: number
    attendanceRate: string
    activeLevel: string
  }
  radarData: {
    labels: string[]
    series: number[]
  }
  weaknesses: string[]
  strengths: string[]
  recentActivity: ClassActivity[]
  errorAnalysis: QuestionItem[]
  aiGeneratedQuestions: QuestionItem[]
  aiSuggestion: string
  riskStudents: RiskStudent[]
}

const classesData: ClassViewData[] = [
  {
    name: '网络安全231班',
    courseName: DEMO_ADMIN_CLASS_VIEWS[0].courseName,
    stats: {
      totalStudents: DEMO_ADMIN_CLASS_VIEWS[0].studentCount,
      avgScore: 85.5,
      completedCourses: 15,
      attendanceRate: '98%',
      activeLevel: '高'
    },
    radarData: {
      labels: ['Web漏洞', '逆向分析', '密码学', '二进制安全', '应急响应'],
      series: [80, 65, 75, 70, 90]
    },
    weaknesses: ['CSRF跨站请求伪造', '堆栈溢出攻击'],
    strengths: ['SQL注入', '存储型XSS'],
    recentActivity: [
      { date: '2026-03-28', event: '全班完成《XSS漏洞综合实验》' },
      { date: '2026-03-25', event: '模块《Web基础》平均分达到90分' },
      { date: '2026-03-22', event: '本周活跃度年级第一' }
    ],
    errorAnalysis: [
      {
        question: '问题 1: 在Windows系统中，影子账户最常通过什么方式隐藏？',
        options: [
          'A) 修改注册表SAM中的用户类型字段。',
          'B) 修改账户的登录时间限制。',
          'C) 将账户名称设置为以$结尾。',
          'D) 在AD中禁用该账户。'
        ],
        answer: '正确答案：A',
        explanation: '在Windows中，较复杂的隐藏方式之一是直接修改 SAM 对应的类型值，使其借用现有管理员身份进行操作。'
      },
      {
        question: '问题 2: 下列哪项不是常用的漏洞扫描工具？',
        options: ['A) Nessus', 'B) OpenVAS', 'C) Metasploit', 'D) Nmap'],
        answer: '正确答案：C',
        explanation: 'Metasploit 更偏向漏洞利用与渗透测试框架，不是专门的大范围漏扫工具。'
      },
      {
        question: '问题 3: 在内网渗透测试中，常见的技术环节包括哪些？（多选）',
        options: ['A) 漏洞扫描', 'B) 社会工程学攻击', 'C) 权限提升', 'D) 数据收集'],
        answer: '正确答案：A, C, D',
        explanation: '进入内网后的核心环节通常是横向移动、提权和数据收集，而非外部钓鱼式社工。'
      }
    ],
    aiGeneratedQuestions: [
      {
        question: '为什么 toString() 方法可能成为利用链 Gadget 的一部分？',
        options: [],
        answer: '详见解析',
        explanation: 'toString() 可能在对象被隐式转换为字符串时自动触发，如果内部继续调用危险方法，就可能成为利用链连接点。'
      },
      {
        question: '以下哪种技术常用于绕过反序列化的安全机制？',
        options: ['A) 使用静态方法调用', 'B) 利用反射机制', 'C) 直接修改字节码', 'D) 增加序列化数据大小'],
        answer: '正确答案：B',
        explanation: '反射允许在运行时访问关键类、方法和属性，是很多 Java 反序列化利用链的关键技术。'
      }
    ],
    aiSuggestion: '该班级在 Windows 影子账户和反序列化原理等底层机制上掌握不够扎实。建议后续增加内网主机信息收集与权限分析专项实验，并加入 Java 反序列化代码审计练习册。',
    riskStudents: [
      { userId: 1008, name: '周书铭', score: 58, level: 'medium', focus: ['逆向分析', '二进制安全'], suggestion: '建议安排小班代码调试练习，强化调试器使用与调用栈理解。' },
      { userId: 1012, name: '何宇安', score: 46, level: 'high', focus: ['应急响应'], suggestion: '建议加强日志梳理和事件归因训练，避免分析路径跳步。' }
    ]
  },
  {
    name: '网络安全232班',
    courseName: DEMO_ADMIN_CLASS_VIEWS[1].courseName,
    stats: {
      totalStudents: DEMO_ADMIN_CLASS_VIEWS[1].studentCount,
      avgScore: 82.1,
      completedCourses: 12,
      attendanceRate: '95%',
      activeLevel: '中'
    },
    radarData: {
      labels: ['Web漏洞', '逆向分析', '密码学', '二进制安全', '应急响应'],
      series: [75, 70, 65, 60, 85]
    },
    weaknesses: ['SQL盲注技巧', '协议分析'],
    strengths: ['密码学基础', 'CSRF'],
    recentActivity: [
      { date: '2026-03-27', event: '5名同学获得课程优秀证书' },
      { date: '2026-03-26', event: '进入《中间件漏洞实战》阶段' },
      { date: '2026-03-20', event: '组建学习互助小组' }
    ],
    errorAnalysis: [
      {
        question: '问题 1: 黄金票据攻击的主要目的是什么？',
        options: [
          'A) 窃取域控制器的本地管理员密码。',
          'B) 伪造服务票据(TGS)。',
          'C) 伪造票据授权票据(TGT)以获取域内任意访问权限。',
          'D) 拦截NTLM流量。'
        ],
        answer: '正确答案：C',
        explanation: '攻击者获取 KRBTGT 哈希后，可自行伪造 TGT，从而伪造任意域内用户身份。'
      },
      {
        question: '问题 2: 以下哪种SQL注入类型是通过数据库响应时间差异来判断条件真假的？',
        options: ['A) 基于错误的注入', 'B) 布尔盲注', 'C) 时间盲注', 'D) 联合查询注入'],
        answer: '正确答案：C',
        explanation: '时间盲注利用 sleep 等延时函数，在条件满足时制造明显的响应延迟。'
      },
      {
        question: '问题 3: 哪些是防御SQL注入的最佳实践？（多选）',
        options: ['A) 使用ORM框架', 'B) 动态SQL语句', 'C) 最小权限原则', 'D) 详细的错误信息'],
        answer: '正确答案：A, C',
        explanation: '应该使用参数化或 ORM，并通过最小权限降低风险；动态 SQL 和错误详显都可能帮助攻击者。'
      }
    ],
    aiGeneratedQuestions: [
      {
        question: '以下哪些是防御SQL注入的有效方法？（多选）',
        options: [
          'A) 使用参数化查询',
          'B) 将数据库错误信息详细显示给用户',
          'C) 对用户输入进行严格过滤',
          'D) 使用管理员账户连接数据库'
        ],
        answer: '正确答案：A, C',
        explanation: '参数化查询把 SQL 结构与参数分离，配合输入校验效果最佳。'
      },
      {
        question: '请解释为什么参数化查询能有效防止SQL注入？',
        options: [],
        answer: '略（简答题）',
        explanation: '因为参数值只会作为数据处理，无法再改变原始 SQL 语句的语法结构。'
      }
    ],
    aiSuggestion: '该班级在域环境攻防和高级SQL注入利用上还不够熟练。建议在SQL系列实战中补充时间盲注与布尔盲注工具编写练习，并深入讲授 Kerberos 协议三个通信阶段。',
    riskStudents: [
      { userId: 1003, name: '陈思远', score: 48, level: 'high', focus: ['SQL盲注技巧', '协议分析'], suggestion: '建议优先补时间盲注脚本训练，并要求其完整记录报错与试探过程。' },
      { userId: 1017, name: '刘子涵', score: 57, level: 'medium', focus: ['协议分析'], suggestion: '建议配合抓包工具做三次完整的 Kerberos 流程复盘。' },
      { userId: 1024, name: '王嘉豪', score: 61, level: 'medium', focus: ['SQL盲注技巧'], suggestion: '建议安排专项错题回顾，逐步补齐条件判断与时间延迟构造。' }
    ]
  },
  {
    name: '信息安全231班',
    courseName: DEMO_ADMIN_CLASS_VIEWS[2].courseName,
    stats: {
      totalStudents: DEMO_ADMIN_CLASS_VIEWS[2].studentCount,
      avgScore: 88.9,
      completedCourses: 18,
      attendanceRate: '99%',
      activeLevel: '极高'
    },
    radarData: {
      labels: ['Web漏洞', '逆向分析', '密码学', '二进制安全', '应急响应'],
      series: [90, 85, 95, 80, 85]
    },
    weaknesses: ['文件上传Bypass', '提权漏洞'],
    strengths: ['密码学高阶', '逆向工程'],
    recentActivity: [
      { date: '2026-03-29', event: '全班完成本月所有基础实验考核' },
      { date: '2026-03-20', event: '在CTF模拟训练中获得年级第一' },
      { date: '2026-03-15', event: '多名学生提交高质量实验报告' }
    ],
    errorAnalysis: [
      {
        question: '问题 1: 在构建内网环境时，通常会将内部隔离在Host-only网络中，这是为什么？',
        options: [
          'A) Host-only模式可以获得更高带宽。',
          'B) NAT模式下无法进行端口映射以访问内网。',
          'C) Host-only提供了一个完全封闭且安全的测试环境。',
          'D) Host-only自动绕过防火墙。'
        ],
        answer: '正确答案：C',
        explanation: 'Host-only 创建的是封闭测试网络，适合内网与靶场实验隔离。'
      },
      {
        question: '问题 2: 一个完整的渗透测试报告应包含哪些部分？（多选）',
        options: ['A) 执行摘要', 'B) 测试方法和工具', 'C) 个人简历', 'D) 修复建议'],
        answer: '正确答案：A, B, D',
        explanation: '报告应关注项目结论、方法、利用链和修复建议，不需要测试人员简历细节。'
      },
      {
        question: '问题 3: 相比于普通输入过滤，哪种方法最有效防止SQL注入？',
        options: ['A) 输入业务逻辑验证', 'B) 参数化查询', 'C) 错误消息隐藏', 'D) 使用存储过程'],
        answer: '正确答案：B',
        explanation: '参数化查询在架构层面分离了 SQL 结构和参数，是最稳妥的做法。'
      }
    ],
    aiGeneratedQuestions: [
      {
        question: '为什么在渗透测试报告中需要包含漏洞利用详情？',
        options: [],
        answer: '略（简答题）',
        explanation: '漏洞利用详情能帮助客户理解实际危害、验证漏洞事实，并支撑风险优先级判断。'
      },
      {
        question: '请解释为什么反序列化过程可能导致远程代码执行？',
        options: [],
        answer: '略（简答题）',
        explanation: '某些语言的反序列化过程会自动触发对象生命周期方法，若处理不可信输入，就可能拼出可执行的 Gadget 链。'
      }
    ],
    aiSuggestion: '该班级整体能力强，但在测试报告撰写规范和虚拟机网络架构设计上仍有错误。建议补充《渗透测试文档编写与红队管理》课程，并开展高级白盒代码审计实验。',
    riskStudents: [
      { userId: 1030, name: '林一鸣', score: 63, level: 'medium', focus: ['提权漏洞'], suggestion: '建议补充 Linux 权限模型和 SUID/Capabilities 实战。' },
      { userId: 1033, name: '郭景行', score: 59, level: 'medium', focus: ['文件上传Bypass'], suggestion: '建议增加 MIME、后缀与解析链的对比实验。' }
    ]
  }
]

const currentClassData = computed(() => {
  return classesData.find((item) => item.name === selectedClass.value) || null
})

const activeLevelClass = (level: string) => {
  if (level.includes('极')) return 'badge-success'
  if (level.includes('高')) return 'badge-primary'
  if (level.includes('中')) return 'badge-warning'
  return 'badge-ghost'
}

const riskLevelClass = (level: RiskStudent['level']) => {
  if (level === 'high') return 'badge-error'
  if (level === 'medium') return 'badge-warning'
  return 'badge-success'
}

const riskLevelText = (level: RiskStudent['level']) => {
  if (level === 'high') return '高风险'
  if (level === 'medium') return '中风险'
  return '低风险'
}

const openStudentProfile = (studentId: number) => {
  router.push(`/admin/student-profile/${studentId}`)
}
</script>

<template>
  <div class="min-h-screen bg-base-100">
    <div class="container mx-auto p-4 max-w-[1400px]">
      <div v-if="!selectedClass">
        <div class="flex items-center mb-6 border-l-4 border-primary pl-4">
          <h1 class="text-2xl font-bold">班级管理与画像</h1>
          <span class="ml-4 text-sm bg-primary/10 text-primary py-1 px-3 rounded-full">支持多个班级概览、画像查看与重点学生跟进</span>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          <div
            v-for="cls in classesData"
            :key="cls.name"
            class="card border border-base-200 bg-base-100 shadow-xl cursor-pointer hover:shadow-2xl hover:-translate-y-1 transition-all duration-300 relative overflow-hidden"
            @click="selectedClass = cls.name"
          >
            <div class="absolute top-0 right-0 w-32 h-32 bg-primary/5 rounded-bl-full -z-0"></div>

            <div class="card-body z-10">
              <div class="flex justify-between items-start gap-3">
                <h2 class="card-title text-2xl text-base-content">{{ cls.name }}</h2>
                <div class="badge" :class="activeLevelClass(cls.stats.activeLevel)">{{ cls.stats.activeLevel }}活跃</div>
              </div>

              <div class="divider mt-2 mb-2"></div>

              <div class="grid grid-cols-2 gap-y-4 gap-x-2 mt-2">
                <div class="flex flex-col">
                  <span class="text-xs text-base-content/50 uppercase tracking-wider">班级人数</span>
                  <span class="text-xl font-semibold">{{ cls.stats.totalStudents }} <span class="text-sm font-normal text-base-content/60">人</span></span>
                </div>
                <div class="flex flex-col">
                  <span class="text-xs text-base-content/50 uppercase tracking-wider">出勤率</span>
                  <span class="text-xl font-semibold text-success">{{ cls.stats.attendanceRate }}</span>
                </div>
                <div class="flex flex-col">
                  <span class="text-xs text-base-content/50 uppercase tracking-wider">平均分</span>
                  <span class="text-xl font-semibold text-secondary">{{ cls.stats.avgScore }} <span class="text-sm font-normal text-base-content/60">分</span></span>
                </div>
                <div class="flex flex-col">
                  <span class="text-xs text-base-content/50 uppercase tracking-wider">人均完成课程</span>
                  <span class="text-xl font-semibold text-accent">{{ cls.stats.completedCourses }} <span class="text-sm font-normal text-base-content/60">门</span></span>
                </div>
              </div>

              <div class="mt-6 flex justify-end">
                <button class="btn btn-sm btn-ghost text-primary hover:bg-primary hover:text-white transition-colors group">
                  管理班级
                  <svg xmlns="http://www.w3.org/2000/svg" class="h-4 w-4 ml-1 transform group-hover:translate-x-1 transition-transform" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l-7 7m7-7H3" />
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-else>
        <div class="flex items-center justify-between mb-8 flex-wrap gap-4">
          <div class="flex items-center gap-4 flex-wrap">
            <button class="btn btn-sm btn-ghost gap-2 hover:bg-base-200" @click="selectedClass = null">
              <svg xmlns="http://www.w3.org/2000/svg" class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18" />
              </svg>
              返回概览
            </button>
            <div class="h-6 w-px bg-base-300 hidden md:block"></div>
            <h1 class="text-3xl font-bold bg-clip-text text-transparent bg-gradient-to-r from-primary to-secondary">
              {{ selectedClass }}
            </h1>
            <span class="badge badge-lg badge-outline">{{ currentClassData?.stats.totalStudents }}人</span>
          </div>
          <div class="text-sm text-base-content/60">课程：{{ currentClassData?.courseName }}</div>
        </div>

        <div v-if="currentClassData" class="grid grid-cols-1 lg:grid-cols-12 gap-8">
          <div class="lg:col-span-5 flex flex-col gap-8">
            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <h3 class="flex items-center gap-2 text-lg font-bold border-b border-base-200 pb-3 mb-4">
                  <i class="fas fa-chart-column text-primary"></i>
                  关键数据
                </h3>

                <div class="flex flex-col gap-5">
                  <div class="flex justify-between items-center">
                    <span class="text-base-content/70">班级平均分</span>
                    <span class="text-2xl font-bold text-primary">{{ currentClassData.stats.avgScore }}</span>
                  </div>
                  <div class="w-full bg-base-200 rounded-full h-2">
                    <div class="bg-primary h-2 rounded-full" :style="{ width: currentClassData.stats.avgScore + '%' }"></div>
                  </div>

                  <div class="flex justify-between items-center mt-2">
                    <span class="text-base-content/70">人均完成课程</span>
                    <span class="text-2xl font-bold text-secondary">{{ currentClassData.stats.completedCourses }}</span>
                  </div>

                  <div class="flex justify-between items-center mt-2">
                    <span class="text-base-content/70">出勤率</span>
                    <span class="text-2xl font-bold text-success">{{ currentClassData.stats.attendanceRate }}</span>
                  </div>
                </div>
              </div>
            </div>

            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <h3 class="flex items-center gap-2 text-lg font-bold border-b border-base-200 pb-3 mb-4">
                  <i class="fas fa-bolt text-accent"></i>
                  能力倾向
                </h3>

                <div class="mb-5">
                  <div class="flex items-center gap-2 mb-3">
                    <div class="w-2 h-2 rounded-full bg-success"></div>
                    <strong class="text-base">优势领域</strong>
                  </div>
                  <div class="flex flex-wrap gap-2">
                    <span
                      v-for="item in currentClassData.strengths"
                      :key="item"
                      class="px-3 py-1 bg-success/10 text-success rounded-md text-sm font-medium border border-success/20"
                    >
                      {{ item }}
                    </span>
                  </div>
                </div>

                <div>
                  <div class="flex items-center gap-2 mb-3">
                    <div class="w-2 h-2 rounded-full bg-error"></div>
                    <strong class="text-base">薄弱环节</strong>
                  </div>
                  <div class="flex flex-wrap gap-2">
                    <span
                      v-for="item in currentClassData.weaknesses"
                      :key="item"
                      class="px-3 py-1 bg-error/10 text-error rounded-md text-sm font-medium border border-error/20"
                    >
                      {{ item }}
                    </span>
                  </div>
                </div>
              </div>
            </div>

            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <h3 class="flex items-center gap-2 text-lg font-bold mb-6">
                  <i class="fas fa-chart-bar text-info"></i>
                  各维度能力评分图
                </h3>

                <div class="w-full bg-base-200/50 rounded-2xl p-6 px-8 flex flex-col gap-5">
                  <div v-for="(label, index) in currentClassData.radarData.labels" :key="label" class="relative">
                    <div class="flex justify-between items-end mb-2">
                      <span class="text-base font-medium">{{ label }}</span>
                      <span class="text-sm font-bold bg-base-100 px-2 py-1 rounded shadow-sm">
                        {{ currentClassData.radarData.series[index] }} / 100
                      </span>
                    </div>
                    <div class="w-full bg-base-300 h-3 rounded-full overflow-hidden">
                      <div
                        class="bg-gradient-to-r from-info to-primary h-full rounded-full transition-all duration-1000 ease-out"
                        :style="{ width: currentClassData.radarData.series[index] + '%' }"
                      ></div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <h3 class="flex items-center gap-2 text-lg font-bold border-b border-base-200 pb-3 mb-6">
                  <i class="fas fa-clock text-warning"></i>
                  近期重大动态
                </h3>

                <div class="px-4">
                  <ul class="steps steps-vertical relative">
                    <li v-for="activity in currentClassData.recentActivity" :key="`${activity.date}-${activity.event}`" class="step step-primary min-h-[5rem]">
                      <div class="flex flex-col text-left py-1 px-4 ml-2 my-2 bg-base-200/40 rounded-lg border border-base-200 w-full hover:bg-base-200 transition-colors">
                        <span class="text-xs font-semibold text-primary/70 mb-1 flex items-center gap-2">
                          <i class="fas fa-calendar-days"></i>
                          {{ activity.date }}
                        </span>
                        <span class="text-base text-base-content/90 font-medium">{{ activity.event }}</span>
                      </div>
                    </li>
                  </ul>
                </div>
              </div>
            </div>
          </div>

          <div class="lg:col-span-7 flex flex-col gap-8">
            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <h3 class="flex items-center gap-2 text-lg font-bold border-b border-base-200 pb-3 mb-6">
                  <span class="text-2xl">🎯</span>
                  班级高频易错点专项库与个性化建议
                </h3>

                <div class="max-h-[500px] overflow-y-auto pr-2 custom-scrollbar">
                  <div
                    v-for="(err, idx) in currentClassData.errorAnalysis"
                    :key="`err-${idx}`"
                    class="bg-base-200/50 p-5 rounded-xl border border-base-300 mb-6"
                  >
                    <h4 class="font-bold text-lg mb-3 text-base-content">{{ err.question }}</h4>
                    <div class="space-y-2 mb-4 pl-4 border-l-2 border-primary/30">
                      <p v-for="(opt, optIndex) in err.options" :key="`opt-${optIndex}`" class="text-base-content/80 text-sm">{{ opt }}</p>
                    </div>
                    <div class="flex items-center mb-4">
                      <span class="badge badge-success gap-2 font-bold px-3 py-3">{{ err.answer }}</span>
                    </div>
                    <div class="text-sm bg-base-100 p-4 rounded-lg border border-info/30 shadow-sm relative overflow-hidden">
                      <div class="absolute left-0 top-0 bottom-0 w-1 bg-info"></div>
                      <span class="font-bold text-info block mb-1">解析：</span>
                      <span class="text-base-content/80 leading-relaxed">{{ err.explanation }}</span>
                    </div>
                  </div>
                </div>

                <div v-if="currentClassData.aiGeneratedQuestions.length" class="mt-8 border-t border-base-200 pt-6">
                  <div class="flex items-center gap-2 mb-4">
                    <div class="bg-gradient-to-r from-secondary to-primary p-1.5 rounded-lg text-white">
                      <i class="fas fa-wand-magic-sparkles h-5 w-5"></i>
                    </div>
                    <h3 class="text-lg font-bold text-base-content">
                      AI 智能生成专属练习题
                      <span class="text-xs font-normal ml-2 text-base-content/50">基于班级画像定制</span>
                    </h3>
                  </div>

                  <div class="space-y-4 max-h-[350px] overflow-y-auto pr-2 custom-scrollbar">
                    <div
                      v-for="(aiQ, idx) in currentClassData.aiGeneratedQuestions"
                      :key="`aiq-${idx}`"
                      class="bg-secondary/5 rounded-xl p-5 border border-secondary/20 shadow-sm relative overflow-hidden group hover:border-secondary/40 transition-colors"
                    >
                      <div class="absolute right-0 top-0 w-16 h-16 bg-gradient-to-bl from-secondary/10 to-transparent -z-0"></div>
                      <h4 class="font-bold text-base mb-3 text-base-content relative z-10 flex gap-2">
                        <span class="text-secondary opacity-60">Q.</span>
                        {{ aiQ.question }}
                      </h4>
                      <div v-if="aiQ.options.length > 0" class="space-y-2 mb-3 pl-4 border-l-2 border-secondary/30 relative z-10">
                        <p v-for="(opt, optIndex) in aiQ.options" :key="`aiopt-${optIndex}`" class="text-base-content/80 text-sm">{{ opt }}</p>
                      </div>
                      <div class="text-sm mt-4 pt-3 border-t border-secondary/10 flex flex-col gap-2 relative z-10">
                        <span class="text-success font-bold flex items-center gap-1 bg-success/10 w-fit px-2 py-1 rounded">
                          <i class="fas fa-check"></i>
                          参考答案：{{ aiQ.answer }}
                        </span>
                        <div v-if="aiQ.explanation" class="text-base-content/70 mt-2 bg-base-100 p-3 rounded-lg text-sm border border-base-200 leading-relaxed shadow-inner">
                          <span class="font-bold text-secondary mr-1">参考解析：</span>{{ aiQ.explanation }}
                        </div>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="alert bg-primary/10 border border-primary/20 text-base-content shadow-sm flex items-start gap-4 mt-6">
                  <i class="fas fa-circle-info stroke-primary shrink-0 w-6 h-6 mt-1 text-primary"></i>
                  <div>
                    <h3 class="font-bold text-primary mb-1">后续教学侧重点建议</h3>
                    <div class="text-sm leading-relaxed opacity-90">{{ currentClassData.aiSuggestion }}</div>
                  </div>
                </div>
              </div>
            </div>

            <div class="card bg-base-100 shadow-xl border border-base-200">
              <div class="card-body p-6">
                <div class="flex items-center justify-between gap-4 mb-4 flex-wrap">
                  <h3 class="flex items-center gap-2 text-lg font-bold">
                    <i class="fas fa-user-shield text-error"></i>
                    重点关注学生
                  </h3>
                  <span class="badge badge-outline">{{ currentClassData.riskStudents.length }} 人需关注</span>
                </div>

                <div class="overflow-x-auto">
                  <table class="table">
                    <thead>
                      <tr>
                        <th>学生</th>
                        <th>综合分</th>
                        <th>风险等级</th>
                        <th>关注点</th>
                        <th>教师建议</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="student in currentClassData.riskStudents" :key="student.userId">
                        <td>
                          <button class="font-bold text-primary hover:underline" @click="openStudentProfile(student.userId)">
                            {{ student.name }}
                          </button>
                          <div class="text-xs opacity-60">ID: {{ student.userId }}</div>
                        </td>
                        <td class="font-bold">{{ student.score }}</td>
                        <td>
                          <span class="badge" :class="riskLevelClass(student.level)">{{ riskLevelText(student.level) }}</span>
                        </td>
                        <td>
                          <div class="flex flex-wrap gap-2">
                            <span v-for="item in student.focus" :key="item" class="badge badge-ghost">{{ item }}</span>
                          </div>
                        </td>
                        <td class="max-w-md text-sm text-base-content/70">{{ student.suggestion }}</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}

.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}

.custom-scrollbar::-webkit-scrollbar-thumb {
  background-color: rgba(156, 163, 175, 0.3);
  border-radius: 20px;
}

.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background-color: rgba(156, 163, 175, 0.5);
}
</style>
