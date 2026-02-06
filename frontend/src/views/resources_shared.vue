<template>
  <div class="shared-resources-container">
    <h2>共享资源</h2>
    
    <el-table :data="sharedResources" style="width: 100%">
      <el-table-column prop="originalName" label="文件名" width="300">
        <template #default="scope">
          <div class="file-name">
            <el-icon :size="20" class="file-icon">
              <Document v-if="scope.row.fileType.includes('text')" />
              <Picture v-else-if="scope.row.fileType.includes('image')" />
              <VideoPlay v-else-if="scope.row.fileType.includes('video')" />
              <Headset v-else-if="scope.row.fileType.includes('audio')" />
              <Document v-else />
            </el-icon>
            <span>{{ scope.row.originalName }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="category" label="分类" width="100">
        <template #default="scope">
          <el-tag :type="getCategoryType(scope.row.category)">
            {{ getCategoryLabel(scope.row.category) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="owner" label="分享者" width="120">
      </el-table-column>
      <el-table-column prop="fileSize" label="大小" width="120">
        <template #default="scope">
          {{ formatFileSize(scope.row.fileSize) }}
        </template>
      </el-table-column>
      <el-table-column prop="uploadDate" label="分享时间" width="180">
        <template #default="scope">
          {{ formatDate(scope.row.uploadDate) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="scope">
          <el-button 
            size="small" 
            type="primary" 
            @click="handleDownload(scope.row)"
          >
            下载
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
import { ref, onMounted } from 'vue'
import api from '../api'
import { ElMessage } from 'element-plus'
import {
  Document,
  Picture,
  VideoPlay,
  Headset
} from '@element-plus/icons-vue'

export default {
  components: { Document, Picture, VideoPlay, Headset },
  setup() {
    const sharedResources = ref([])
    
    const loadSharedResources = async () => {
      try {
        const response = await api.getSharedResources()
        sharedResources.value = response.data
      } catch (error) {
        ElMessage.error('加载共享资源失败')
      }
    }
    
    const handleDownload = async (resource) => {
      try {
        const response = await api.downloadResource(resource.id)
        
        const url = window.URL.createObjectURL(new Blob([response.data]))
        const link = document.createElement('a')
        link.href = url
        link.setAttribute('download', resource.originalName)
        document.body.appendChild(link)
        link.click()
        link.remove()
      } catch (error) {
        ElMessage.error('下载失败')
      }
    }
    
    const getCategoryType = (category) => {
      const types = {
        MOVIE: 'success',
        MUSIC: 'warning',
        PICTURE: 'danger',
        FILE: 'info'
      }
      return types[category] || 'info'
    }
    
    const getCategoryLabel = (category) => {
      const labels = {
        MOVIE: '电影',
        MUSIC: '音乐',
        PICTURE: '图片',
        FILE: '文档'
      }
      return labels[category] || '其他'
    }
    
    const formatFileSize = (bytes) => {
      if (bytes === 0) return '0 B'
      const k = 1024
      const sizes = ['B', 'KB', 'MB', 'GB']
      const i = Math.floor(Math.log(bytes) / Math.log(k))
      return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
    }
    
    const formatDate = (dateString) => {
      const date = new Date(dateString)
      return date.toLocaleString('zh-CN')
    }
    
    onMounted(() => {
      loadSharedResources()
    })
    
    return {
      sharedResources,
      handleDownload,
      getCategoryType,
      getCategoryLabel,
      formatFileSize,
      formatDate
    }
  }
}
</script>

<style scoped lang="scss">
.shared-resources-container {
  padding: 20px;
  background: white;
  border-radius: 10px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  
  h2 {
    margin-bottom: 20px;
    color: #333;
  }
  
  .file-name {
    display: flex;
    align-items: center;
    gap: 10px;
    
    .file-icon {
      color: #667eea;
    }
  }
}
</style>