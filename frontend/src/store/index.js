import { createStore } from 'vuex'
import api from '../api'  // 添加api导入

export default createStore({
  state: {
    token: localStorage.getItem('token') || null,
    user: JSON.parse(localStorage.getItem('user') || '{}')
  },
  mutations: {
    setToken(state, token) {
      state.token = token
      localStorage.setItem('token', token)
    },
    setUser(state, user) {
      state.user = user
      localStorage.setItem('user', JSON.stringify(user))
    },
    clearAuth(state) {
      state.token = null
      state.user = {}
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  },
  actions: {
    login({ commit }, { token, username, nickname, userId }) {
      commit('setToken', token)
      commit('setUser', { username, nickname, userId })
    },
    logout({ commit }) {
      commit('clearAuth')
    },
    // 验证token有效性

   async validateToken({ state, commit }) {
  if (!state.token) {
    console.log('🔄 Store: Token为空，验证失败')
    return false
  }
  
  console.log('🔄 Store: 开始验证token')
  
  try {
    // ✅ 修复: 调用不传参数的validateToken
    const response = await api.validateToken()
    console.log('✅ Store: Token验证成功', response.data)
    return response.data.success
  } catch (error) {
    console.error('❌ Store: Token验证失败', error)
    
    // 如果是403错误，说明token有问题
    if (error.response && error.response.status === 403) {
      console.log('🚫 Token无效或过期，清除登录状态')
      commit('clearAuth')
    }
    return false
  }
}

  },
  getters: {
    isAuthenticated: state => {
      return state.token !== null && state.token !== 'undefined' && state.token.trim() !== ''
    },
    currentUser: state => state.user,
    currentToken: state => state.token
  }
})