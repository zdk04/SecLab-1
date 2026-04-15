<script setup lang="ts">
import { ref, reactive } from 'vue'
import type { RegisterForm } from '../../../types/auth'

const emit = defineEmits(['register'])

const registerForm = ref<RegisterForm>({
  userStudentNumber: '',
  userPassword: '',
  userName: '',
  userEmail: '',
  userTel: '',
  userGender: 1, // 确保默认值是数字类型
  userAcademy: '网络安全学院',
  userClass: '网络安全232班',
  userImage: ''
})

// 头像上传相关
const avatarPreview = ref('')
const fileInput = ref<HTMLInputElement | null>(null)

// 处理头像上传
const handleAvatarUpload = (event: Event) => {
  const input = event.target as HTMLInputElement
  if (input.files && input.files[0]) {
    const file = input.files[0]
    
    // 验证文件类型
    if (!file.type.match('image.*')) {
      alert('请上传图片文件')
      return
    }
    
    // 验证文件大小（最大2MB）
    if (file.size > 2 * 1024 * 1024) {
      alert('图片大小不能超过2MB')
      return
    }
    
    // 创建FileReader读取文件
    const reader = new FileReader()
    reader.onload = (e) => {
      if (e.target) {
        // 将图片转为base64格式
        avatarPreview.value = e.target.result as string
        registerForm.value.userImage = e.target.result as string
      }
    }
    reader.readAsDataURL(file)
  }
}

// 触发文件选择
const triggerFileInput = () => {
  if (fileInput.value) {
    fileInput.value.click()
  }
}

// 移除头像
const removeAvatar = () => {
  avatarPreview.value = ''
  registerForm.value.userImage = ''
  if (fileInput.value) {
    fileInput.value.value = ''
  }
}

// 学院列表
const academies = [
  '网络安全学院',
  '计算机科学学院',
  '软件工程学院',
  '人工智能学院',
  '数据科学学院'
]

// 班级列表 - 根据学院动态变化
const getClasses = (academy: string) => {
  switch (academy) {
    case '网络安全学院':
      return ['网络安全231班', '网络安全232班', '网络安全233班']
    case '计算机科学学院':
      return ['计算机科学231班', '计算机科学232班', '计算机科学233班']
    case '软件工程学院':
      return ['软件工程231班', '软件工程232班', '软件工程233班']
    case '人工智能学院':
      return ['人工智能231班', '人工智能232班', '人工智能233班']
    case '数据科学学院':
      return ['数据科学231班', '数据科学232班', '数据科学233班']
    default:
      return ['默认班级1', '默认班级2', '默认班级3']
  }
}

// 当前可选班级
const availableClasses = ref(getClasses(registerForm.value.userAcademy))

// 监听学院变化，更新班级列表
const updateClasses = () => {
  availableClasses.value = getClasses(registerForm.value.userAcademy)
  // 重置班级选择为第一个选项
  registerForm.value.userClass = availableClasses.value[0]
}

const errors = reactive({
  userStudentNumber: '',
  userPassword: '',
  userName: '',
  userEmail: '',
  userTel: ''
})

const handleSubmit = () => {
  // 清空错误信息
  errors.userStudentNumber = '';
  errors.userPassword = '';
  errors.userName = '';
  errors.userEmail = '';
  errors.userTel = '';
  
  // 表单验证
  let isValid = true;
  
  // 验证学号长度
  if (registerForm.value.userStudentNumber.length > 13) {
    errors.userStudentNumber = '学号不能超过13个字符';
    isValid = false;
  }
  
  // 其他验证...
  if (!registerForm.value.userName) {
    errors.userName = '请输入姓名';
    isValid = false;
  }
  
  if (!registerForm.value.userEmail) {
    errors.userEmail = '请输入邮箱';
    isValid = false;
  }
  
  // 确保性别是数字类型
  if (typeof registerForm.value.userGender !== 'number') {
    console.log('转换性别数据类型，原始值:', registerForm.value.userGender, '类型:', typeof registerForm.value.userGender);
    // 使用非空断言，确保TypeScript知道这里不会是undefined
    const genderValue = registerForm.value.userGender || '1';
    registerForm.value.userGender = genderValue === '1' || genderValue === '男' ? 1 : 0;
    console.log('转换后:', registerForm.value.userGender, '类型:', typeof registerForm.value.userGender);
  }
  
  // 如果验证通过，提交表单
  if (isValid) {
    console.log('提交注册表单，性别值:', registerForm.value.userGender, '类型:', typeof registerForm.value.userGender);
    emit('register', registerForm.value)
  }
}
</script>

