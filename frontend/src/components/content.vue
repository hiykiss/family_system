<template>
  <div id="content">
     <div v-if="!showUploadPage&&!showPreviewPage" class="resource-content">
    <div class="content-header">
      <h1>{{ currentTypeName }}</h1>
      <p id="update-time" v-show="showUpdateTime">{{ updateTime }}</p>
      <!-- 搜索结果统计 -->
      <div v-if="isShowingSearchResults" class="search-results-info">
        <span class="results-count">找到 {{ searchResults.length }} 个相关资源</span>
        <button v-if="searchResults.length > 0" class="back-to-library" @click="clearSearchResults">
          返回资源库
        </button>
      </div>
    </div>
    <div class="resource-grid">
      <div v-for="resource in displayResources" :key="resource.id" 
           class="resource-cards" 
           @click="handleResourceClick(resource)"
           draggable="true"
           @dragstart="handleDragStart(resource, $event)"
           @dragend="handleDragEnd">
        <div class="resource-thumb"
          :style="{ background: `linear-gradient(135deg, ${resource.color}, ${darkenColor(resource.color, 20)})` }">
          <img :src="getResourceIconPath(resource.icon)" :alt="resource.icon">
        </div>

 <div class="resource-info">
        <h3>{{ resource.name }}</h3>
          <div class="resource-meta">
            <span>{{ formatSize(resource.size) }}</span>
            <el-divider direction="vertical" />
            <span>{{ formatDate(resource.date) }}</span>
          </div>
          <div class="resource-category">
            <el-tag size="small">{{ resource.category }}</el-tag>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 空状态提示 -->
    <div v-if="displayResources.length === 0" class="empty-state">
      <div v-if="isShowingSearchResults" class="empty-search">
        <h3>未找到相关资源</h3>
        <p>尝试使用其他关键词或清除筛选条件</p>
        <button class="clear-search-btn" @click="clearSearchResults">返回资源库</button>
      </div>
      <div v-else class="empty-library">
        <h3>暂无资源</h3>
        <p>点击上传按钮添加您的第一个资源</p>
      </div>
    </div>
</div>

<div v-else-if="showUploadPage" class="upload-wrapper">
      <Upload 
        :username="username" 
        @back-to-content="showUploadPage = false"
        ref="uploadComponent"
      />
    </div>
    
    <!-- 预览页面 -->
    <div v-else-if="showPreviewPage" class="preview-wrapper">
      <FilePreview 
        :resource="selectedResource"
        @back-to-content="showPreviewPage = false"
        @delete-success="handleDeleteSuccess"
        ref="previewComponent"
      />
    </div>
 
  </div>
</template>

<script>
    import { resourceApi as api } from '../api' 
    import { ElMessage, ElMessageBox } from 'element-plus'
    import Upload from '@/components/upload.vue'
    import FilePreview from '@/components/FilePreview.vue'
