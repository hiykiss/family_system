<template>
  <div class="file-preview-container">
    <!-- 预览头部 -->
    <div class="preview-header">
      <div class="header-left">
        <button class="back-btn" @click="goBack">
          <i class="back-icon">←</i> 返回资源库
        </button>
        <h3 class="file-title">{{ resource?.name }}</h3>
      </div>
      
      <div class="header-right">
        <div class="file-meta">
          <span class="meta-item">{{ getFileTypeName(resource?.fileType) }}</span>
          <el-divider direction="vertical" />
          <span class="meta-item">{{ formatSize(resource?.size) }}</span>
          <el-divider direction="vertical" />
          <span class="meta-item">{{ formatDate(resource?.date) }}</span>
        </div>
        
        <div class="header-actions">
          <el-button size="small" @click="downloadFile(resource)" type="primary">
            <i class="download-icon">↓</i> 下载
          </el-button>
            <el-button size="small" @click="deleteFile(resource)" type="primary">
            <i class="delete-icon">×</i> 删除文件
            </el-button>
          <el-button size="small" @click="shareFile" v-if="resource">
            <i class="share-icon">↗</i> 分享
          </el-button>
          <el-button size="small" @click="toggleFullscreen">
            <i class="fullscreen-icon">⛶</i> {{ fullscreen ? '退出全屏' : '全屏' }}
          </el-button>
        </div>
      </div>
    </div>

    <!-- 预览内容 -->
    <div class="preview-content-wrapper" :class="{ 'fullscreen-mode': fullscreen }">
      <!-- 添加快速返回层 -->
      <div class="quick-back-layer" v-if="imageLoading || videoLoading">
        <button class="quick-back-btn" @click="goBack">
          <i class="back-icon">←</i> 返回资源库
        </button>
      </div>
      
      <!-- 图片预览 -->
      <div v-if="isImage" class="image-preview-section">
        <div class="image-container">
          <img 
            :src="previewUrl" 
            :alt="resource?.name" 
            class="preview-image"
            @load="onImageLoad"
            :style="{ transform: `scale(${imageScale}) rotate(${imageRotation}deg)` }"
            @wheel="onImageWheel"
            @mousedown="startDrag"
            ref="imageElement"
          />
        </div>
        
        <div v-if="imageLoading" class="loading-overlay">
          <div class="loading-progress">
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: imageLoadProgress + '%' }"></div>
            </div>
            <div class="loading-controls">
              <button @click="cancelLoad" class="cancel-btn">取消加载</button>
              <button @click="goBack" class="back-now-btn">立即返回</button>
            </div>
          </div>
        </div>
        
        <!-- 图片控制工具栏 -->
        <div class="image-controls-toolbar" v-if="!imageLoading">
          <el-button-group>
            <el-button size="small" @click="zoomIn" title="放大">
              <i class="zoom-in-icon">+</i>
            </el-button>
            <el-button size="small" @click="zoomOut" title="缩小">
              <i class="zoom-out-icon">-</i>
            </el-button>
            <el-button size="small" @click="resetZoom" title="重置">
              <i class="reset-icon">↺</i>
            </el-button>
            <el-button size="small" @click="rotateImage" title="旋转">
              <i class="rotate-icon">↷</i>
            </el-button>
          </el-button-group>
          
          <div class="zoom-indicator" v-if="imageScale !== 1">
            缩放: {{ Math.round(imageScale * 100) }}%
          </div>
        </div>
      </div>

      <!-- 视频预览 -->
      <div v-else-if="isVideo" class="video-preview-section">
        <div class="video-container">
          <video 
            :src="previewUrl" 
            controls
            autoplay
            class="preview-video"
            @loadeddata="onVideoLoad"
            ref="videoElement"
          >
            您的浏览器不支持视频标签
          </video>
        </div>
        
        <div v-if="videoLoading" class="loading-overlay">
          <div class="loading-progress">
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: videoLoadProgress + '%' }"></div>
            </div>
            <div class="loading-controls">
              <button @click="cancelLoad" class="cancel-btn">取消加载</button>
              <button @click="goBack" class="back-now-btn">立即返回</button>
            </div>
          </div>
        </div>
        
        <div class="video-info-panel" v-if="!videoLoading">
          <div class="video-details">
            <h4>视频信息</h4>
            <div class="detail-row">
              <span>时长:</span>
              <span>{{ formatDuration(videoDuration) }}</span>
            </div>
            <div class="detail-row">
              <span>分辨率:</span>
              <span>{{ videoResolution }}</span>
            </div>
            <div class="detail-row">
              <span>格式:</span>
              <span>{{ getFileTypeName(resource?.fileType) }}</span>
            </div>
          </div>
          
          <div class="video-actions">
            <el-button @click="togglePlay">
              {{ isPlaying ? '暂停' : '播放' }}
            </el-button>
            <el-button @click="toggleMute">
              {{ isMuted ? '取消静音' : '静音' }}
            </el-button>
            <div class="volume-control">
              <span>音量:</span>
              <el-slider 
                v-model="videoVolume" 
                :min="0" 
                :max="1" 
                :step="0.1"
                :show-tooltip="false"
                style="width: 100px;"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- 音频预览 -->
      <div v-else-if="isAudio" class="audio-preview-section">
        <div class="audio-header">
          <div class="audio-cover" :style="{ background: resource?.color || '#3498db' }">
            <i class="music-icon">♪</i>
          </div>
          <div class="audio-info">
            <h4>{{ resource?.name }}</h4>
            <p class="audio-meta">
              <span>{{ getFileTypeName(resource?.fileType).toUpperCase() }}</span>
              <el-divider direction="vertical" />
              <span>{{ formatSize(resource?.size) }}</span>
              <el-divider direction="vertical" />
              <span>{{ formatDate(resource?.date) }}</span>
            </p>
          </div>
        </div>
        
        <div class="audio-player-container">
          <audio 
            :src="previewUrl" 
            controls
            autoplay
            class="audio-player"
            ref="audioElement"
          ></audio>
        </div>
        
        <!-- 音频波形图 -->
        <div class="audio-waveform">
          <div class="waveform-visualizer" ref="waveformCanvas">
            <div class="waveform-placeholder">
              <span>音频波形可视化</span>
            </div>
          </div>
        </div>
        
        <!-- 音频扩展控制 -->
        <div class="audio-controls-extended">
          <div class="control-group">
            <label>播放速度</label>
            <el-select v-model="playbackRate" size="small">
              <el-option value="0.5" label="0.5x"></el-option>
              <el-option value="0.75" label="0.75x"></el-option>
              <el-option value="1" label="1x (正常)"></el-option>
              <el-option value="1.25" label="1.25x"></el-option>
              <el-option value="1.5" label="1.5x"></el-option>
              <el-option value="2" label="2x"></el-option>
            </el-select>
          </div>
          
          <div class="control-group">
            <label>均衡器</label>
            <div class="eq-controls">
              <div class="eq-slider" v-for="n in 5" :key="n">
                <el-slider 
                  vertical 
                  height="80px" 
                  :min="-12" 
                  :max="12" 
                  :step="1"
                  v-model="eqBands[n-1]"
                  :show-tooltip="false"
                />
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- PDF预览 -->
      <div v-else-if="isPDF" class="pdf-preview-section">
        <div class="pdf-controls">
          <div class="pagination-controls">
            <el-button size="small" @click="prevPage" :disabled="currentPage <= 1">
              <i class="prev-icon">←</i> 上一页
            </el-button>
            <span class="page-info">
              第 
              <el-input-number 
                v-model="currentPage" 
                :min="1" 
                :max="totalPages" 
                size="small"
                controls-position="right"
                style="width: 80px;"
              /> 
              页 / 共 {{ totalPages }} 页
            </span>
            <el-button size="small" @click="nextPage" :disabled="currentPage >= totalPages">
              下一页 <i class="next-icon">→</i>
            </el-button>
          </div>
          
          <div class="zoom-controls">
            <el-button-group>
              <el-button size="small" @click="pdfZoomOut">
                <i class="zoom-out-icon">-</i>
              </el-button>
              <el-button size="small" @click="pdfZoomIn">
                <i class="zoom-in-icon">+</i>
              </el-button>
              <el-button size="small" @click="resetPdfZoom">
                {{ pdfZoom }}%
              </el-button>
            </el-button-group>
          </div>
        </div>
        
        <div class="pdf-viewer-container">
          <iframe 
            :src="`${previewUrl}#page=${currentPage}&zoom=${pdfZoom}`"
            class="pdf-iframe"
            title="PDF预览"
            ref="pdfFrame"
          ></iframe>
        </div>
        
        <!-- PDF缩略图侧边栏 -->
        <div class="pdf-sidebar" v-if="showThumbnails">
          <div class="thumbnail-list">
            <div 
              v-for="page in totalPages" 
              :key="page"
              class="thumbnail-item"
              :class="{ active: page === currentPage }"
              @click="goToPage(page)"
            >
              <div class="thumbnail-number">{{ page }}</div>
              <div class="thumbnail-preview">
                <div class="thumbnail-placeholder">
                  第{{ page }}页
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 文本文件预览 -->
      <div v-else-if="isText" class="text-preview-section">
        <div class="text-toolbar">
          <div class="text-stats">
            <el-tag size="small">编码: {{ textEncoding }}</el-tag>
            <el-tag size="small">行数: {{ lineCount }}</el-tag>
            <el-tag size="small">字数: {{ wordCount }}</el-tag>
          </div>
          
          <div class="text-actions">
            <el-button size="small" @click="copyText">
              <i class="copy-icon">⎘</i> 复制
            </el-button>
            <el-button size="small" @click="toggleWrap">
              {{ wrapText ? '禁用换行' : '启用换行' }}
            </el-button>
            <el-button size="small" @click="toggleSearch">
              {{ showSearch ? '隐藏搜索' : '搜索' }}
            </el-button>
          </div>
        </div>
        
        <div class="text-content-container">
          <div class="line-numbers">
            <div 
              v-for="n in lineCount" 
              :key="n"
              :class="{ 'highlighted': searchResults.includes(n) }"
            >
              {{ n }}
            </div>
          </div>
          
          <pre 
            class="text-content" 
            :class="{ 'wrap-text': wrapText }"
            ref="textContent"
            @scroll="syncScroll"
          >{{ textContent }}</pre>
        </div>
        
        <!-- 搜索框 -->
        <div class="text-search-bar" v-if="showSearch">
          <el-input
            v-model="searchText"
            placeholder="搜索文本..."
            size="small"
            @keyup.enter="findNext"
            style="width: 300px;"
          >
            <template #append>
              <el-button @click="findPrev">上一个</el-button>
              <el-button @click="findNext">下一个</el-button>
              <span class="search-results" v-if="searchResults.length > 0">
                {{ currentSearchIndex + 1 }}/{{ searchResults.length }}
              </span>
            </template>
          </el-input>
        </div>
      </div>

      <!-- 不支持预览的文件 -->
      <div v-else class="unsupported-preview-section">
        <div class="unsupported-content">
          <div class="unsupported-icon">
            <i class="file-icon">📄</i>
          </div>
          <h3>不支持在线预览</h3>
          <p class="unsupported-description">
            该文件类型无法在浏览器中直接预览，请下载后使用本地应用程序打开。
          </p>
          
          <div class="file-details-card">
            <div class="detail-item">
              <span class="label">文件名:</span>
              <span class="value">{{ resource?.name }}</span>
            </div>
            <div class="detail-item">
              <span class="label">文件类型:</span>
              <span class="value">{{ getFileTypeName(resource?.fileType) }}</span>
            </div>
            <div class="detail-item">
              <span class="label">文件大小:</span>
              <span class="value">{{ formatSize(resource?.size) }}</span>
            </div>
            <div class="detail-item">
              <span class="label">上传时间:</span>
              <span class="value">{{ formatDate(resource?.date) }}</span>
            </div>
          </div>
          
          <div class="unsupported-actions">
            <el-button type="primary" size="large" @click="downloadFile(resource)">
              <i class="download-icon">↓</i> 下载文件
            </el-button>
            <el-button size="large" @click="tryExternalApp">
              <i class="external-icon">↗</i> 使用外部应用打开
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部信息栏 -->
    <div class="preview-footer">
      <div class="footer-left">
        <span class="owner-info">
          <i class="user-icon">👤</i> 上传者: {{ resource?.owner || '未知' }}
        </span>
        <span class="category-info">
          <i class="category-icon">🏷️</i> 分类: {{ resource?.category || '未分类' }}
        </span>
      </div>
      
      <div class="footer-right">
        <el-button size="small" @click="showFileInfo" plain>
          <i class="info-icon">ℹ</i> 详细信息
        </el-button>
        <el-button size="small" @click="goBack" plain>
          返回
        </el-button>
      </div>
    </div>
  </div>
