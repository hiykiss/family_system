<template>
  <div class="change-password-container">
    <div class="change-password-box">
      <h1 class="change-password-title">密码更改界面</h1>

      <el-form ref="passwordForm" :model="form" :rules="rules" @submit.prevent="handleChangePassword">
        <el-form-item prop="username">
          <el-select v-model="form.username" placeholder="请选择用户" size="large">
            <el-option value="" disabled>请选择用户</el-option>
            <el-option value="user_one">一号用户</el-option>
            <el-option value="user_two">二号用户</el-option>
            <el-option value="user_three">三号用户</el-option>
            <el-option value="user_four">四号用户</el-option>
          </el-select>
        </el-form-item>

        <el-form-item prop="originalPassword">
          <el-input v-model="form.originalPassword" type="password" placeholder="请输入原始密码" size="large" show-password />
        </el-form-item>

        <el-form-item prop="newPassword">
          <el-input v-model="form.newPassword" type="password" placeholder="请输入新密码" size="large" show-password />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" @click="handleChangePassword" :loading="loading" class="submit-button">
            修改密码
          </el-button>
        </el-form-item>

        <el-form-item>
          <el-button size="large" @click="goBack" class="back-button">
            返回登录
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import { ElMessage } from 'element-plus'

export default {
  setup() {
    const router = useRouter()
    const passwordForm = ref(null)
    const loading = ref(false)

    const form = reactive({
      username: '',
      originalPassword: '',
      newPassword: ''
    })

    const rules = {
      username: [
        { required: true, message: '请选择用户', trigger: 'change' }
      ],
      originalPassword: [
        { required: true, message: '请输入原始密码', trigger: 'blur' },
        { min: 6, message: '密码长度不能小于6位', trigger: 'blur' }
      ],
      newPassword: [
        { required: true, message: '请输入新密码', trigger: 'blur' },
        { min: 6, message: '密码长度不能小于6位', trigger: 'blur' }
      ]
    }

    const handleChangePassword = async () => {
      if (!passwordForm.value) return

      try {
        await passwordForm.value.validate()
        loading.value = true

        await api.changePassword(form)
        ElMessage.success('密码修改成功')
        router.push('/login')
      } catch (error) {
        ElMessage.error(error.response?.data || '密码修改失败')
      } finally {
        loading.value = false
      }
    }

    const goBack = () => {
      router.push('/login')
    }

    return {
      passwordForm,
      form,
      rules,
      loading,
      handleChangePassword,
      goBack
    }
  }
}
</script>

<style scoped lang="scss">
.change-password-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;

  background: linear-gradient(135deg, #00396F 0%, #81D3F8 100%);
  padding: 20px;
}

.change-password-box {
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

.change-password-title {
  text-align: center;
  color: white;
  margin-bottom: 30px;
  font-size: 36px;
  font-weight: bold;

  background: linear-gradient(135deg, #00396F 0%, #81D3F8 100%);
  background-clip: text;
  -webkit-text-fill-color: transparent;
  padding: 10px;
}

.submit-button {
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

.back-button {
  width: 100%;
  height: 45px;
  font-size: 16px;
}

:deep(.el-form-item) {
  margin-bottom: 25px;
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
</style>