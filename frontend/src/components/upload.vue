<!-- Upload.vue -->
<template>
    <div id="upload-page">
        <div class="upload-header">
            <h2>上传文件</h2>
            <p class="upload-subtitle">将文件拖到此处，或点击选择文件</p>
        </div>

        <div class="upload-container">
            <!-- 上传区域 -->
            <div class="upload-area" @dragover.prevent="onDragOver" @dragleave="onDragLeave" @drop.prevent="onDrop"
                :class="{ 'drag-over': isDragOver }" @click="triggerFileInput">

                <div class="upload-icon">
                    <img src="/source/cloud-upload-alt.svg" alt="上传">
                </div>

                <h3 class="upload-title">拖放文件到此处</h3>
                <p class="upload-hint">支持视频、音频、图片、文档等多种格式</p>
                <p class="upload-hint">系统将根据文件类型自动分类到对应文件夹</p>
                <p class="upload-size">单文件最大支持 5GB</p>

                <div class="upload-btn">
                    点击选择文件
                </div>
<input type="file" ref="fileInput" @change="onFileSelect" multiple hidden>
            </div>

            <!-- 上传队列 -->
<div class="upload-queue" v-if="files.length > 0">
                <div class="queue-header">
                    <h4>上传队列 ({{ files.length }})</h4>  

                    <span class="auto-category-hint" v-if="settings.category === 'auto' && hasMultipleCategories">
                        已启用自动分类：每个文件将上传到对应分类文件夹
                    </span>
                    <span class="auto-category-hint" v-else-if="settings.category === 'auto'">
                        已启用自动分类：所有文件将上传到"{{ autoDetectedCategory }}"文件夹
                    </span>
                    <span class="auto-category-hint" v-else>
                        所有文件将上传到"{{ getCategoryText(settings.category) }}"文件夹
                    </span>
                    <button class="clear-btn" @click="clearQueue" v-if="!uploading">
                        清空队列
                    </button>
                    <button class="start-btn" @click="startUpload" v-if="!uploading">
                        开始上传
                    </button>
                </div>

                <div class="file-list">
                    <div v-for="(file, index) in files" :key="index" class="file-item" >
                        <div class="file-info">
                            <div class="file-icon">
                                <img :src="getFileIcon(file)" alt="文件图标">
                            </div>
                            <div class="file-details">
                                <div class="file-name">{{ file.name }}</div>
                                <div class="file-meta">
                                    <span class="file-size">{{ formatFileSize(file.size) }}</span>
                                    <span class="file-category" :class="getCategoryClass(file.detectedCategory)">
                                        {{ getCategoryText(file.detectedCategory) }}
                                    </span>
                                </div>
                            </div>
                        </div>

                        <div class="file-actions">
                            <!-- 上传进度 -->
                            <div class="upload-progress" v-if="file.progress > 0">
                                <div class="progress-bar">
                                    <div class="progress-fill" :style="{ width: file.progress + '%' }"></div>
                                </div>
                                <span class="progress-text">{{ file.progress }}%</span>
                            </div>

                            <!-- 状态图标 -->
                            <div class="file-status" v-if="file.status">
                                <span :class="['status-badge', file.status, { 'restored-status': file.restored }]">
                                    {{ getStatusText(file.status) }}
                                </span>
                            </div>

                            <button class="remove-btn" @click="removeFile(index)" v-if="!uploading">
                                ×
                            </button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 上传设置 -->
            <div class="upload-settings" v-if="files.length > 0">
                <div class="settings-section">
                    <h4>上传设置</h4>

                    <div class="setting-item">
                        <label class="setting-label">
                            <input type="checkbox" v-model="settings.autoStart">
                            自动开始上传
                        </label>
                    </div>

                    <div class="setting-item">
                        <label class="setting-label">
                            <input type="checkbox" v-model="settings.keepOriginalName">
                            保留原始文件名
                        </label>
                    </div>

                    <div class="setting-item">
                        <label class="setting-label">存储位置：</label>
                        <select v-model="settings.category" class="category-select" @change="onCategoryChange">
                            <option value="auto">自动识别（推荐）</option>
                            <option value="movie">影视</option>
                            <option value="music">音乐</option>
                            <option value="picture">图片</option>
                            <option value="file">文件</option>
                        </select>
                        <span class="setting-hint" v-if="settings.category === 'auto'">
                            (每个文件将根据类型自动分类到对应文件夹)
                        </span>
                        <span class="setting-hint" v-else>
                            (所有文件将上传到"{{ getCategoryText(settings.category) }}"文件夹)
                        </span>
                    </div>

                    <div class="setting-item">
                        <label class="setting-label">文件隐私：</label>
                        <select v-model="settings.privacy" class="privacy-select">
                            <option value="private">仅自己可见</option>
                            <option value="shared">共享给他人</option>
                        </select>
                    </div>

                    <!-- 批量分类修改 -->
                    <div class="setting-item" v-if="hasMultipleCategories && settings.category === 'auto'">
                        <label class="setting-label">批量设置：</label>
                        <select v-model="batchCategory" class="category-select" @change="applyBatchCategory">
                            <option value="">选择分类应用到所有文件</option>
                            <option value="movie">影视</option>
                            <option value="music">音乐</option>
                            <option value="picture">图片</option>
                            <option value="file">文件</option>
                        </select>
                        <span class="setting-hint">
                            (覆盖自动分类，将所有文件设置为同一分类)
                        </span>
                    </div>
                </div>
            </div>
        </div>

