class LoadingManager {
  constructor() {
    this.loadingTasks = new Map()
    this.timeoutTasks = new Map()
    this.maxTimeout = 30000 // 30秒
  }
  
  // 开始一个加载任务
  startLoading(taskId, taskType = 'preview') {
    this.loadingTasks.set(taskId, {
      id: taskId,
      type: taskType,
      startTime: Date.now(),
      status: 'loading'
    })
    
    // 设置超时
    const timeoutId = setTimeout(() => {
      this.handleTimeout(taskId)
    }, this.maxTimeout)
    
    this.timeoutTasks.set(taskId, timeoutId)
    
    return taskId
  }
  
  // 完成加载
  completeLoading(taskId) {
    const task = this.loadingTasks.get(taskId)
    if (task) {
      task.status = 'completed'
      task.endTime = Date.now()
      task.duration = task.endTime - task.startTime
    }
    
    // 清理超时
    this.clearTimeout(taskId)
    
    return task
  }
  
  // 取消加载
  cancelLoading(taskId) {
    const task = this.loadingTasks.get(taskId)
    if (task) {
      task.status = 'cancelled'
      task.endTime = Date.now()
    }
    
    this.clearTimeout(taskId)
    this.loadingTasks.delete(taskId)
    
    return task
  }
  
  // 处理超时
  handleTimeout(taskId) {
    const task = this.loadingTasks.get(taskId)
    if (task && task.status === 'loading') {
      task.status = 'timeout'
      console.warn(`任务 ${taskId} 加载超时`)
      
      // 可以在这里触发全局通知
      if (typeof window !== 'undefined' && window.dispatchEvent) {
        const event = new CustomEvent('loading-timeout', { 
          detail: { taskId, taskType: task.type }
        })
        window.dispatchEvent(event)
      }
    }
    
    this.timeoutTasks.delete(taskId)
  }
  
  // 清理超时
  clearTimeout(taskId) {
    const timeoutId = this.timeoutTasks.get(taskId)
    if (timeoutId) {
      clearTimeout(timeoutId)
      this.timeoutTasks.delete(taskId)
    }
  }
  
  // 获取所有进行中的任务
  getActiveTasks() {
    return Array.from(this.loadingTasks.values())
      .filter(task => task.status === 'loading')
  }
  
  // 强制停止所有任务
  abortAll() {
    this.loadingTasks.forEach((task, taskId) => {
      if (task.status === 'loading') {
        this.cancelLoading(taskId)
      }
    })
  }
}

// 单例模式
export default new LoadingManager()