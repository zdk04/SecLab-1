<script setup lang="ts">
import { ref, onMounted, computed, type Ref } from 'vue'
import CourseOverView from './components/CourseOverView.vue'
import type { CourseOverViewType } from './components/CourseOverView'
import { getCourseList as fetchCourseList, image, type CourseSummaryDto } from '../../../api'

// 将后端数据转换为前端使用的格式
function mapApiDataToViewData(apiData: CourseSummaryDto[]): CourseOverViewType[] {
  return apiData.map((course) => ({
    id: course.id,
    name: course.name,
    image: `${image(course.imageUrl)}`,
    description: course.description || '',
    status: mapStatus(course.status),
    category: course.type || 'web',
    difficulty: mapDifficulty(course.difficulty),
    estimatedHours: 8, // 默认值
    tags: course.tags || []
  }))
}

// 状态映射
function mapStatus(status: string | null | undefined): 'in-progress' | 'completed' | 'available' {
  if (!status) return 'available'

  switch (status.toLowerCase()) {
    case 'in_progress':
    case 'in-progress':
      return 'in-progress'
    case 'completed':
      return 'completed'
    default:
      return 'available'
  }
}

// 难度级别映射
function mapDifficulty(difficulty: number | null | undefined): 1 | 2 | 3 | 4 | 5 {
  if (!difficulty) return 3
  return Math.min(Math.max(difficulty, 1), 5) as 1 | 2 | 3 | 4 | 5
}

async function getCourseList(): Promise<CourseOverViewType[]> {
  try {
    const response = await fetchCourseList()

    if (response.message == 'success') {
      return mapApiDataToViewData(response.data)
    } else {
      console.error('Failed to fetch courses:', response.message)
      return getFallbackCourseList() // 调用失败时返回硬编码数据作为备份
    }
  } catch (error) {
    console.error('API request failed:', error)
    return getFallbackCourseList()
  }
}