<!-- 上传统计 -->
        <div class="upload-stats" v-if="uploadStats.total > 0">
            <div class="stat-item">
                <span class="stat-label">总大小：</span>
                <span class="stat-value">{{ formatFileSize(uploadStats.totalSize) }}</span>
            </div>
            <div class="stat-item">
                <span class="stat-label">已上传：</span>
                <span class="stat-value">{{ uploadStats.uploaded }}/{{ uploadStats.total }}</span>
            </div>
            <div class="stat-item">
                <span class="stat-label">分类统计：</span>
                <span class="stat-value">{{ categoryStats }}</span>
            </div>
        </div>
    </div>
</template>

<script>
import { resourceApi as api } from '../api'

export default {
    name: 'Upload',

    props: {
        username: {
            type: String,
            default: 'admin'
        }
    },

    data() {
        return {
files: [],
            uploading: false,
            isDragOver: false,
            autoDetectedCategory: '',
            batchCategory: '',

            settings: {
                autoStart: false,
                keepOriginalName: true,
                category: 'auto', // 默认为自动识别
                privacy: 'private'
            },

            uploadStats: {
                total: 0,
                uploaded: 0,
                failed: 0,
                totalSize: 0,
                remainingTime: '--'
            }
        }
    },

    computed: {
        // 计算分类统计信息
        categoryStats() {
            const categories = {}
            this.files.forEach(file => {
                const category = file.detectedCategory || 'file'
                categories[category] = (categories[category] || 0) + 1
            })
            
            return Object.entries(categories)
                .map(([cat, count]) => `${this.getCategoryText(cat)}: ${count}`)
.join(', ')
        },
// 检查是否有多种分类
        hasMultipleCategories() {
            if (this.files.length <= 1) return false
            const firstCategory = this.files[0].detectedCategory
            return this.files.some(file => file.detectedCategory !== firstCategory)
        },

restoredFilesCount() {
        return this.files.filter(f => f.restored).length
    },
    

    },

    mounted() {

        // 添加页面刷新/关闭前的确认提示
        window.addEventListener('beforeunload', this.handleBeforeUnload)
    },

    beforeUnmount() {
        // 移除事件监听器
        window.removeEventListener('beforeunload', this.handleBeforeUnload)
    },

    methods: {

        // 触发文件选择
        triggerFileInput() {
            this.$refs.fileInput.click()
        },

       // 文件选择处理
        onFileSelect(event) {
            const selectedFiles = Array.from(event.target.files)
            this.addFiles(selectedFiles)
            event.target.value = '' 
        },
     

        addFiles(fileList) {
            fileList.forEach(file => {
                // 自动检测文件类型和分类
                const fileType = this.getFileType(file)
                const detectedCategory = this.detectFileCategory(file.name, fileType)
                
                this.files.push({
                    file: file,
                    name: file.name,
                    size: file.size,
                    type: fileType,
                    detectedCategory: detectedCategory,
                    progress: 0,
                    status: 'pending',
                    id: Date.now() + Math.random(),
                    restored: false
                })
})

            // 当上传文件超过两个时，自动选择自动识别模式
            if (this.files.length > 2 && this.settings.category !== 'auto') {
                this.settings.category = 'auto'
                console.log('检测到超过2个文件，已自动切换到自动识别模式')
            }

            // 更新自动识别的分类提示
            this.updateAutoDetectedCategory()
            
            this.updateStats()
            

            // 如果设置了自动开始上传
            if (this.settings.autoStart && !this.uploading) {
                this.startUpload()
            }
        },



detectFileCategory(fileName, fileType) {
    if (!fileName || !fileName.includes('.')) {
        return 'file' // 如果没有扩展名，默认归类为文件
    }
    
    const ext = fileName.split('.').pop().toLowerCase()
    
    // 图片文件
    const imageExts = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg', 'webp', 'tiff', 'ico', 'tif', 'psd']
    if (imageExts.includes(ext)) return 'picture'
    
    // 视频文件
    const videoExts = ['mp4', 'avi', 'mkv', 'mov', 'wmv', 'flv', 'm4v', 'mpg', 'mpeg', 'webm', '3gp', 'm2ts', 'ts', 'rmvb', 'rm']
    if (videoExts.includes(ext)) return 'movie'
    
    // 音频文件
    const audioExts = ['mp3', 'wav', 'flac', 'm4a', 'aac', 'ogg', 'wma', 'amr', 'mid', 'midi', 'ape', 'dts', 'ac3']
    if (audioExts.includes(ext)) return 'music'
    
    // 文档文件 - 扩展列表
    const documentExts = [
        'pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 
        'rtf', 'odt', 'ods', 'odp', 'pages', 'numbers', 'key',
        'csv', 'xml', 'json', 'yaml', 'yml', 'md', 'ini', 'log',
        'html', 'htm', 'css', 'js', 'java', 'py', 'cpp', 'c', 'h',
        'go', 'php', 'rb', 'sh', 'bat', 'ps1', 'sql', 'zip', 'rar',
        '7z', 'tar', 'gz', 'bz2', 'iso', 'dmg', 'exe', 'msi', 'apk'
    ]
    if (documentExts.includes(ext)) return 'file'
    
    // 默认返回 'file'
    return 'file'
},

        // 更新自动识别的分类提示
        updateAutoDetectedCategory() {
            if (this.files.length === 0) {
                this.autoDetectedCategory = ''
                return
            }
            
            // 统计最常见的分类
            const categoryCount = {}
            this.files.forEach(file => {
                const category = file.detectedCategory
                categoryCount[category] = (categoryCount[category] || 0) + 1
            })
            
            // 找到出现次数最多的分类
            let maxCount = 0
            let mostCommonCategory = ''
            
            Object.entries(categoryCount).forEach(([category, count]) => {
                if (count > maxCount) {
                    maxCount = count
                    mostCommonCategory = category
                }
            })
            
            this.autoDetectedCategory = this.getCategoryText(mostCommonCategory)
        },

        // 获取分类显示文本
        getCategoryText(category) {
            const categoryMap = {
                'movie': '影视',
                'music': '音乐',
                'picture': '图片',
                'file': '文件',
                'auto': '自动识别'
            }
            return categoryMap[category] || category
        },

        // 获取分类CSS类
        getCategoryClass(category) {
            const classMap = {
                'movie': 'category-movie',
                'music': 'category-music',
                'picture': 'category-picture',
                'file': 'category-file',
            }
            return classMap[category] || ''
        },

        // 拖放处理
        onDragOver() {
            this.isDragOver = true
        },

        onDragLeave() {
            this.isDragOver = false
        },

        onDrop(event) {
            this.isDragOver = false
            const files = Array.from(event.dataTransfer.files)
            this.addFiles(files)
        },

        // 获取文件类型（用于图标）
        getFileType(file) {
            const ext = file.name.split('.').pop().toLowerCase()
            if (['mp4', 'avi', 'mkv', 'mov', 'wmv', 'flv'].includes(ext)) return 'video'
            if (['mp3', 'wav', 'flac', 'm4a', 'aac'].includes(ext)) return 'audio'
            if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg'].includes(ext)) return 'image'
            if (['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt'].includes(ext)) return 'file'
            return 'file'
        },

        // 获取文件图标
        getFileIcon(file) {
            const type = this.getFileType(file.file || file)
            const iconMap = {
                video: '/source/film-ico.svg',
                audio: '/source/music-ico.svg',
                image: '/source/image-ico.svg',
                file: '/source/file-ico.svg'
            }
            return iconMap[type] || iconMap.file
        },


        // 上传文件
        async uploadFile(file, category) {
          try {
            const formData = new FormData()
            formData.append('file', file)
            formData.append('category', category)
            formData.append('username', this.username)
            
            // 确保上传请求也包含认证头
            const response = await api.uploadFile(formData, (progressEvent) => {
              // 上传进度处理
              if (progressEvent.total) {
                const percentCompleted = Math.round((progressEvent.loaded * 100) / progressEvent.total)
                this.updateFileProgress(file.name, percentCompleted)
              }
            })
            
            if (response.data.success) {
              this.updateFileStatus(file.name, 'success')
              this.$message.success(`${file.name} 上传成功`)
            } else {
              this.updateFileStatus(file.name, 'error')
              this.$message.error(`${file.name} 上传失败: ${response.data.message}`)
            }
          } catch (error) {
            console.error('上传错误:', error)
            this.updateFileStatus(file.name, 'error')
            this.handleUploadError(error, file.name)
          }
        },
        
        // 处理上传错误
        handleUploadError(error, fileName) {
          if (error.response) {
            switch (error.response.status) {
              case 401:
                this.$message.error('请重新登录')
                this.$router.push('/login')
                break
              case 413:
                this.$message.error('文件大小超过限制')
                break
              default:
                this.$message.error(`${fileName} 上传失败: ${error.response.data?.message || '服务器错误'}`)
            }
          } else {
            this.$message.error(`${fileName} 上传失败: 网络错误`)
          }
        },
       

       async startUpload() {    

    if (this.files.length === 0) return

    this.uploading = true
    this.uploadStats.uploaded = 0
    this.uploadStats.failed = 0
    

    // 过滤出有文件对象且未完成的文件
    const uploadableFiles = this.files.filter(f => 
        f.file && f.status !== 'success'
    )

    if (uploadableFiles.length === 0) {
        this.uploading = false
        alert('没有找到可上传的文件。请确保所有文件都已正确选择。')
        return
    }

    for (let i = 0; i < uploadableFiles.length; i++) {
        const fileItem = uploadableFiles[i]

        // 开始上传
        fileItem.status = 'uploading'
        fileItem.progress = 0
        this.$forceUpdate()

        try {
            await this.uploadFile(fileItem)
            console.log('上传文件成功:', fileItem.name)
            fileItem.status = 'success'
            fileItem.progress = 100
            this.uploadStats.uploaded++
            this.$forceUpdate()

        } catch (error) {
            console.error('上传文件失败:', error)
            fileItem.status = 'failed'
            fileItem.progress = 0
            this.uploadStats.failed++
            this.$forceUpdate()
        }

        this.updateStats()
    }

    this.uploading = false
    
    // 检查是否全部完成
    const allCompleted = this.files.every(f => f.status === 'success' || f.status === 'failed')
    if (allCompleted) {
        this.$message.success('所有文件上传完成！')
        this.$forceUpdate()
    } else {
        this.$message.warning('部分文件上传失败，请重新尝试。')
    }
},

        // 移除文件（修改后的方法）
        removeFile(index) {
            this.files.splice(index, 1)
            this.updateAutoDetectedCategory()
            this.updateStats()
        },

        // 清空队列（修改后的方法）
        clearQueue() {
            this.files = []
            this.autoDetectedCategory = ''
            this.batchCategory = ''
            this.updateStats()
        },

        // 更新统计信息（修改后的方法）
        updateStats() {
            this.uploadStats.total = this.files.length
            this.uploadStats.totalSize = this.files.reduce((sum, file) => sum + file.size, 0)

            const uploadedCount = this.files.filter(f => f.status === 'success').length
            this.uploadStats.uploaded = uploadedCount
            this.uploadStats.failed = this.files.filter(f => f.status === 'failed').length

            // 计算剩余时间
            if (this.uploading && this.files.length > 0) {
                const remaining = this.files.length - uploadedCount
                this.uploadStats.remainingTime = `${remaining * 2}秒`
            } else {
                this.uploadStats.remainingTime = '--'
            }
            
        },


        // 分类改变时的处理
        onCategoryChange() {
            // 当用户手动选择分类时，只更新全局设置，不影响已检测的文件分类
            if (this.settings.category !== 'auto') {
                // 这里不再更新已检测的文件分类，保持每个文件的独立分类
                console.log('全局分类设置为:', this.settings.category)
            }
        },

        // 批量应用分类
        applyBatchCategory() {
            if (!this.batchCategory) return
            
            this.files.forEach(file => {
                file.detectedCategory = this.batchCategory
            })
            this.updateAutoDetectedCategory()
            this.batchCategory = ''
        },

        // 格式化文件大小
        formatFileSize(bytes) {
            if (bytes === 0) return '0 B'
            const k = 1024
            const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
            const i = Math.floor(Math.log(bytes) / Math.log(k))
            return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
        },

        // 获取状态文本
        getStatusText(status) {
            const statusMap = {
                'pending': '等待中',
                'uploading': '上传中',
                'processing': '处理中',
                'success': '已完成',
                'failed': '失败'
            }
            return statusMap[status] || status
        }

       

 }
}
</script>

