import axios from 'axios'

// 环境配置函数
const getEnvConfig = () => {
  const env = import.meta.env
  
  // 生产环境检测
  const isProduction = env.PROD
  // 本地开发环境（开发服务器）
  const isDevelopment = env.DEV
  // 是否是树莓派部署访问
  const isRaspberryAccess = typeof window !== 'undefined' && 
                           window.location.hostname !== 'localhost' 
                           
  // 关键修复：明确开发环境使用代理，生产环境使用环境变量
  let baseURL
  if (isDevelopment) {
    baseURL = '/api'  // 开发环境使用代理
    console.log('🔧 开发环境: 使用代理 /api')
  } else if (isRaspberryAccess) {
    baseURL = '/api'  // 树莓派部署使用相对路径（nginx代理）
    console.log('🔧 树莓派环境: 使用相对路径 /api')
  } else if (isProduction) {
    baseURL = env.VITE_API_BASE_URL || '/api'  // 其他生产环境
    console.log('🔧 生产环境: 使用环境变量', baseURL)
  } else {
    baseURL = '/api'  // 默认使用代理
    console.log('🔧 默认环境: 使用代理 /api')
  }
  
  return {
    isProduction,
    isDevelopment,
    isRaspberryAccess,
    baseURL: baseURL,
    debug: env.VITE_DEBUG === 'true' || isDevelopment // 开发环境默认开启调试
  }
}

const envConfig = getEnvConfig()

// 创建axios实例 - 使用 envConfig.baseURL
const request = axios.create({
  baseURL: envConfig.baseURL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  },
  withCredentials: true  // 添加这个配置，允许携带cookie和认证信息
})

// 添加请求拦截器，自动添加token和用户信息
request.interceptors.request.use(config => {
  // 从localStorage获取token
  const token = localStorage.getItem('token')
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  
  // ✅ 关键修复：为所有请求添加Authorization头
  if (token) {
    config.headers['Authorization'] = `Bearer ${token}`
    // 添加调试信息
    if (envConfig.debug) {
      console.log(`🔧 请求拦截器: 添加Authorization头`)
      console.log(`🔧 Token: ${token.substring(0, 20)}...`)
      console.log(`🔧 完整Header:`, config.headers)
    }
  } else {
    console.warn('⚠️ 请求拦截器: 没有找到token')
  }
  
  // 调试信息
  if (envConfig.debug) {
    console.log(`📤 API请求: ${config.method?.toUpperCase()} ${config.baseURL}${config.url}`)
    console.log(`📤 请求参数:`, config.params)
    console.log(`📤 请求头:`, config.headers)
  }
  
  return config
})

// 创建上传实例
const uploadRequest = axios.create({
  baseURL: envConfig.baseURL,
  timeout: 30 * 60 * 1000, // 文件上传需要更长时间
  // 注意：这里不设置Content-Type，让浏览器自动设置
  // 浏览器会自动为FormData设置正确的boundary
})


request.interceptors.response.use(
  response => {
    if (envConfig.debug) {
      console.log(`📥 API响应: ${response.status} ${response.config.url}`)
    }
    return response
  },
  error => {
    if (envConfig.debug) {
      console.error('❌ API请求错误:', {
        url: error.config?.url,
        status: error.response?.status,
        message: error.message,
        responseData: error.response?.data
      })
    }
    
    // 处理认证错误
    if (error.response && error.response.status === 401) {
      console.warn('⚠️ 401错误: Token无效或过期')
      clearAuthData()
      
      const currentPath = typeof window !== 'undefined' ? window.location.pathname : ''
      if (currentPath !== '/login' && currentPath !== '/') {
        window.location.href = '/login'
      }
    } else if (error.response && error.response.status === 403) {
      console.warn('⚠️ 403错误: 权限不足')
      // ✅ 修复：对于403错误，不立即清除token，而是显示错误信息
      // 只在特定情况下清除token
      if (error.config?.url?.includes('/auth/validate')) {
        // 如果是验证token时返回403，说明token无效
        console.warn('⚠️ Token验证失败，清除本地存储')
        clearAuthData()
        if (window.location.pathname !== '/login') {
          window.location.href = '/login'
        }
      } else {
        // 其他403错误可能是权限问题，不清除token
        console.warn('⚠️ 资源访问权限不足，但不影响登录状态')
      }
    }
    
    return Promise.reject(error)
  }
)