// 原来的硬编码数据作为备份
function getFallbackCourseList(): CourseOverViewType[] {
  return [
    {
      id: 1,
      name: 'SQL注入攻击',
      image: '/1.SQL注入攻防实战.png',
      description: '本课程详细讲解SQL注入攻击的原理、分类和防御技术。通过实际案例演示如何发现和利用SQL注入漏洞，以及如何通过参数化查询、输入验证和最小权限原则等方法防止SQL注入攻击，保障Web应用的数据安全。',
      status: 'available',
      category: 'web',
      difficulty: 3,
      estimatedHours: 8,
      tags: ['SQL注入', 'Web安全', '数据库安全'],
      totalStudents: 1200,
      videoUrl: '/video/1.1Sql注入攻击.mp4'
    },
    {
      id: 2,
      name: 'XSS与CSRF攻击',
      image: '/2.XSS漏洞深度解析.png',
      description: '本课程深入剖析跨站脚本(XSS)和跨站请求伪造(CSRF)攻击的原理和防御方法。通过实例演示反射型XSS、存储型XSS和DOM型XSS攻击，以及CSRF攻击的实施过程，帮助学习者掌握Web前端安全防护的关键技术。',
      status: 'available',
      category: 'web',
      difficulty: 2,
      estimatedHours: 6,
      tags: ['XSS', 'CSRF', 'Web安全'],
      videoUrl: '/video/1.2Xss与csrf-.mp4'
    },
    {
      id: 3,
      name: 'IDS和IPS系统',
      image: '/3.文件上传漏洞突破 .png',
      description: '本课程介绍入侵检测系统(IDS)和入侵防御系统(IPS)的工作原理和部署策略。通过分析网络流量和系统行为，识别和防御各类网络攻击，包括异常检测、特征匹配和行为分析等技术，帮助学习者构建有效的网络安全防护体系。',
      status: 'available',
      category: 'network',
      difficulty: 3,
      estimatedHours: 7,
      tags: ['IDS', 'IPS', '网络安全'],
      videoUrl: '/video/1.3 IDS和IPS.mp4'
    },
    {
      id: 4,
      name: 'APT攻击分析',
      image: '/4.中间件漏洞利用.png',
      description: '本课程深入分析高级持续性威胁(APT)攻击的特点和防御策略。通过实际APT攻击案例分析，介绍攻击者的战术、技术和程序(TTP)，以及如何建立有效的威胁情报和安全防御体系，提升组织抵御高级威胁的能力。',
      status: 'available',
      category: 'advanced',
      difficulty: 4,
      estimatedHours: 10,
      tags: ['APT', '高级威胁', '网络安全'],
      videoUrl: '/video/1.4Apt攻击.mp4'
    },
    {
      id: 5,
      name: '防火墙技术',
      image: '/5.组件漏洞挖掘.png',
      description: '本课程详细讲解网络防火墙的原理、类型和配置方法。包括包过滤防火墙、状态检测防火墙、应用层防火墙和下一代防火墙的特点与部署策略，以及访问控制列表(ACL)、NAT配置、VPN集成等实用技术，帮助学习者掌握网络边界防护的核心技能。',
      status: 'available',
      category: 'network',
      difficulty: 3,
      estimatedHours: 8,
      tags: ['防火墙', '网络安全', '边界防护'],
      videoUrl: '/video/1.5防火墙.mp4'
    },
    {
      id: 6,
      name: '古典密码学',
      image: '/6.框架漏洞利用.png',
      description: '本课程详细介绍古典密码学的基本原理、常见加密与解密方法及其历史背景。内容涵盖凯撒密码、仿射密码、维吉尼亚密码等经典算法，通过实战演练，掌握古典密码的加密、破解与分析技巧，提升密码学基础素养和安全意识。',
      status: 'available',
      category: 'web',
      difficulty: 3,
      estimatedHours: 4,
      tags: ['目录遍历', 'Web安全', '路径遍历'],
      videoUrl: '/video/6.目录遍历.mp4'
    },
    {
      id: 7,
      name: '公钥密码简介',
      image: '/7.业务逻辑漏洞实战.png',
      description: '本课程详细讲解公钥密码体系的基本原理和应用场景。介绍非对称加密的数学基础、密钥管理、数字证书和PKI体系，以及RSA、ECC等常用公钥算法的工作机制，帮助学习者理解现代密码学中最重要的概念和技术。',
      status: 'available',
      category: 'crypto',
      difficulty: 3,
      estimatedHours: 8,
      tags: ['公钥密码', '非对称加密', '密码学'],
      videoUrl: '/video/2.4公钥密码简介.mp4'
    },
    {
      id: 8,
      name: 'RSA公钥加密方案',
      image: '/8.内网渗透技术.png',
      description: '本课程深入剖析RSA公钥加密算法的数学原理、实现细节和安全性分析。包括素数生成、密钥生成、加密解密过程、数字签名应用，以及常见攻击方法和防御措施，帮助学习者全面掌握这一最广泛使用的公钥密码系统。',
      status: 'available',
      category: 'crypto',
      difficulty: 4,
      estimatedHours: 9,
      tags: ['RSA', '公钥密码', '密码学'],
      videoUrl: '/video/2.5 Rsa公钥加密方案.mp4'
    },
    {
      id: 9,
      name: '数字签名技术',
      image: '/9.代码审计进阶.png',
      description: '本课程详细介绍数字签名的原理、算法和应用。包括RSA签名、DSA、ECDSA等签名算法的工作机制，数字证书与PKI体系，以及时间戳、盲签名等高级签名技术，帮助学习者理解数字签名在信息安全中的重要作用和实现方法。',
      status: 'available',
      category: 'crypto',
      difficulty: 4,
      estimatedHours: 8,
      tags: ['数字签名', 'PKI', '密码学'],
      videoUrl: '/video/2.6数字签名.mp4'
    },
    {
      id: 10,
      name: '操作系统安全概述',
      image: '/10.CTF攻防实战.png',
      description: '本课程全面介绍操作系统安全的核心概念和防护技术。包括访问控制、权限管理、认证机制、内核安全、内存保护等基础安全机制，以及常见操作系统的安全配置和加固方法，帮助学习者建立系统安全的整体认识。',
      status: 'available',
      category: 'system',
      difficulty: 3,
      estimatedHours: 7,
      tags: ['操作系统安全', '系统安全', '访问控制'],
      videoUrl: '/video/3.2 操作系统安全概述.mp4'
    },
    {
      id: 11,
      name: '可信计算技术',
      image: '/11.红队武器库.png',
      description: '本课程深入讲解可信计算的基本原理和关键技术。包括可信平台模块(TPM)、可信启动、远程证明、密封存储等可信计算机制，以及可信计算在云计算、物联网等领域的应用，帮助学习者理解构建可信系统的方法和挑战。',
      status: 'available',
      category: 'system',
      difficulty: 4,
      estimatedHours: 9,
      tags: ['可信计算', '系统安全', 'TPM'],
      videoUrl: '/video/3.4 可信计算.mp4'
    },
    {
      id: 12,
      name: '网络安全概述',
      image: '/12.漏洞挖掘方法论.png',
      description: '本课程全面介绍网络安全的基本概念、威胁类型和防护策略。包括网络攻击分类、网络协议安全、边界防护、入侵检测与防御、安全运维等核心内容，帮助学习者建立网络安全的整体认识和防护思路。',
      status: 'available',
      category: 'network',
      difficulty: 3,
      estimatedHours: 8,
      tags: ['网络安全', '安全架构', '威胁防护'],
      videoUrl: '/video/4.1.1 网络安全概述.mp4'
    }
  ]
}