<style scoped>
#upload-page {
    width: 100%;
    height: 100%;
    overflow-y: auto;
    padding: 20px;
}

.upload-header {
    text-align: center;
    margin-bottom: 30px;
    color: rgba(255, 255, 255, 0.9);
}

.upload-header h2 {
    font-size: 2.5rem;
    margin-bottom: 10px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    background-clip: text;
    -webkit-text-fill-color: transparent;
}

.upload-subtitle {
    font-size: 1.1rem;
    opacity: 0.8;
    margin-bottom: 20px;
}

.upload-container {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 30px;
    max-width: 1200px;
    margin: 0 auto;
}

.upload-area {
    grid-column: span 2;
    background: rgba(255, 255, 255, 0.1);
    border: 2px dashed rgba(255, 255, 255, 0.3);
    border-radius: 20px;
    padding: 60px 40px;
    text-align: center;
    cursor: pointer;
    transition: all 0.3s ease;
    backdrop-filter: blur(10px);
}

.upload-area:hover,
.upload-area.drag-over {
    background: rgba(255, 255, 255, 0.15);
    border-color: #667eea;
    transform: translateY(-5px);
}

.upload-icon {
    width: 80px;
    height: 80px;
    margin: 0 auto 20px;
    background: rgba(102, 126, 234, 0.2);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
}