<template>
  <form @submit.prevent="handleSubmit" class="animate__animated animate__fadeIn">
    <!-- 头像上传区域 -->
    <div class="flex justify-center mb-6 animate__animated animate__fadeIn" style="--animate-delay: 0.1s">
      <div class="relative group">
        <div class="avatar">
          <div class="w-24 h-24 rounded-full ring-4 ring-primary shadow-lg bg-base-200 flex items-center justify-center overflow-hidden">
            <img v-if="avatarPreview" :src="avatarPreview" alt="头像预览" class="w-full h-full object-cover" />
            <i v-else class="fas fa-user text-4xl text-base-content/30"></i>
          </div>
        </div>
        
        <!-- 上传按钮 -->
        <div class="absolute -bottom-2 -right-2 flex gap-2">
          <button 
            type="button"
            class="btn btn-circle btn-sm btn-primary"
            @click="triggerFileInput"
            title="上传头像"
          >
            <i class="fas fa-camera"></i>
          </button>
          <button 
            v-if="avatarPreview"
            type="button"
            class="btn btn-circle btn-sm btn-error"
            @click="removeAvatar"
            title="移除头像"
          >
            <i class="fas fa-times"></i>
          </button>
        </div>
        
        <!-- 隐藏的文件输入 -->
        <input 
          type="file" 
          ref="fileInput"
          @change="handleAvatarUpload" 
          accept="image/*" 
          class="hidden"
        />
      </div>
    </div>
    
    <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
      <!-- 基本信息 -->
      <div class="form-control animate__animated animate__fadeInLeft" style="--animate-delay: 0.2s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-user text-primary"></i>
            姓名
          </span>
        </label>
        <input 
          type="text" 
          v-model="registerForm.userName"
          placeholder="请输入姓名" 
          class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:input-primary focus:input-primary"
          :class="{ 'input-error': errors.userName }"
          required
        >
        <label class="label" v-if="errors.userName">
          <span class="label-text-alt text-error">{{ errors.userName }}</span>
        </label>
      </div>

      <div class="form-control animate__animated animate__fadeInRight" style="--animate-delay: 0.3s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-id-card text-primary"></i>
            学号
          </span>
        </label>
        <input 
          type="text" 
          v-model="registerForm.userStudentNumber"
          placeholder="请输入学号(最多13位)" 
          class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:input-primary focus:input-primary"
          :class="{ 'input-error': errors.userStudentNumber }"
          maxlength="13"
          required
        >
        <label class="label" v-if="errors.userStudentNumber">
          <span class="label-text-alt text-error">{{ errors.userStudentNumber }}</span>
        </label>
      </div>

      <!-- 联系方式 -->
      <div class="form-control animate__animated animate__fadeInLeft" style="--animate-delay: 0.4s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-envelope text-primary"></i>
            邮箱
          </span>
        </label>
        <input 
          type="email" 
          v-model="registerForm.userEmail"
          placeholder="请输入邮箱" 
          class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:input-primary focus:input-primary"
          :class="{ 'input-error': errors.userEmail }"
          required
        >
        <label class="label" v-if="errors.userEmail">
          <span class="label-text-alt text-error">{{ errors.userEmail }}</span>
        </label>
      </div>

      <div class="form-control animate__animated animate__fadeInRight" style="--animate-delay: 0.5s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-phone text-primary"></i>
            电话
          </span>
        </label>
        <input 
          type="tel" 
          v-model="registerForm.userTel"
          placeholder="请输入电话" 
          class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:input-primary focus:input-primary"
          :class="{ 'input-error': errors.userTel }"
          required
        >
        <label class="label" v-if="errors.userTel">
          <span class="label-text-alt text-error">{{ errors.userTel }}</span>
        </label>
      </div>

      <!-- 学院和班级 -->
      <div class="form-control animate__animated animate__fadeInLeft" style="--animate-delay: 0.55s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-university text-primary"></i>
            学院
          </span>
        </label>
        <select 
          v-model="registerForm.userAcademy"
          @change="updateClasses"
          class="select select-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:select-primary focus:select-primary"
        >
          <option v-for="academy in academies" :key="academy" :value="academy">
            {{ academy }}
          </option>
        </select>
      </div>

      <div class="form-control animate__animated animate__fadeInRight" style="--animate-delay: 0.6s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-users text-primary"></i>
            班级
          </span>
        </label>
        <select 
          v-model="registerForm.userClass"
          class="select select-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:select-primary focus:select-primary"
        >
          <option v-for="className in availableClasses" :key="className" :value="className">
            {{ className }}
          </option>
        </select>
      </div>

      <!-- 密码和性别 -->
      <div class="form-control animate__animated animate__fadeInLeft" style="--animate-delay: 0.65s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-lock text-primary"></i>
            密码
          </span>
        </label>
        <input 
          type="password" 
          v-model="registerForm.userPassword"
          placeholder="请输入密码" 
          class="input input-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:input-primary focus:input-primary"
          :class="{ 'input-error': errors.userPassword }"
          required
        >
        <label class="label" v-if="errors.userPassword">
          <span class="label-text-alt text-error">{{ errors.userPassword }}</span>
        </label>
      </div>

      <div class="form-control animate__animated animate__fadeInRight" style="--animate-delay: 0.7s">
        <label class="label">
          <span class="label-text flex items-center gap-2">
            <i class="fas fa-venus-mars text-primary"></i>
            性别
          </span>
        </label>
        <select 
          v-model="registerForm.userGender"
          class="select select-bordered bg-base-200/50 focus:bg-base-100 transition-all
                 hover:select-primary focus:select-primary"
        >
          <option :value="1">男</option>
          <option :value="0">女</option>
        </select>
      </div>
    </div>

    <!-- 注册按钮 -->
    <button 
      type="submit" 
      class="btn btn-primary w-full mt-6 animate__animated animate__bounceIn"
      style="--animate-delay: 0.8s"
    >
      <i class="fas fa-user-plus mr-2"></i>
      注册
    </button>
  </form>
</template>

<style scoped>
.input, .select {
  transition: all 0.3s ease;
}

.input:focus, .select:focus {
  transform: translateY(-2px);
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
}

/* 输入框图标动画 */
.label-text i {
  transition: transform 0.3s ease;
}

.input:focus + .label-text i,
.select:focus + .label-text i {
  transform: scale(1.2);
}

.input-error {
  border-color: #f00; /* 红色边框表示错误 */
}
</style> 