export default {
  name: 'Content',
  props: {
 selectedMenu: {
      type: String
    }
  },

  components:{
    Upload,
    FilePreview

  },

  data() {
    return {
         showUploadPage: false,
      showUpdateTime: false,
       showPreviewPage: false,
      selectedResource: null,
      updateTime: '',
      currentTypeName: '全部资源',
      resources: [],
      selectedType: 'movie', // 默认选中电影
      username: 'user_one', // 当前用户
      results: [],
      
// 新增搜索相关数据
      isShowingSearchResults: false,
      searchQuery: '',
      searchResults: [],

      // 类型映射
      typeNames: {
        'movie': '影视',
        'music': '音乐',
        'picture': '图片',
        'file': '文件',
        'share': '共享',
        'upload': '上传'
      },
      
      // 图标映射
      iconMappings: {
        'movie': 'film',
        'music': 'music',
        'picture': 'image',
        'file': 'file',
        'share': 'share-alt',
        'upload': 'cloud-upload-alt'
      },

      // 颜色映射
         typeColors: {
        'movie': '#3498db',    // 蓝色
        'music': '#e74c3c',    // 红色
        'picture': '#2ecc71',  // 绿色
        'file': '#9b59b6',     // 紫色
        'pdf': '#e67e22',      // 橙色
'document': '#34495e', // 深灰色
        'default': '#95a5a6'   // 灰色
      }
    };
  },

  mounted() {
    // 组件加载时初始化
    this.showUpdateTimeFn();
    this.loadResources(this.selectedType);
  },

  methods: {
    
    // 处理删除成功事件
    handleDeleteSuccess(deletedResourceId) {
      console.log('收到删除成功事件，资源ID:', deletedResourceId)
      
      // 从资源列表中移除已删除的资源
      this.resources = this.resources.filter(resource => resource.id !== deletedResourceId)
      
      // 显示删除成功消息
      ElMessage.success('文件已成功删除')
      
      // 如果当前显示的是预览页面，关闭预览
      if (this.showPreviewPage) {
        this.showPreviewPage = false
      }
      
      // 如果资源列表为空，显示提示信息
      if (this.resources.length === 0) {
        ElMessage.info('当前分类暂无资源')
      }
    },

    //拖动
     handleDragStart(resource, event) {
    console.log('开始拖动资源:', resource)
    // 设置拖动数据
    event.dataTransfer.setData('application/json', JSON.stringify({
      type: 'resource',
      resource: resource
    }))
    event.dataTransfer.effectAllowed = 'move'
    
    // 添加拖动样式
    event.target.classList.add('dragging')
    
    // 设置拖动状态
    this.isDragging = true
    
    // 通知父组件开始拖动
    this.$emit('drag-start')
  },
  
  // 处理拖动结束
  handleDragEnd(event) {
    // 移除拖动样式
    event.target.classList.remove('dragging')
    
    // 重置拖动状态
    this.isDragging = false
    
    // 通知父组件拖动结束
    this.$emit('drag-end')
  },
  

    // 显示更新时间
    showUpdateTimeFn() {
      const now = new Date();
      this.updateTime = `最近更新时间：${now.toLocaleDateString()}`;
      this.showUpdateTime = true;

      setTimeout(() => {
        this.showUpdateTime = false;
      }, 3000);
    },

    // 获取资源卡片图标路径
    getResourceIconPath(iconKey) {
      return `/source/${iconKey}-ico.svg`;
    },

    // 加载资源
    
// 加载资源
async loadResources(type) {
  this.showUploadPage = false;
  this.loading = true;
  this.resources = [];
  this.selectedType = type;
  this.currentTypeName = this.typeNames[type] || '资源';

  try {
    // ✅ 修复：先验证token，如果失败则直接返回
    try {
      const validateRes = await api.validateToken()
      console.log('✅ Token验证成功:', validateRes.data)
    } catch (validateError) {
      console.error('❌ Token验证失败:', validateError)
      if (validateError.response?.status === 401 || validateError.response?.status === 403) {
        ElMessage.error('登录已过期，请重新登录')
        // 清除存储但不立即跳转，让路由守卫处理
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        this.$router.push('/login')
        return
      }
    }
    
    // 获取用户信息
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    const username = user.username
    
    if (!username) {
      console.error('❌ 无法获取用户信息')
      ElMessage.error('请重新登录')
      this.$router.push('/login')
      return
    }
    
    console.log('📥 加载资源，用户:', username, '类型:', type)
    
    // 关键修复：添加请求超时和错误处理
    const response = await api.getResource(type.toUpperCase())
    
    console.log('✅ API响应:', response)
    
    // 处理响应数据
    let apiData = []
    if (response?.data?.data && Array.isArray(response.data.data)) {
      apiData = response.data.data
    } else if (response?.data && Array.isArray(response.data)) {
      apiData = response.data
    } else if (Array.isArray(response)) {
      apiData = response
    }
    
    this.resources = this.resourceFormatting(apiData)
    
    if (this.resources.length > 0) {
      ElMessage.success(`成功加载 ${this.resources.length} 个资源`)
    } else {
      ElMessage.info('暂无资源数据')
    }
    
  } catch (error) {
    console.error('❌ 加载资源失败:', error)
    
    // ✅ 修复：403错误不立即跳转到登录页
    if (error.response?.status === 403) {
      ElMessage.warning('无权限访问此资源，请检查权限设置')
      // 显示空状态，但不跳转
    } else if (error.response?.status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      this.$router.push('/login')
    } else if (error.request) {
      ElMessage.error('网络错误，请检查后端服务')
    } else {
      ElMessage.error(`加载失败: ${error.message}`)
    }
    
  } finally {
    this.loading = false
  }
},

     // 资源格式化
    resourceFormatting(apiData) {
// 映射数据
return apiData.map((item, index) => {
          const fileType = this.extractFileType(item)
          const category = item.category || this.mapTypeToCategory(fileType)
          const icon = this.getIconByFileType(fileType)
          const color = this.getColorByFileType(fileType)
          console.log('📊 映射前资源数据:', fileType, category, icon, color)
          return {
            id: item.id || index,
            name: item.originalName || item.name || `资源 ${index + 1}`,
            size: item.fileSize || item.size || 0,
            date: item.uploadDate || item.uploadTime || new Date(),
            color: color,
            icon: icon,
            // 原始数据用于详情查看
            rawData: item,
// 额外信息
            fileType: fileType,
            category: category,
            description: item.description || '',
            owner: item.owner || this.username
          }
        })
        
    },

extractFileType(item) {
  let fileType = ''
  
  // 1. 优先使用 fileType 字段
  if (item.fileType) {
    fileType = item.fileType
if (fileType.includes('/')) {
      fileType = fileType.split('/')[1] || fileType.split('/')[0]
    }
  }
  
  // 2. 如果上面没处理或者处理失败，从文件名提取
  if (!fileType) {
    const fileName = item.originalName || item.name || ''
    const match = fileName.match(/\.([a-zA-Z0-9]+)$/)
    if (match) {
      fileType = match[1]
    }
  }
  // 3. 标准化处理
  fileType = (fileType || 'file').toLowerCase().trim()
  
  // 4. 移除可能的前导点
  if (fileType.startsWith('.')) {
    fileType = fileType.substring(1)
  }
    
  return fileType
},
    // 根据文件类型获取图标
    getIconByFileType(fileType) {
      const iconMap = {
        // 视频
        'mp4': 'film',
        'avi': 'film',
        'mkv': 'film',
        'mov': 'film',
        'wmv': 'film',
        'flv': 'film',
        
        // 音频
        'mp3': 'music',
        'wav': 'music',
        'flac': 'music',
        'm4a': 'music',
        'aac': 'music',
        'mpeg': 'music',
        
        // 图片
        'jpg': 'image',
        'jpeg': 'image',
        'png': 'image',
        'gif': 'image',
        'bmp': 'image',
        'webp': 'image',
        'svg': 'image',
        
        // 文档
        'pdf': 'file',
        'doc': 'file',
        'docx': 'file',
        'txt': 'file',
        'ppt': 'file',
        'pptx': 'file',
        'xls': 'file',
        'xlsx': 'file',
        
        // 压缩文件
        'zip': 'file',
        'rar': 'file',
        '7z': 'file',
        'tar': 'file',
        
        // 代码文件
        'js': 'file',
        'java': 'file',
        'py': 'file',
        'html': 'file',
        'css': 'file',
        
        // 默认
        'default': 'file'
      }
      
      return iconMap[fileType] || iconMap.default
    },
    
    // 根据文件类型获取颜色
    getColorByFileType(fileType) {
      // 根据文件类型映射到颜色
      if (['mp4', 'avi', 'mkv', 'mov'].includes(fileType)) {
        return this.typeColors.movie      // 视频用蓝色
      } else if (['mp3', 'wav', 'flac','mpeg'].includes(fileType)) {
        return this.typeColors.music      // 音频用红色
      } else if (['jpg', 'png', 'gif', 'bmp','jpeg'].includes(fileType)) {
        return this.typeColors.picture    // 图片用绿色
      } else if (fileType === 'pdf') {
        return this.typeColors.pdf        // PDF用橙色
      } else if (['doc', 'docx', 'txt'].includes(fileType)) {
        return this.typeColors.document   // 文档用深灰
      } else {
        return this.typeColors.default    // 默认用灰色
      }
    },
    
    // 将文件类型映射到分类
    mapTypeToCategory(fileType) {
      const typeMap = {
        // 视频
        'mp4': '影视',
        'avi': '影视',
        'mkv': '影视',
        'mov': '影视',
        
        // 音频
        'mp3': '音乐',
        'wav': '音乐',
        'flac': '音乐',
        
        // 图片
        'jpg': '图片',
        'png': '图片',
        'gif': '图片',
        
        // 文档
        'pdf': '文档',
        'doc': '文档',
        'docx': '文档',
        
        // 默认
        'default': '文件'
      }
      
      return typeMap[fileType] || typeMap.default
    },

    // 刷新资源
    refreshResources() {
      this.loadResources(this.selectedType)
    },
    
    // 格式化文件大小
    formatSize(bytes) {
      if (!bytes || bytes === 0) return '0 B'
      const k = 1024
      const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
      const i = Math.floor(Math.log(bytes) / Math.log(k))
      return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
    },
    
    // 格式化日期
    formatDate(date) {
      if (!date) return '未知时间'
      const d = new Date(date)
      // 如果是今天，显示时间；否则显示日期
      const today = new Date()
      if (d.toDateString() === today.toDateString()) {
        return d.toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})
      } else {
        return d.toLocaleDateString()
      }
    },

    // 颜色变暗函数
    darkenColor(color, percent) {
      // 添加参数验证
      if (!color || typeof color !== 'string') {
        // 返回默认颜色或原始颜色
        return color || '#95a5a6'; // 使用默认灰色
      }
      
      // 确保颜色格式正确（十六进制颜色）
      if (!color.startsWith('#')) {
        color = '#' + color;
      }
      
      // 确保颜色长度正确
      if (color.length !== 7) {
        return color; // 返回原始颜色，不进行处理
      }
      
      let R = parseInt(color.substring(1, 3), 16);
      let G = parseInt(color.substring(3, 5), 16);
      let B = parseInt(color.substring(5, 7), 16);

      R = Math.floor(R * (100 - percent) / 100);
      G = Math.floor(G * (100 - percent) / 100);
      B = Math.floor(B * (100 - percent) / 100);

      return `rgb(${R}, ${G}, ${B})`;
    },
    
    handleResourceClick(resource) {
      console.log('点击资源:', resource)
      this.selectedResource = resource
      this.showPreviewPage = true
      this.$emit('resource-click', resource)
    },
    
    // 修改 showUpload 方法
    showUpload() {
      this.showUploadPage = true
     // this.showPreviewPage = false
    },
    
    // 返回资源库的方法
    showResourceLibrary() {
      this.showUploadPage = false
      this.showPreviewPage = false
     
    },
    
    // 显示搜索结果
     displaySearchResults(results, query) {
      this.isShowingSearchResults = true;
      this.searchQuery = query;
      this.currentTypeName = `搜索结果: "${query}"`;
        this.searchResults = this.resourceFormatting(results);
        
    },

    // 清除搜索
    clearSearchResults() {
      this.isShowingSearchResults = false;
      this.searchQuery = '';
      this.searchResults = [];
      this.currentTypeName = this.typeNames[this.selectedType] || '资源';
      if(this.selectedMenu=="upload"){
        this.showUploadPage = true
      }

    },

  },

  computed: {
    // 计算显示的资源列表
    displayResources() {
      return this.isShowingSearchResults ? this.searchResults : this.resources;
    }
  }

};
</script>