.upload-icon img {
    width: 40px;
    height: 40px;
    filter: brightness(0) invert(1);
}

.upload-title {
    font-size: 1.5rem;
    color: white;
    margin-bottom: 10px;
}

.upload-hint,
.upload-size {
    color: rgba(255, 255, 255, 0.7);
    margin-bottom: 5px;
    font-size: 0.95rem;
}
.upload-btn {
    display: inline-block;
    margin-top: 20px;
    padding: 12px 30px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: white;
    border-radius: 25px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.3s ease;
}

.upload-btn:hover {
    transform: scale(1.05);
    box-shadow: 0 10px 20px rgba(102, 126, 234, 0.3);
}

.upload-queue {
    background: rgba(255, 255, 255, 0.08);
    border-radius: 15px;
    padding: 20px;
    backdrop-filter: blur(10px);
}

.queue-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 15px;
    flex-wrap: wrap;
    gap: 10px;
}

.queue-header h4 {
    color: white;
    font-size: 1.2rem;
    margin: 0;
}

.auto-category-hint {
    color: #4fc3f7;
    font-size: 0.9rem;
    background: rgba(79, 195, 247, 0.1);
    padding: 4px 10px;
    border-radius: 12px;
    border: 1px solid rgba(79, 195, 247, 0.3);
}