// 清除认证数据的函数
function clearAuthData() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  localStorage.removeItem('token_expiry')
}

// ========== 认证相关API ==========
export const authApi = {
  // 登录
  login(credentials) {
    return request.post('/auth/login', credentials)
  },
  
  // 更改密码
  changePassword(data) {
    return request.post('/auth/change-password', data)
  },
  
  // 获取所有用户（认证模块）
  getAllUsers() {
    return request.get('/auth/users')
  },
  
  // 验证token
  validateToken() {
    return request.post('/auth/validate')
  },
  
  // 测试连接
  testConnection() {
    return request.get('/auth/test')
  }
}

// ========== 资源相关API ==========
export const resourceApi = {
  // 获取我的资源
  getMyResources(username) {
    return request.get('/resources/my', {
      params: { username }
    })
  },
  
  // 预览文件
  previewResource(id) {
    return request.get(`/resources/preview/${id}`, {
      responseType: 'blob'
    })
  },
  
  // 获取文本内容
  getTextContent(id) {
    return request.get(`/resources/text/${id}`)
  },
  
  validateToken() {
    return request.post('/auth/validate')
  },
  
  // 获取所有资源（共享资源）
  getSharedResources() {
    return request.get('/resources/shared')
  },
  
  // 获取资源(planb)
  getResource(category){
    return request.get('/resources/getResource', {
      params: { category }
    })
  },
  
  // 上传文件 - 使用专门的上传实例
  uploadFile(formData, onProgress = null) {
    return uploadRequest.post('/resources/upload', formData, {
      timeout: 30 * 60 * 1000,
      onUploadProgress: onProgress
    })
  },
  
  // 下载文件
  downloadResource(id) {
    return request.get(`/resources/download/${id}`, {
      responseType: 'blob'
    })
  },
  
  // 删除资源
  deleteResource(id) {
    return request.delete(`/resources/${id}`)
  },
  
  // 分享资源
  shareResource(resourceId, sharedWith, permission) {
    return request.post('/resources/share', {
      resourceId,
      sharedWith,
      permission
    })
  },
  
  // 获取所有用户（用于分享）
  getAllUsersForShare(currentUser = '') {
    return request.get('/resources/users', {
      params: { currentUser }
    })
  },
  
  // 获取资源详情
  getResourceById(id) {
    return request.get(`/resources/${id}`)
  },
  
  // 按分类获取资源
  getResourcesByCategory(category) {
    return request.get(`/resources/category/${category}`)
  },
  
  // 获取用户资源
  getResourcesByOwner(ownerName) {
    return request.get(`/resources/owner/${ownerName}`)
  },
  
  // 获取文本内容
  getTextContent(id) {
    return request.get(`/resources/text/${id}`)
  },

  // 搜索资源
  searchResources(searchParams) {
    return request.get('/resources/search', {
      params: searchParams
    })
  },

  // 测试连接
  test() {
    return request.get('/resources/test')
  }
}

// 环境信息工具函数
export const getEnvInfo = () => {
  return {
    ...envConfig,
    currentHostname: typeof window !== 'undefined' ? window.location.hostname : 'server',
    currentHref: typeof window !== 'undefined' ? window.location.href : 'server'
  }
}

// 默认导出（为了向后兼容）
export default {
  // 环境信息
  getEnvInfo,
  
  // 认证相关
  login: authApi.login,
  changePassword: authApi.changePassword,
  getAllUsers: authApi.getAllUsers,
  testConnection: authApi.testConnection,
   validateToken: authApi.validateToken,
  
  // 资源相关
  getMyResources: resourceApi.getMyResources,
  getSharedResources: resourceApi.getSharedResources,
  uploadFile: resourceApi.uploadFile,
  downloadResource: resourceApi.downloadResource,
  deleteResource: resourceApi.deleteResource,
  shareResource: resourceApi.shareResource,
  getAllUsersForShare: resourceApi.getAllUsersForShare,
  getResourceById: resourceApi.getResourceById,
  getResourcesByCategory: resourceApi.getResourcesByCategory,
  getResourcesByOwner: resourceApi.getResourcesByOwner,
  test: resourceApi.test,
  getResource: resourceApi.getResource,
  getTextContent: resourceApi.getTextContent
}