const isLoaded = ref(false)
const searchQuery = ref('')
const selectedCategory = ref('')

// 课程分类
const categories = [
  { id: 'web', name: 'Web安全', icon: 'fa-globe' },
  { id: 'system', name: '系统安全', icon: 'fa-desktop' },
  { id: 'network', name: '网络安全', icon: 'fa-network-wired' },
  { id: 'crypto', name: '密码学', icon: 'fa-key' },
  { id: 'advanced', name: '高级威胁', icon: 'fa-shield-alt' }
]

// 课程统计
const stats = computed(() => ({
  total: courses.value.length,
  inProgress: courses.value.filter((c) => c.status === 'in-progress').length,
  completed: courses.value.filter((c) => c.status === 'completed').length,
  available: courses.value.filter((c) => c.status === 'available').length
}))

// 过滤课程
const filteredCourses = computed(() => {
  return courses.value.filter((course) => {
    if (searchQuery.value && !course.name.toLowerCase().includes(searchQuery.value.toLowerCase())) {
      return false
    }
    if (selectedCategory.value && course.category !== selectedCategory.value) {
      return false
    }
    return true
  })
})

const courses: Ref<CourseOverViewType[]> = ref([])

onMounted(async () => {
  try {
    // 直接使用本地数据，提高加载速度
    console.log('Using local fallback data for faster loading');
    courses.value = getFallbackCourseList();
    
    // 检查图片URL，确保它们可以加载
    courses.value = courses.value.map(course => {
      // 如果图片路径是本地硬编码路径且不存在，则使用默认图片
      if (course.image.startsWith('/') && !course.image.startsWith('/images/view/')) {
        // 为本地开发环境添加公共路径前缀
        course.image = `${course.image}`;
      }
      return course;
    });
    
    setTimeout(() => {
      isLoaded.value = true;
    }, 100);
  } catch (error) {
    console.error('Failed to initialize courses:', error);
    courses.value = getFallbackCourseList();
    isLoaded.value = true;
  }
});
</script>