.clear-btn,
.start-btn {
    padding: 8px 16px;
    border-radius: 20px;
    border: none;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.3s ease;
}

.clear-btn {
    background: rgba(231, 76, 60, 0.2);
    color: #e74c3c;
    margin-right: 10px;
}

.clear-btn:hover {
    background: rgba(231, 76, 60, 0.3);
}

.start-btn {
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: white;
}
.start-btn:hover {
    transform: scale(1.05);
}

.file-list {
    max-height: 300px;
    overflow-y: auto;
}

.file-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px;
    background: rgba(255, 255, 255, 0.05);
    border-radius: 10px;
    margin-bottom: 8px;
    transition: all 0.3s ease;
    gap: 15px; /* 添加间距 */
}

.file-info {
    display: flex;
    align-items: center;
    gap: 12px;
    flex: 1;
    min-width: 0; /* 允许缩小 */
}

.file-details {
    flex: 1;
    min-width: 0; /* 允许缩小 */
    overflow: hidden; /* 防止溢出 */
}

.file-name {
    color: white;
    font-size: 0.95rem;
    margin-bottom: 4px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 150px; /* 减小最大宽度 */
}

.file-meta {
    display: flex;
    gap: 10px;
    align-items: center;
    flex-wrap: wrap;
}

.file-actions {
    display: flex;
    align-items: center;
    gap: 15px;
    flex-shrink: 0; /* 防止缩小 */
    min-width: 200px; /* 确保有足够空间 */
}