<style scoped>
#content {
  transition: var(--transition);
  float: left;
  height: 100%;
  width: 80%;
  overflow: hidden;
  scrollbar-width: none;
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(12px);
  border-radius: 3vh 0 0 3vh;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
}
/* 隐藏滚动条但保留滚动功能 */
.resource-content {
  width: 100%;
  height: 100%;
  overflow-y: scroll; /* 改为scroll允许滚动 */
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE and Edge */
  /* 添加平滑滚动 */
  scroll-behavior: smooth;
}

.resource-content::-webkit-scrollbar {
  display: none;
  width: 0;
  height: 0;
}

/* 添加上下滚动提示（可选） */
.resource-content::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 20px;
  background: linear-gradient(to bottom, rgba(255,255,255,0.8), transparent);
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.resource-content::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 20px;
  background: linear-gradient(to top, rgba(255,255,255,0.8), transparent);
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.3s ease;
}

/* 滚动时显示提示 */
.resource-content.scrolling::before,
.resource-content.scrolling::after {
  opacity: 1;
}

/* 上传包装器 */
.upload-wrapper {
  width: 100%;
  height: 100%;
  overflow-y: auto;
}

/* 预览包装器 */
.preview-wrapper {
  width: 100%;
  height: 100%;
  overflow-y: auto;
}
.content-header {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  width: 100%;
  height: 10%;
}