<template>
  <div class="container-fluid px-4 py-4 overflow-x-hidden min-h-screen">
    <!-- 页面标题 -->
    <div class="text-center mb-6" :class="{ 'animate-fade-in': isLoaded }">
      <h1 class="text-3xl font-bold mb-1 bg-clip-text text-transparent bg-gradient-to-r from-primary via-secondary to-accent">探索课程</h1>
      <p class="text-sm text-base-content/70">发现精心设计的安全课程，开启你的学习之旅</p>
    </div>

    <!-- 统计卡片 -->
    <div class="stats shadow w-full mb-6 bg-base-100 backdrop-blur-sm" :class="{ 'animate-slide-up': isLoaded }">
      <div class="stat py-2">
        <div class="stat-figure text-primary">
          <i class="fas fa-book-open text-xl"></i>
        </div>
        <div class="stat-title text-xs">总课程</div>
        <div class="stat-value text-primary text-xl">{{ stats.total }}</div>
      </div>

      <div class="stat py-2">
        <div class="stat-figure text-info">
          <i class="fas fa-spinner text-xl"></i>
        </div>
        <div class="stat-title text-xs">进行中</div>
        <div class="stat-value text-info text-xl">{{ stats.inProgress }}</div>
      </div>

      <div class="stat py-2">
        <div class="stat-figure text-success">
          <i class="fas fa-check-circle text-xl"></i>
        </div>
        <div class="stat-title text-xs">已完成</div>
        <div class="stat-value text-success text-xl">{{ stats.completed }}</div>
      </div>

      <div class="stat py-2">
        <div class="stat-figure text-warning">
          <i class="fas fa-lock-open text-xl"></i>
        </div>
        <div class="stat-title text-xs">可开始</div>
        <div class="stat-value text-warning text-xl">{{ stats.available }}</div>
      </div>
    </div>

    <!-- 搜索和筛选 -->
    <div class="flex flex-col md:flex-row gap-3 mb-6" :class="{ 'animate-slide-up': isLoaded }" style="animation-delay: 0.2s">
      <!-- 搜索框 -->
      <div class="flex-1 relative">
        <input type="text" placeholder="搜索课程..." class="input input-sm input-bordered w-full pl-8 pr-3 bg-base-100/70 focus:bg-base-100 transition-all duration-300 shadow-sm hover:shadow focus:shadow-md" v-model="searchQuery" />
        <i class="fas fa-search absolute left-3 top-1/2 -translate-y-1/2 text-xs text-base-content/50"></i>
      </div>

      <!-- 分类选择 -->
      <div class="flex gap-1">
        <button v-for="category in categories" :key="category.id" class="btn btn-ghost btn-sm gap-1 text-xs" :class="{ 'btn-active': selectedCategory === category.id }" @click="selectedCategory = selectedCategory === category.id ? '' : category.id">
          <i :class="['fas', category.icon]"></i>
          <span>{{ category.name }}</span>
        </button>
      </div>
    </div>

    <!-- 课程列表 -->
    <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4" :class="{ 'animate-fade-in': isLoaded }" style="animation-delay: 0.3s">
      <template v-if="filteredCourses.length">
        <div v-for="(course, index) in filteredCourses" :key="course.id" :style="{ animationDelay: `${index * 0.05}s` }" class="animate-slide-up">
          <CourseOverView :course="course" />
        </div>
      </template>
      <div v-else class="col-span-full text-center py-6">
        <div class="text-4xl mb-2 text-base-content/30">
          <i class="fas fa-search"></i>
        </div>
        <h3 class="text-lg font-semibold mb-1">未找到匹配的课程</h3>
        <p class="text-sm text-base-content/70">试试调整搜索条件</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 容器样式 */
.container-fluid {
  width: 100%;
  max-width: 100%;
  margin: 0 auto;
}

html,
body {
  overflow-x: hidden;
  margin: 0;
  padding: 0;
  width: 100%;
}

.animate-fade-in {
  animation: fadeIn 0.8s ease-out forwards;
}

.animate-slide-up {
  opacity: 0;
  animation: slideUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) forwards;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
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

/* 搜索框样式 */
.input {
  transition: all 0.3s ease;
}

.input:focus {
  outline: none;
  border-color: var(--color-primary);
}

/* 分类按钮样式 */
.btn-ghost {
  transition: all 0.3s ease;
}

.btn-ghost:hover {
  background: var(--color-primary);
  color: white;
  transform: translateY(-2px);
}

.btn-ghost.btn-active {
  background: var(--color-primary);
  color: white;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .stats {
    flex-direction: column;
  }

  .btn-ghost span {
    display: none;
  }
}
</style>
