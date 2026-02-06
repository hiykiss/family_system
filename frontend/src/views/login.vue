<template>
  <div class="login-container">
    <div class="login-box">
      <h1 class="login-title">家庭资源管理系统</h1>

      <el-form ref="loginForm" :model="form" :rules="rules" @submit.prevent="handleLogin">
        <el-form-item prop="username">
          <el-select v-model="form.username" placeholder="请选择用户" size="large" @focus="handleFocus" @blur="handleBlur">
            <el-option value="" disabled>请选择用户</el-option>
            <el-option value="admin">管理员</el-option>
            <el-option value="user_one">一号用户</el-option>
            <el-option value="user_two">二号用户</el-option>
            <el-option value="user_three">三号用户</el-option>
            <el-option value="user_four">四号用户</el-option>
          </el-select>
        </el-form-item>

        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" @focus="handleFocus"
            @blur="handleBlur" show-password />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" @click="handleLogin" :loading="loading" class="login-button">
            登录系统
          </el-button>
        </el-form-item>

        <el-form-item>
          <el-button type="info" size="large" @click="goToChangePassword" class="change-password-button">
            更改密码
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import api from '../api'
import { ElMessage } from 'element-plus'

export default {
  setup() {
    const router = useRouter()
    const store = useStore()
    const loginForm = ref(null)
    const loading = ref(false)

    const form = reactive({
      username: 'admin',
      password: '123456' // 默认密码，根据实际修改
    })

    const rules = {
      username: [
        { required: true, message: '请选择用户', trigger: 'change' }
      ],
      password: [
        { required: true, message: '请输入密码', trigger: 'blur' }
      ]
    }

    // 测试后端连接
    const testBackendConnection = async () => {
      try {
        console.log('🔍 正在测试后端连接...')
        const response = await api.testConnection()
        console.log('✅ 后端连接正常:', response.data)
        ElMessage.success('后端服务正常')
      } catch (error) {
        console.error('❌ 后端连接失败:', error)
        ElMessage.error('后端服务异常，请检查后端是否启动')
      }
    }


const handleLogin = async () => {
  if (!loginForm.value) return

  try {
    // 验证表单
    await loginForm.value.validate()
    
    // 开始加载
    loading.value = true
    
    console.log('📤 发送登录请求:', form)

    const response = await api.login({
      username: form.username,
      password: form.password
    })

    console.log('📥 收到登录响应:', response.data)

    if (response.data.success) {
      // 登录成功
      ElMessage.success(response.data.message || '登录成功')
      
      const token = response.data.accessToken
      const userData = response.data.user || {}
      const expiryTime = response.data.accessTokenExpiry || Date.now() + 900000 // 15分钟
      
      console.log('🔑 获取到的token:', token.substring(0, 20) + '...')
      console.log('👤 获取到的用户信息:', userData)
      console.log('⏰ Token过期时间:', new Date(expiryTime).toLocaleString())
      
      if (!token) {
        throw new Error('Token为空，请检查后端响应')
      }
      
      // ✅ 修复：确保数据保存顺序正确
      const userInfo = {
        username: form.username,
        nickname: userData.nickname || form.username,
        userId: userData.id || 0
      }
      
      // 先保存到store
      store.commit('setToken', token)
      store.commit('setUser', userInfo)
      
      // 再保存到localStorage
      localStorage.setItem('token', token)
      localStorage.setItem('user', JSON.stringify(userInfo))
      localStorage.setItem('token_expiry', expiryTime.toString())
      
      // 验证保存结果
      const savedToken = localStorage.getItem('token')
      console.log('✅ Token保存验证:', !!savedToken)
      
      // ✅ 修复：等待状态更新后再跳转
      await new Promise(resolve => setTimeout(resolve, 100))
      
      // 跳转到主页面
      router.push('/plan_B')
      
    } else {
      ElMessage.error(response.data.message || '登录失败')
    }
  } catch (error) {
    console.error('❌ 登录错误详情:', error)
    
    let errorMessage = '登录失败'
    if (error.response) {
      errorMessage = error.response.data?.message || 
                    `服务器错误: ${error.response.status}`
    } else if (error.request) {
      errorMessage = '网络错误，请检查后端服务是否运行'
    } else {
      errorMessage = `请求错误: ${error.message}`
    }
    
    ElMessage.error(errorMessage)
  } finally {
    loading.value = false
  }
}

    const goToChangePassword = () => {
      router.push('/change-password')
    }

    // 组件挂载时测试连接
    onMounted(() => {
      testBackendConnection()
    })

    return {
      loginForm,
      form,
      rules,
      loading,
      handleLogin,
      goToChangePassword
    }
  }
}
</script>

<style scoped lang="scss">
.login-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #00396F 0%, #81D3F8 100%);
  padding: 20px;
}

.login-box {
  background: rgba(255, 255, 255, 0.95);
  padding: 40px;
  border-radius: 20px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  width: 100%;
  max-width: 400px;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-5px);
    box-shadow: 0 25px 70px rgba(0, 0, 0, 0.35);
  }
}

.login-title {
  text-align: center;
  color: #333;
  margin-bottom: 30px;
  font-size: 28px;
  font-weight: bold;
    background: linear-gradient(135deg, #00396F 0%, #81D3F8 100%);
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.login-button {
  width: 100%;
  height: 45px;
  font-size: 16px;
    background: linear-gradient(135deg, #00396F 0%, #81D3F8 100%);
  border: none;
  transition: all 0.3s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 10px 20px rgba(102, 126, 234, 0.4);
  }
}

.change-password-button {
  width: 100%;
  height: 45px;
  font-size: 16px;
}

:deep(.el-form-item) {
  margin-bottom: 25px;
  transition: transform 0.3s ease;
}

:deep(.el-input__wrapper) {
  border-radius: 10px;
  border: 1px solid #dcdfe6;
  transition: all 0.3s ease;

  &:hover,
  &.is-focus {
    border-color: #667eea;
    box-shadow: 0 0 0 2px rgba(102, 126, 234, 0.2);
  }
}

:deep(.el-select) {
  width: 100%;
}
</style>