#content:hover {
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.25);
}

.content-header h1 {
  font-size: 4vw;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.742);
}

#update-time {
  transition: var(--transition);
  font-size: 1.5vw;
  font-weight: 400;
  color: black;
}

.resource-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 20px;
  padding: 20px;
}

.resource-cards {
  background: rgba(255, 255, 255, 0.4);
  border-radius: 15px;
  overflow: hidden;
  transition: var(--transition);
  cursor: pointer;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
  height: 240px;
}

.resource-cards:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 25px rgba(0, 0, 0, 0.2);
  background: rgba(255, 255, 255, 0.6);
}

.resource-thumb {
  height: 150px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 3rem;
  color: white;
}

.resource-thumb img {
  width: 60px;
  height: 60px;
  filter: brightness(0) invert(1);
}

.resource-info {
  padding: 15px;
  text-align: center;
}

.resource-info h3 {
  font-size: 1rem;
  margin-bottom: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #2c3e50;
}

.resource-meta {
  font-size: 0.85rem;
  color: #34495e;
}
/* 拖动样式 */
.resource-cards.dragging {
  opacity: 0.5;
  transform: scale(0.95);
  box-shadow: 0 0 20px rgba(231, 76, 60, 0.5);
}

/* 搜索结果信息 */
.search-results-info {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 10px;
}