.upload-progress {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 120px; /* 调整最小宽度 */
}

.file-status .status-badge {
    padding: 4px 12px;
    border-radius: 12px;
    font-size: 0.8rem;
    font-weight: 600;
    white-space: nowrap; /* 防止状态文本换行 */
}

.file-item:hover {
    background: rgba(255, 255, 255, 0.1);
}

.file-icon {
    width: 40px;
    height: 40px;
    background: rgba(255, 255, 255, 0.1);
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.file-icon img {
    width: 20px;
    height: 20px;
    filter: brightness(0) invert(1);
}

.file-details {
    flex: 1;
}

.file-name {
    color: white;
    font-size: 0.95rem;
    margin-bottom: 4px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 200px;
}

.file-meta {
    display: flex;
    gap: 10px;
    align-items: center;
    flex-wrap: wrap;
}

.file-size {
    color: rgba(255, 255, 255, 0.6);
    font-size: 0.85rem;
}

.file-category {
    font-size: 0.75rem;
    padding: 2px 8px;
    border-radius: 10px;
    font-weight: 600;
}

.category-movie {
    background: rgba(233, 30, 99, 0.2);
    color: #e91e63;
}

.category-music {
    background: rgba(156, 39, 176, 0.2);
    color: #9c27b0;
}

.category-picture {
    background: rgba(33, 150, 243, 0.2);
    color: #2196f3;
}

.category-file {
    background: rgba(76, 175, 80, 0.2);
    color: #4caf50;
}


.file-actions {
    display: flex;
    align-items: center;
    gap: 15px;
}

.upload-progress {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 150px;
}

.progress-bar {
    flex: 1;
    height: 6px;
    background: rgba(255, 255, 255, 0.1);
    border-radius: 3px;
    overflow: hidden;
}

.progress-fill {
    height: 100%;
    background: linear-gradient(90deg, #667eea, #764ba2);
    border-radius: 3px;
    transition: width 0.3s ease;
}

.progress-text {
    color: white;
    font-size: 0.85rem;
    min-width: 40px;
}

.file-status .status-badge {
    padding: 4px 12px;
    border-radius: 12px;
    font-size: 0.8rem;
    font-weight: 600;
}

.status-badge.pending {
    background: rgba(241, 196, 15, 0.2);
    color: #f1c40f;
}

.status-badge.uploading {
    background: rgba(52, 152, 219, 0.2);
    color: #3498db;
}

.status-badge.processing {
    background: rgba(155, 89, 182, 0.2);
    color: #9b59b6;
    animation: processing-pulse 1.5s infinite;
}

.status-badge.success {
    background: rgba(46, 204, 113, 0.2);
    color: #2ecc71;
}

.status-badge.failed {
    background: rgba(231, 76, 60, 0.2);
    color: #e74c3c;
}

.remove-btn {
    width: 24px;
    height: 24px;
    border-radius: 50%;
    background: rgba(231, 76, 60, 0.2);
    color: #e74c3c;
    border: none;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    font-size: 1.2rem;
    transition: all 0.3s ease;
}

.remove-btn:hover {
    background: rgba(231, 76, 60, 0.3);
    transform: scale(1.1);
}

.upload-settings {
    background: rgba(255, 255, 255, 0.08);
    border-radius: 15px;
    padding: 20px;
    backdrop-filter: blur(10px);
}

.settings-section h4 {
    color: white;
    margin-bottom: 15px;
    font-size: 1.2rem;
}

.setting-item {
    margin-bottom: 15px;
}

.setting-label {
    display: flex;
    align-items: center;
    gap: 8px;
    color: rgba(255, 255, 255, 0.9);
    font-size: 0.95rem;
    cursor: pointer;
}

.setting-label input[type="checkbox"] {
    width: 16px;
    height: 16px;
    cursor: pointer;
}

.setting-hint {
    color: rgba(255, 255, 255, 0.6);
    font-size: 0.85rem;
    margin-left: 10px;
}

.category-select,
.privacy-select {
    width: 100%;
    padding: 8px 12px;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 8px;
    color: white;
    font-size: 0.95rem;
    cursor: pointer;
    margin-top: 5px;
}

.category-select option,
.privacy-select option {
    background: #2c3e50;
    color: white;
}

.upload-stats {
    display: flex;
    justify-content: center;
    gap: 30px;
    margin-top: 30px;
    padding: 20px;
    background: rgba(255, 255, 255, 0.05);
    border-radius: 15px;
    backdrop-filter: blur(10px);
    flex-wrap: wrap;
}

.stat-item {
    text-align: center;
    min-width: 150px;
}

.stat-label {
    display: block;
    color: rgba(255, 255, 255, 0.7);
    font-size: 0.9rem;
    margin-bottom: 5px;
}

.stat-value {
    display: block;
    color: white;
    font-size: 1.1rem;
    font-weight: 600;
}

/* 滚动条样式 */
.file-list::-webkit-scrollbar {
    width: 6px;
}

.file-list::-webkit-scrollbar-track {
    background: rgba(255, 255, 255, 0.1);
    border-radius: 3px;
}

.file-list::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.3);
    border-radius: 3px;
}