</template>

<script>
    import { resourceApi as api } from '../api' 
 import { ElMessage, ElMessageBox } from 'element-plus'
export default {
   
  name: 'FilePreview',
  
  props: {
    resource: {
      type: Object,
      default: null
    }
  },
  
  data() {
    return {
      // 通用状态
      fullscreen: false,
      previewUrl: '',
      
      // 优化加载状态
      imageLoading: false,
      imageLoadProgress: 0,
      videoLoading: false,
      videoLoadProgress: 0,
      loadTimeout: null,
      maxLoadTime: 30000, // 30秒超时
      
      // 图片预览状态
      imageScale: 1,
      imageRotation: 0,
      isDragging: false,
      dragStart: { x: 0, y: 0 },
      
      // 视频预览状态
      isPlaying: false,
      isMuted: false,
      videoVolume: 1,
      videoProgress: 0,
      videoDuration: 0,
      videoResolution: '未知',
      
      // 音频预览状态
      audioVolume: 1,
      playbackRate: 1,
      eqBands: [0, 0, 0, 0, 0],
      
      // PDF预览状态
      currentPage: 1,
      totalPages: 10,
      pdfZoom: 100,
      showThumbnails: true,
      
      // 文本预览状态
      textContent: '',
      textEncoding: 'UTF-8',
      lineCount: 0,
      wordCount: 0,
      wrapText: false,
      showSearch: false,
      searchText: '',
      searchResults: [],
      currentSearchIndex: -1,
      
      // 文件类型映射
previewableTypes: {
        image: ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp', 'svg', 'ico', 'tiff'],
        video: ['mp4', 'avi', 'mkv', 'mov', 'wmv', 'flv', 'm4v', 'mpg', 'mpeg', 'webm', '3gp'],
        audio: ['mp3', 'wav', 'flac', 'm4a', 'aac', 'ogg', 'wma', 'amr', 'mid', 'midi'],
        pdf: ['pdf'],
        text: ['txt', 'md', 'js', 'html', 'css', 'json', 'xml', 'csv', 'log', 'ini', 'yml', 'yaml', 'py', 'java', 'cpp', 'c', 'php'],
        office: ['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx']
      }
    }
  },
  
  computed: {
    isImage() {
      return this.resource && this.previewableTypes.image.includes(this.resource.fileType?.toLowerCase())
    },
    
    isVideo() {
      return this.resource && this.previewableTypes.video.includes(this.resource.fileType?.toLowerCase())
    },
    
    isAudio() {
      return this.resource && this.previewableTypes.audio.includes(this.resource.fileType?.toLowerCase())
    },
    
    isPDF() {
      return this.resource && this.previewableTypes.pdf.includes(this.resource.fileType?.toLowerCase())
    },
    
    isText() {
      return this.resource && this.previewableTypes.text.includes(this.resource.fileType?.toLowerCase())
    },
    
    isOffice() {
      return this.resource && this.previewableTypes.office.includes(this.resource.fileType?.toLowerCase())
    }
  },
  
  mounted() {
    if (this.resource) {
      this.startLoadTimer()
      this.openPreview()
    }
    
    // 添加键盘快捷键
    document.addEventListener('keydown', this.handleKeydown)
    
    // 添加全屏变化监听
    document.addEventListener('fullscreenchange', this.onFullscreenChange)
},
  
  beforeUnmount() {
    this.cancelAllLoads()
    document.removeEventListener('keydown', this.handleKeydown)
    document.removeEventListener('fullscreenchange', this.onFullscreenChange)
  },
  
  methods: {
    // 返回资源库
    goBack() {
      this.cancelAllLoads()
      this.$emit('back-to-content')
      console.log('返回资源库')
      console.log('back-to-content event emitted');
    },
    
    // 开始加载计时器
    startLoadTimer() {
      // 设置超时
      this.loadTimeout = setTimeout(() => {
        if (this.imageLoading || this.videoLoading) {
          console.warn('资源加载超时')
          this.$message.warning('资源加载超时，请检查网络或文件大小')
          this.cancelLoad()
        }
      }, this.maxLoadTime)
    },
    
    // 生成预览URL
    generatePreviewUrl(resource) {
        if (resource.rawData && resource.rawData.url) {
            return resource.rawData.url
        }
        
        // 修复：使用正确的API路径
        return `/api/resources/preview/${resource.id}`
    },
    
    // 打开预览
    async openPreview() {
      if (!this.resource) return
      
      try {
        if (this.isText) {
          await this.loadTextContent()
        } else if (this.isImage) {
          this.imageLoading = true
          // 修复：实际加载图片而不是模拟
          await this.loadImageContent()
        } else if (this.isVideo) {
          this.videoLoading = true
          // 修复：实际加载视频而不是模拟
          await this.loadVideoContent()
        } else if (this.isPDF) {
          this.loadPDFInfo()
        }
      } catch (error) {
        console.error('预览加载失败:', error)
        this.handlePreviewError(error)
      }
    },
    
    // 加载图片内容
    async loadImageContent() {
      try {
        const response = await api.previewResource(this.resource.id)
        const blob = new Blob([response.data])
        this.imageUrl = URL.createObjectURL(blob)
        this.imageLoading = false
      } catch (error) {
        console.error('图片加载失败:', error)
        this.handlePreviewError(error)
      }
    },
    
    // 加载视频内容
    async loadVideoContent() {
      try {
        const response = await api.previewResource(this.resource.id)
        const blob = new Blob([response.data])
        this.videoUrl = URL.createObjectURL(blob)
        this.videoLoading = false
      } catch (error) {
        console.error('视频加载失败:', error)
        this.handlePreviewError(error)
      }
    },
    
    // 处理预览错误
    handlePreviewError(error) {
      this.cancelAllLoads()
      if (error.response) {
        switch (error.response.status) {
          case 401:
            this.$message.error('请重新登录')
            this.$router.push('/login')
            break
          case 403:
            this.$message.error('无权限访问此资源')
            this.goBack()
            break
          case 404:
            this.$message.error('文件不存在')
            this.goBack()
            break
          default:
            this.$message.error('预览失败: ' + (error.response.data?.message || '服务器错误'))
        }
      } else {
        this.$message.error('网络错误，请检查连接')
      }
    },
    
    // 加载文本内容
    async loadTextContent() {
      try {
        // 模拟API调用
        this.textContent = `文件名: ${this.resource.name}\n` +
                          `文件类型: ${this.resource.fileType}\n` +
                          `文件大小: ${this.formatSize(this.resource.size)}\n` +
                          `上传时间: ${this.formatDate(this.resource.date)}\n\n` +
                          `这是一个示例文本内容，用于演示文件预览功能。\n` +
                          `实际项目中，您需要从后端API获取文件的真实内容。\n\n` +
                          `Lorem ipsum dolor sit amet, consectetur adipiscing elit. ` +
                          `Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.`
        
        this.lineCount = this.textContent.split('\n').length
        this.wordCount = this.textContent.split(/\s+/).length
        
      } catch (error) {
        console.error('加载文本内容失败:', error)
        this.textContent = '无法加载文件内容'
      }
    },
    
    // 加载PDF信息
    loadPDFInfo() {
      // 模拟PDF信息
      this.totalPages = 10 // 实际项目中需要从后端获取
      this.currentPage = 1
    },
    

//     // 下载文件（axios下载）
//     async downloadFile() {
//   if (!this.resource) return

//   try {
//     // 构建下载URL
//     const downloadUrl = `/api/resources/download/${this.resource.id}`
    
//     // 直接在新窗口打开 - 这是最可靠的方法
//     window.open(downloadUrl, '_blank')
    
//     ElMessage.success('下载已开始，请查看浏览器下载列表')
    
//   } catch (error) {
//     console.error('下载失败:', error)
//     ElMessage.error('下载失败: ' + (error.message || '未知错误'))
//   }
// },
// async downloadFile() {
//   if (!this.resource || !this.resource.id) {
//     ElMessage.error('无法下载：缺少文件信息')
//     return
//   }
//   const response=await api.downloadResource(this.resource.id);

//   try {
//     // 显示加载状态
//     const loading = ElMessage({
//       message: '正在准备下载...',
//       type: 'info',
//       duration: 0
//     })
    
//     // 关闭加载提示
//     loading.close()
    
    
//     // 构建下载URL
//     const downloadUrl = `/api/resources/download/${this.resource.id}`
    
//     // 创建下载链接
//     const link = document.createElement('a')
//     link.href = downloadUrl
//     link.download = fileName
//     link.style.display = 'none'
 
//     document.body.appendChild(link)
//     link.click()
    
//     // 延迟清理
//     setTimeout(() => {
//       document.body.removeChild(link)
//       ElMessage.success('下载已开始')
//     }, 100)
    
//   } catch (error) {
//     console.error('下载失败:', error)
    
//     // 简化错误处理
//     let errorMsg = '下载失败'
    
//     if (error.response) {
//       if (error.response.status === 401) {
//         errorMsg = '未授权，请重新登录'
//       } else if (error.response.status === 404) {
//         errorMsg = '文件不存在'
//       } else if (error.response.status === 403) {
//         errorMsg = '无权限下载'
//       } else {
//         errorMsg = `服务器错误: ${error.response.status}`
//       }
//     } else if (error.message) {
//       errorMsg = error.message
//     }
    
//     ElMessage.error(errorMsg)
//   }
// },


//下载文件（axios）——修改版
// async downloadFile() {
//   if (!this.resource || !this.resource.id) {
//     ElMessage.error('无法下载：缺少文件信息')
//     return
//   }
//   const response=await api.downloadResource(this.resource.id);

//   try {
//     // 显示加载状态
//     const loading = ElMessage({
//       message: '正在准备下载...',
//       type: 'info',
//       duration: 0
//     })
    
//     // 关闭加载提示
//     loading.close()
    

//   } 
//  catch (error) {
//     console.error('下载失败:', error)
    
//     // 简化错误处理
//     let errorMsg = '下载失败'
    
//     if (error.response) {
//       if (error.response.status === 401) {
//         errorMsg = '未授权，请重新登录'
//       } else if (error.response.status === 404) {
//         errorMsg = '文件不存在'
//       } else if (error.response.status === 403) {
//         errorMsg = '无权限下载'
//       } else {
//         errorMsg = `服务器错误: ${error.response.status}`
//       }
//     } else if (error.message) {
//       errorMsg = error.message
//     }
    
//     ElMessage.error(errorMsg)
//   }
// },
// 下载文件（使用相对路径）
async downloadFile(resource) {
  try {
    const loading = ElMessage({
      message: '正在准备下载...',
      type: 'info',
      duration: 3000
    })
    
    // 创建隐藏的iframe来下载，会携带cookie和token
    const iframe = document.createElement('iframe')
    iframe.style.display = 'none'
    iframe.src = `/api/resources/download/${resource.id}`
    document.body.appendChild(iframe)
    
    // 监听iframe加载完成
    iframe.onload = () => {
      document.body.removeChild(iframe)
      loading.close()
      // 检查是否下载成功
      const content = iframe.contentDocument || iframe.contentWindow.document
      const bodyText = content.body.innerText
      try {
        const jsonResponse = JSON.parse(bodyText)
        if (!jsonResponse.success) {
          ElMessage.error('下载失败: ' + jsonResponse.message)
        }
      } catch (e) {
        // 如果不是JSON，说明文件下载正常
        ElMessage.success('下载已开始')
      }
    }
    
  } catch (error) {
    console.error('下载失败:', error)
    this.handlePreviewError(error)
  }
},


handlePreviewError(error) {
  console.error('预览错误:', error)
  
  if (error.response) {
    switch (error.response.status) {
      case 401:
        ElMessage.error('登录已过期，请重新登录')
        // 清除存储并跳转到登录页
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        this.$router.push('/login')
        break
      case 403:
        ElMessage.error('无权限访问此资源')
        this.goBack()
        break
      case 404:
        ElMessage.error('文件不存在')
        this.goBack()
        break
      default:
        ElMessage.error('预览失败: ' + (error.response.data?.message || '服务器错误'))
    }
  } else {
    ElMessage.error('网络错误，请检查连接')
  }
},

    // 取消加载
    cancelLoad() {
      this.cancelAllLoads()
      this.$message.info('加载已取消')
    },
    
    // 取消所有加载
    cancelAllLoads() {
      // 停止所有媒体
      if (this.$refs.videoElement) {
        this.$refs.videoElement.pause()
      }
      if (this.$refs.audioElement) {
        this.$refs.audioElement.pause()
      }
      
      // 清理状态
      this.imageLoading = false
      this.videoLoading = false
      this.imageLoadProgress = 0
      this.videoLoadProgress = 0
      
      // 清理超时
      if (this.loadTimeout) {
        clearTimeout(this.loadTimeout)
        this.loadTimeout = null
      }
    },
    
    // 分享文件
    shareFile() {
      this.$message.info('分享功能开发中...')
    },
    
    //删除
deleteFile() {
  if (!this.resource) return
  
  ElMessageBox.confirm('确定要删除该文件吗？')
   .then(() => {
      api.deleteResource(this.resource.id)
       .then(() => {
          // 发送删除成功事件，包含资源ID
          this.$emit('delete-success', this.resource.id)
          
          // 自动刷新逻辑：延迟1秒后返回资源库，让用户看到成功消息
          setTimeout(() => {
            this.goBack()
          }, 1000)
        })
       .catch(error => {
          console.error('删除失败:', error)          
          this.$message.error('删除失败: ' + (error.message || '未知错误'))
        })
    })
    .catch(() => {
      // 用户取消操作
      console.log('用户取消删除操作')
    })
},


    // 切换全屏
    toggleFullscreen() {
      if (!this.fullscreen) {
        this.enterFullscreen()
      } else {
        this.exitFullscreen()
      }
    },
    
    // 进入全屏
    enterFullscreen() {
      const container = this.$el.querySelector('.preview-content-wrapper')
      if (container.requestFullscreen) {
        container.requestFullscreen()
      } else if (container.webkitRequestFullscreen) {
        container.webkitRequestFullscreen()
      }
    },
    
    // 退出全屏
    exitFullscreen() {
      if (document.exitFullscreen) {
        document.exitFullscreen()
      } else if (document.webkitExitFullscreen) {
        document.webkitExitFullscreen()
      }
    },
    
    // 全屏变化监听
    onFullscreenChange() {
      this.fullscreen = !!(
        document.fullscreenElement ||
        document.webkitFullscreenElement
      )
    },
    
    // 图片缩放
    zoomIn() {
      this.imageScale = Math.min(this.imageScale + 0.25, 5)
    },
    
    zoomOut() {
      this.imageScale = Math.max(this.imageScale - 0.25, 0.25)
    },
    
    resetZoom() {
      this.imageScale = 1
    },
    
    rotateImage() {
      this.imageRotation = (this.imageRotation + 90) % 360
    },
    
    // 图片滚轮缩放
    onImageWheel(event) {
      if (!this.isImage) return
      
      event.preventDefault()
      const delta = Math.sign(event.deltaY)
      const zoomFactor = 0.1
      
      if (delta > 0) {
        this.imageScale = Math.max(this.imageScale - zoomFactor, 0.1)
      } else {
        this.imageScale = Math.min(this.imageScale + zoomFactor, 5)
      }
    },
    
    // 视频控制
    togglePlay() {
      if (this.$refs.videoElement) {
        if (this.isPlaying) {
          this.$refs.videoElement.pause()
        } else {
          this.$refs.videoElement.play()
        }
      }
    },
    
    toggleMute() {
      if (this.$refs.videoElement) {
        this.$refs.videoElement.muted = !this.$refs.videoElement.muted
        this.isMuted = this.$refs.videoElement.muted
      }
    },
    
    // PDF控制
    prevPage() {
      if (this.currentPage > 1) {
        this.currentPage--
      }
    },
    
    nextPage() {
      if (this.currentPage < this.totalPages) {
        this.currentPage++
      }
    },
    
    goToPage(page) {
      this.currentPage = Math.max(1, Math.min(page, this.totalPages))
    },
    
    pdfZoomIn() {
      this.pdfZoom = Math.min(this.pdfZoom + 10, 200)
    },
    
    pdfZoomOut() {
      this.pdfZoom = Math.max(this.pdfZoom - 10, 50)
    },
    
    resetPdfZoom() {
      this.pdfZoom = 100
    },
    
    // 文本操作
    copyText() {
      navigator.clipboard.writeText(this.textContent)
        .then(() => {
          this.$message.success('文本已复制到剪贴板')
        })
        .catch(() => {
          this.$message.error('复制失败')
        })
    },
    
    toggleWrap() {
      this.wrapText = !this.wrapText
    },
    
    toggleSearch() {
      this.showSearch = !this.showSearch
    },
    
    // 查找文本
    findNext() {
      if (!this.searchText) return
      
      const content = this.$refs.textContent
      if (!content) return
      
      // 模拟搜索
      this.searchResults = [1, 3, 5, 7] // 示例结果
      if (this.searchResults.length > 0) {
        this.currentSearchIndex = (this.currentSearchIndex + 1) % this.searchResults.length
      }
    },
    
    findPrev() {
      if (!this.searchText || this.searchResults.length === 0) return
      
      this.currentSearchIndex = (this.currentSearchIndex - 1 + this.searchResults.length) % this.searchResults.length
    },
    
    // 同步滚动
    syncScroll(event) {
      const lineNumbers = this.$el.querySelector('.line-numbers')
      if (lineNumbers) {
        lineNumbers.scrollTop = event.target.scrollTop
      }
    },
    
    // 尝试外部应用打开
    tryExternalApp() {
      window.open(this.previewUrl, '_blank')
    },
    
    // 显示文件信息
    showFileInfo() {
      this.$message.info('文件信息功能开发中...')
    },
    
    // 加载完成事件
    onImageLoad() {
      this.imageLoading = false
      this.imageLoadProgress = 100
      if (this.loadTimeout) {
        clearTimeout(this.loadTimeout)
      }
    },
    
    onVideoLoad() {
  this.videoLoading = false;
  this.videoLoadProgress = 100;
  if (this.$refs.videoElement) {
    this.videoDuration = this.$refs.videoElement.duration;
    this.videoResolution = `${this.$refs.videoElement.videoWidth} × ${this.$refs.videoElement.videoHeight}`;
    // 设置初始音量
    this.$refs.videoElement.volume = this.videoVolume;
  }
  if (this.loadTimeout) {
    clearTimeout(this.loadTimeout);
  }
},
    
    // 键盘快捷键
    handleKeydown(event) {
      if (event.key === 'Escape') {
        event.preventDefault()
        this.goBack()
      } else if (event.key === 'f' && (event.ctrlKey || event.metaKey)) {
        event.preventDefault()
        this.toggleFullscreen()
      } else if (event.key === 'b' && event.ctrlKey && event.altKey) {
        event.preventDefault()
        this.goBack()
      }
    },
    
    // 工具方法
    getFileTypeName(fileType) {
      const typeMap = {
        'jpg': 'JPEG 图片',
        'jpeg': 'JPEG 图片',
        'png': 'PNG 图片',
        'gif': 'GIF 动图',
        'bmp': 'BMP 图片',
        'mp4': 'MP4 视频',
        'avi': 'AVI 视频',
        'mkv': 'MKV 视频',
        'mp3': 'MP3 音频',
        'wav': 'WAV 音频',
        'flac': 'FLAC 音频',
        'pdf': 'PDF 文档',
        'doc': 'Word 文档',
        'docx': 'Word 文档',
        'txt': '文本文件',
      }
      return typeMap[fileType?.toLowerCase()] || (fileType ? `${fileType.toUpperCase()} 文件` : '未知文件')
    },
    
    formatSize(bytes) {
      if (!bytes || bytes === 0) return '0 B'
      const k = 1024
      const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
      const i = Math.floor(Math.log(bytes) / Math.log(k))
      return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
    },
    
    formatDate(date) {
      if (!date) return '未知时间'
      const d = new Date(date)
      return d.toLocaleDateString() + ' ' + d.toLocaleTimeString()
    },
    
    formatDuration(seconds) {
      if (!seconds) return '00:00'
      const minutes = Math.floor(seconds / 60)
      const secs = Math.floor(seconds % 60)
      return `${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
    }
  },

  watch: {
  videoVolume(newVolume) {
    if (this.$refs.videoElement) {
      this.$refs.videoElement.volume = newVolume;
    }
  }
}
}
</script>

<style scoped>
/* 重置整个预览容器的样式为毛玻璃效果 */
.file-preview-container {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  
  /* 主要修改这里 - 添加毛玻璃效果 */
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 3vh 0 0 3vh;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.18);
  
  /* 添加透明渐变边框 */
  border: 1px solid rgba(255, 255, 255, 0.2);
  
  /* 确保内容不会溢出圆角 */
  overflow: hidden;
  
  /* 添加过渡效果 */
  transition: all 0.3s ease;
}

/* 当鼠标悬停时增强效果 */
.file-preview-container:hover {
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.25);
  background: rgba(255, 255, 255, 0.3);
}

/* 预览头部 - 调整为半透明毛玻璃 */
.preview-header {
  padding: 16px 24px;
  
  /* 头部毛玻璃效果 */
  background: rgba(255, 255, 255, 0.35);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  /* 添加底部边框 */
  border-bottom: 1px solid rgba(255, 255, 255, 0.3);
  
  /* 添加阴影增强层次感 */
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  
  /* 保持原有布局 */
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-shrink: 0;
  position: relative;
  z-index: 10;
}

/* 返回按钮样式增强 */
.back-btn {
  padding: 8px 16px;
  background: rgba(52, 152, 219, 0.2);
  backdrop-filter: blur(5px);
  border: 1px solid rgba(52, 152, 219, 0.3);
  border-radius: 8px;
  color: #3498db;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  gap: 6px;
  
  /* 文字阴影提升可读性 */
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.8);
}

.back-btn:hover {
  background: rgba(52, 152, 219, 0.3);
  transform: translateX(-2px);
  box-shadow: 0 4px 12px rgba(52, 152, 219, 0.2);
}

/* 文件标题样式调整 */
.file-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  
  /* 增强文字可读性 */
  color: rgba(44, 62, 80, 0.9);
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.7);
  
  max-width: 400px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 文件元信息样式 */
.file-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(102, 102, 102, 0.9);
  font-size: 14px;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* 动作按钮样式调整 */
.header-actions {
  display: flex;
  gap: 8px;
}

.header-actions .el-button {
  /* 按钮毛玻璃效果 */
  background: rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(5px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  color: rgba(44, 62, 80, 0.9);
  font-weight: 500;
}

.header-actions .el-button:hover {
  background: rgba(255, 255, 255, 0.5);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.header-actions .el-button--primary {
  background: rgba(52, 152, 219, 0.3);
  border-color: rgba(52, 152, 219, 0.4);
  color: #2c3e50;
}

.header-actions .el-button--primary:hover {
  background: rgba(52, 152, 219, 0.4);
}

/* 预览内容区域 */
.preview-content-wrapper {
  flex: 1;
  overflow: auto;
  position: relative;
  padding: 20px;
  
  /* 内容区域背景 */
  background: transparent;
}

/* 全屏模式 */
.preview-content-wrapper.fullscreen-mode {
  padding: 0;
  background: rgba(0, 0, 0, 0.85);
}

/* 快速返回层样式 */
.quick-back-layer {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 1000;
  pointer-events: auto;
}

.quick-back-btn {
  padding: 8px 16px;
  
  /* 毛玻璃效果 */
  background: rgba(231, 76, 60, 0.8);
  backdrop-filter: blur(5px);
  -webkit-backdrop-filter: blur(5px);
  
  color: white;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 6px;
  cursor: pointer;
  font-weight: bold;
  
  /* 阴影效果 */
  box-shadow: 0 4px 15px rgba(231, 76, 60, 0.3);
  
  transition: all 0.3s ease;
  
  /* 文字阴影 */
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

.quick-back-btn:hover {
  background: rgba(231, 76, 60, 0.9);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(231, 76, 60, 0.4);
}

/* ============ 图片预览区域样式 ============ */
.image-preview-section {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.image-container {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  
  /* 半透明毛玻璃背景 */
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  
  overflow: hidden;
  position: relative;
  
  /* 过渡效果 */
  transition: all 0.3s ease;
}

.image-container:hover {
  background: rgba(255, 255, 255, 0.2);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  transition: transform 0.3s ease;
  cursor: move;
  
  /* 图片添加轻微阴影 */
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.15));
}

/* 图片控制工具栏 */
.image-controls-toolbar {
  padding: 16px 24px;
  
  /* 毛玻璃效果 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  
  /* 阴影 */
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

/* 缩放指示器 */
.zoom-indicator {
  padding: 6px 12px;
  
  /* 毛玻璃效果 */
  background: rgba(52, 152, 219, 0.2);
  backdrop-filter: blur(5px);
  
  border-radius: 8px;
  border: 1px solid rgba(52, 152, 219, 0.3);
  
  color: #3498db;
  font-size: 14px;
  font-weight: 500;
  
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.8);
}

/* ============ 视频预览区域样式 ============ */
.video-preview-section {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.video-container {
  flex: 1;
  
  /* 毛玻璃背景 */
  background: rgba(0, 0, 0, 0.3);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.2);
  
  overflow: hidden;
  position: relative;
}

.preview-video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  
  /* 视频添加轻微阴影 */
  filter: drop-shadow(0 4px 16px rgba(0, 0, 0, 0.3));
}

/* 视频信息面板 */
.video-info-panel {
  padding: 20px;
  
  /* 毛玻璃效果 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.video-details {
  flex: 1;
}

.video-details h4 {
  margin: 0 0 12px 0;
  color: rgba(44, 62, 80, 0.9);
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.7);
}

.detail-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  color: rgba(102, 102, 102, 0.9);
  font-size: 14px;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* ============ 音频预览区域样式 ============ */
.audio-preview-section {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.audio-header {
  display: flex;
  align-items: center;
  gap: 24px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  padding: 24px;
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.audio-cover {
  width: 100px;
  height: 100px;
  
  /* 毛玻璃效果封面 */
  background: rgba(52, 152, 219, 0.3);
  backdrop-filter: blur(5px);
  
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  color: rgba(255, 255, 255, 0.9);
  
  /* 封面阴影 */
  box-shadow: 0 8px 24px rgba(52, 152, 219, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  
  flex-shrink: 0;
}

.audio-info h4 {
  margin: 0 0 8px 0;
  font-size: 20px;
  color: rgba(44, 62, 80, 0.9);
  text-shadow: 0 1px 3px rgba(255, 255, 255, 0.7);
}

.audio-meta {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(102, 102, 102, 0.9);
  font-size: 14px;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* 音频播放器容器 */
.audio-player-container {
  padding: 20px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

/* 音频波形图 */
.audio-waveform {
  height: 100px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(8px);
  
  border-radius: 12px;
  padding: 20px;
  margin-top: 20px;
  
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: inset 0 2px 8px rgba(0, 0, 0, 0.1);
}

.waveform-visualizer {
  width: 100%;
  height: 100%;
  
  /* 渐变背景 */
  background: linear-gradient(90deg, 
    rgba(52, 152, 219, 0.3), 
    rgba(46, 204, 113, 0.3));
  
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
  
  /* 文字阴影 */
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.3);
}

/* 音频扩展控制 */
.audio-controls-extended {
  display: flex;
  gap: 40px;
  padding: 20px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.control-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.control-group label {
  font-size: 14px;
  color: rgba(102, 102, 102, 0.9);
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* ============ PDF预览区域样式 ============ */
.pdf-preview-section {
  height: 100%;
  display: flex;
  gap: 20px;
}

.pdf-controls {
  position: absolute;
  top: 20px;
  left: 20px;
  right: 20px;
  z-index: 10;
  display: flex;
  justify-content: space-between;
  align-items: center;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  
  padding: 12px 20px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
}

.pdf-viewer-container {
  flex: 1;
  
  /* 毛玻璃背景 */
  background: rgba(245, 245, 245, 0.3);
  backdrop-filter: blur(8px);
  
  border-radius: 12px;
  overflow: hidden;
  
  border: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.pdf-iframe {
  width: 100%;
  height: 100%;
  border: none;
  background: white;
}

/* PDF侧边栏 */
.pdf-sidebar {
  width: 200px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  overflow: auto;
  padding: 16px;
  
  border: 1px solid rgba(255, 255, 255, 0.25);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.thumbnail-item {
  cursor: pointer;
  padding: 12px;
  border-radius: 8px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(5px);
  
  border: 2px solid transparent;
  transition: all 0.3s ease;
  
  margin-bottom: 8px;
}

.thumbnail-item:hover {
  background: rgba(52, 152, 219, 0.15);
  transform: translateX(2px);
}

.thumbnail-item.active {
  border-color: rgba(52, 152, 219, 0.4);
  background: rgba(52, 152, 219, 0.1);
  box-shadow: 0 4px 12px rgba(52, 152, 219, 0.2);
}

/* ============ 文本预览区域样式 ============ */
.text-preview-section {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.text-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.25);
  
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
}

.text-content-container {
  flex: 1;
  display: flex;
  
  /* 毛玻璃背景 */
  background: rgba(30, 30, 30, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  overflow: hidden;
  
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}

.line-numbers {
  width: 60px;
  
  /* 毛玻璃背景 */
  background: rgba(248, 249, 250, 0.2);
  backdrop-filter: blur(5px);
  
  padding: 16px 8px;
  font-family: 'Monaco', 'Menlo', monospace;
  font-size: 14px;
  color: rgba(102, 102, 102, 0.9);
  text-align: right;
  border-right: 1px solid rgba(233, 236, 239, 0.3);
  overflow-y: auto;
  user-select: none;
  
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

.text-content {
  flex: 1;
  padding: 16px;
  margin: 0;
  font-family: 'Monaco', 'Menlo', monospace;
  font-size: 14px;
  line-height: 1.5;
  white-space: pre;
  overflow: auto;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(5px);
  
  color: rgba(44, 62, 80, 0.9);
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.7);
}

/* ============ 不支持预览区域样式 ============ */
.unsupported-preview-section {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.unsupported-content {
  text-align: center;
  max-width: 600px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  
  padding: 40px;
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.15);
}

.unsupported-icon {
  font-size: 80px;
  color: rgba(221, 221, 221, 0.8);
  margin-bottom: 24px;
  
  /* 图标阴影 */
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.2));
}

.unsupported-description {
  color: rgba(102, 102, 102, 0.9);
  margin-bottom: 32px;
  line-height: 1.6;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* 文件详情卡片 */
.file-details-card {
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-radius: 12px;
  padding: 24px;
  margin: 32px 0;
  text-align: left;
  
  border: 1px solid rgba(255, 255, 255, 0.25);
}

.detail-item {
  display: flex;
  margin-bottom: 12px;
  font-size: 14px;
}

.detail-item .label {
  width: 100px;
  color: rgba(102, 102, 102, 0.9);
  font-weight: 500;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

.detail-item .value {
  flex: 1;
  color: rgba(44, 62, 80, 0.9);
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

/* ============ 底部栏样式 ============ */
.preview-footer {
  padding: 16px 24px;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.35);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  
  border-top: 1px solid rgba(255, 255, 255, 0.3);
  
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-shrink: 0;
  
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
}

.footer-left {
  display: flex;
  gap: 24px;
  color: rgba(102, 102, 102, 0.9);
  font-size: 14px;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.6);
}

.owner-info,
.category-info {
  display: flex;
  align-items: center;
  gap: 6px;
}

.footer-right {
  display: flex;
  gap: 8px;
}

/* 加载指示器样式 */
.loading-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  
  /* 毛玻璃背景 */
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(15px);
  -webkit-backdrop-filter: blur(15px);
  
  z-index: 10;
  border-radius: 12px;
}

.loading-progress {
  width: 80%;
  max-width: 400px;
  text-align: center;
}

.progress-bar {
  width: 100%;
  height: 8px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 20px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, #3498db, #2ecc71);
  transition: width 0.3s ease;
}

.loading-controls {
  display: flex;
  gap: 10px;
  justify-content: center;
}

.cancel-btn,
.back-now-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: 500;
}

.cancel-btn {
  background: #e74c3c;
  color: white;
}

.back-now-btn {
  background: #3498db;
  color: white;
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid rgba(243, 243, 243, 0.3);
  border-top-color: rgba(52, 152, 219, 0.8);
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: 16px;
  
  /* 阴影效果 */
  box-shadow: 0 4px 12px rgba(52, 152, 219, 0.2);
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}

/* ============ 滚动条样式 ============ */
/* 为毛玻璃效果优化滚动条 */
.preview-content-wrapper::-webkit-scrollbar {
  width: 10px;
  height: 10px;
}

.preview-content-wrapper::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(5px);
  border-radius: 5px;
}

.preview-content-wrapper::-webkit-scrollbar-thumb {
  background: rgba(52, 152, 219, 0.3);
  border-radius: 5px;
  border: 2px solid rgba(255, 255, 255, 0.1);
  transition: all 0.3s ease;
}

.preview-content-wrapper::-webkit-scrollbar-thumb:hover {
  background: rgba(52, 152, 219, 0.5);
  transform: scale(1.1);
}

/* ============ 响应式设计 ============ */
@media (max-width: 1200px) {
  .header-right {
    flex-direction: column;
    align-items: flex-end;
    gap: 12px;
  }
  
  .pdf-controls {
    flex-direction: column;
    gap: 12px;
  }
  
  .audio-controls-extended {
    flex-direction: column;
    gap: 20px;
  }
}

@media (max-width: 768px) {
  .preview-header {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }
  
  .header-left {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .file-title {
    max-width: 100%;
  }
  
  .header-right {
    flex-direction: column;
    align-items: stretch;
  }
  
  .pdf-preview-section {
    flex-direction: column;
  }
  
  .pdf-sidebar {
    width: 100%;
    height: 200px;
  }
  
  /* 移动端优化毛玻璃效果 */
  .file-preview-container {
    border-radius: 2vh 0 0 2vh;
  }
  
  /* 减小模糊效果以提升性能 */
  .file-preview-container,
  .preview-header,
  .image-container {
    backdrop-filter: blur(8px);
    -webkit-backdrop-filter: blur(8px);
  }
}
</style>