.results-count {
  font-size: 1rem;
  color: #2c3e50;
  background: rgba(52, 152, 219, 0.1);
  padding: 8px 16px;
  border-radius: 20px;
}

.back-to-library {
  background: transparent;
  border: 1px solid #95a5a6;
  color: #95a5a6;
  padding: 8px 16px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 0.9rem;
  transition: all 0.3s ease;
}

.back-to-library:hover {
  border-color: #e74c3c;
  color: #e74c3c;
  background: rgba(231, 76, 60, 0.1);
}

/* 空状态样式 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 50vh;
  text-align: center;
  color: #7f8c8d;
}

.empty-state h3 {
  font-size: 1.5rem;
  margin-bottom: 10px;
  color: #2c3e50;
}

.empty-state p {
  font-size: 1rem;
  margin-bottom: 20px;
}

.clear-search-btn {
  background: var(--maincolor);
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 20px;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.3s ease;
}

.clear-search-btn:hover {
  background: #2980b9;
  transform: translateY(-2px);
}

/* 搜索高亮效果 */
.resource-cards.search-match {
  border: 2px solid var(--maincolor);
  box-shadow: 0 0 20px rgba(52, 152, 219, 0.3);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .search-results-info {
    flex-direction: column;
    gap: 10px;
  }
  
  .empty-state {
    padding: 0 20px;
  }
  
  .empty-state h3 {
    font-size: 1.2rem;
  }
}
</style>