.file-list::-webkit-scrollbar-thumb:hover {
    background: rgba(255, 255, 255, 0.4);
}

/* 响应式设计 */
@media (max-width: 768px) {
    .upload-container {
        grid-template-columns: 1fr;
        gap: 20px;
    }

    .upload-area {
        grid-column: span 1;
        padding: 40px 20px;
    }

    .upload-queue {
        grid-column: span 1;
        padding: 15px;
    }

    .upload-settings {
        grid-column: span 1;
        padding: 15px;
    }

    .upload-stats {
        flex-direction: column;
        gap: 15px;
        padding: 15px;
    }

    .file-item {
        flex-direction: column;
        align-items: stretch;
        gap: 12px;
        padding: 15px;
    }

    .file-info {
        flex-direction: row;
        align-items: center;
        gap: 12px;
    }

    .file-actions {
        flex-direction: row;
        justify-content: space-between;
        align-items: center;
        gap: 10px;
        min-width: auto;
        width: 100%;
    }

    .upload-progress {
        min-width: 100px;
        flex: 1;
    }

    .queue-header {
        flex-direction: column;
        align-items: stretch;
        gap: 10px;
    }

    .auto-category-hint {
        font-size: 0.8rem;
        padding: 3px 8px;
    }

    .upload-title {
        font-size: 1.3rem;
    }

    .upload-hint,
    .upload-size {
        font-size: 0.9rem;
    }

    .upload-btn {
        padding: 10px 25px;
        font-size: 0.9rem;
    }
    
    .file-name {
        max-width: 180px;
        font-size: 0.9rem;
    }
    
    .file-meta {
        flex-wrap: wrap;
        gap: 8px;
    }
    
    .file-size,
    .file-category {
        font-size: 0.8rem;
    }
    
    .progress-text {
        font-size: 0.8rem;
        min-width: 35px;
    }
    
    .status-badge {
        font-size: 0.75rem;
        padding: 3px 10px;
    }
    
    .setting-label {
        flex-direction: column;
        align-items: flex-start;
        gap: 5px;
    }
    
    .setting-hint {
        margin-left: 0;
        font-size: 0.8rem;
    }
}
/* 处理中状态的动画效果 */
@keyframes processing-pulse {
    0% {
        opacity: 1;
    }
    50% {
        opacity: 0.7;
    }
    100% {
        opacity: 1;
    }
}

/* 恢复文件样式 */
.file-item.restored-file {
    opacity: 0.7;
    border-left: 3px solid #ff9800;
}

.restore-hint {
    color: #ff9800;
    font-size: 0.8rem;
    background: rgba(255, 152, 0, 0.1);
    padding: 2px 6px;
    border-radius: 4px;
    margin-left: 8px;
}

.status-badge.restored-status {
    background: rgba(255, 152, 0, 0.2);
    color: #ff9800;
    border: 1px solid rgba(255, 152, 0, 0.3);
}

</style>