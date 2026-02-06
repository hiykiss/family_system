<template> 

<!-- 顶部搜索面板（点击搜索按钮时显示） -->
    <div class="top-search-panel" :class="{ active: showTopSearch }">
      <div class="search-panel-content">
        <form id="search_bar" @submit.prevent="handleSearch">
          <div class="search-wrapper">
            <input type="text" 
                   placeholder="搜索资源、文件、图片..." 
                   id="global_search" 
                   v-model="searchQuery"
                   @focus="onSearchFocus"
                   @blur="onSearchBlur"
                   @keydown="handleKeyDown">
            <button v-if="searchQuery" class="clear-btn" @click="clearSearch" type="button">
              <span>×</span>
            </button>
            <button type="submit" class="search-btn" :disabled="isSearching">
              <img src="/source/search.svg" alt="搜索">
              <span class="search-text">{{ isSearching ? '搜索中...' : '搜索' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- 主体内容 -->
  <div id="mainpage">
    <Aurora :colorStops="['#f72585', '#3a0ca3', '#4361ee']" :blend="0.5" :amplitude="1.0" :speed="0.7"
      class="aurora-bg" />
    <div id="home_page">
      <div id="header">
        <div v-for="item in menuItems" :key="item.id" :class="['items', item.id, {
          selected: selectedMenu === item.id,
hovered: hoveredIcons[item.id]
        }]" @mouseover="hoverIcon(item.id)" @mouseout="unhoverIcon(item.id)" @click="selectMenu(item.id)">
          <img class="ico" :id="`${item.id}_ico`" :src="getIconPath(item.icon, item.id)" :alt="item.id">
          <span class="text">{{ item.text }}</span>
        </div>
      </div>
      <!-- 主体内容 -->
 <Content ref="contentComponent" 
         @resource-click="handleResourceClick"
         @drag-start="handleDragStart"
         @drag-end="handleDragEnd" 
         :selected-menu="selectedMenu"/>
  </div>

   <div id="footer">
    <!-- 左侧：用户信息 -->
    <div id="user_info" @click="showUserInfoPanel">
      <div class="avatar-container">
        <img src="/source/user_avatar.svg" alt="头像" class="avatar">
        <div class="user-details">
          <span id="username_display">{{ username }}</span>
          <span class="user-status">在线</span>
        </div>
      </div>
    </div>
    <!--筛选按钮 -->
      <div class="control-item filter-btn" @click="showSearchFilterPanel" title="筛选资源">
          <div class="control-icon">
          <img src="/source/filter.svg" alt="筛选"> 
            <span class="filter-badge" v-if="hasActiveFilters">{{ activeFilterCount }}</span>
          </div>
        </div>   
         <!-- 搜索按钮 -->
      <div v-if="isMobileView" class="control-item" @click="toggleTopSearch" title="搜索">
        <div class="control-icon">
          <img src="/source/sousuo.svg" alt="搜索">
        </div>
      </div>

<!--普通搜索面板-->
     <div id="search_container">
      <form id="search_bar" @submit.prevent="handleSearch">
        <div class="search-wrapper">
          <input type="text" 
                 placeholder="搜索资源、文件、图片..." 
                 id="global_search" 
                 v-model="searchQuery"
                 @focus="onSearchFocus"
                 @blur="onSearchBlur"
                 @keydown="handleKeyDown">
                  <button v-if="searchQuery" class="clear-btn" @click="clearSearch"type="button" >
            <span>×</span>
          </button>
          <button type="submit" class="search-btn" :disabled="isSearching">
            <img src="/source/search.svg" alt="搜索">
            <span class="search-text">{{ isSearching ? '搜索中...' : '搜索' }}</span>
          </button>
        </div>
        <!-- 搜索结果统计 -->
        <div class="search-stats" v-show="showSearchResults && searchResults.length > 0">
          <span class="stats-text">
            找到 {{ searchStats.total }} 个相关资源
            <span v-if="Object.keys(searchStats.categories).length > 0" class="category-stats">
              （
              <span v-for="(count, category) in searchStats.categories" :key="category" class="category-item">
{{ category }}: {{ count }}
              </span>
              ）
            </span>
          </span>
          <button class="clear-search-btn" @click="clearSearch">清除搜索</button>
        </div>
      </form>
    </div>
  
   <!-- 底部控制按钮 -->
      <div id="footer_controls">      
<!-- 删除按钮 -->
        <div class="control-item drag-delete" 
               :class="{ 'drag-over': isDragOver, 'drag-active': isDragActive }"
               @drop="handleResourceDrop"
               @dragover.prevent="handleDragOver"
               @dragenter.prevent="handleDragEnter"
               @dragleave="handleDragLeave"
               title="拖动资源卡片到此处删除">
            <div class="control-icon">
              <img src="/source/delete.svg" alt="删除">
              <span class="drag-hint" v-if="isDragActive">
                {{ isDragOver ? '释放删除' : '拖动到此处删除' }}
              </span>
            </div>
            <span class="control-text">删除</span>
          </div>
      <!-- 用户信息按钮 -->
      <div class="control-item" @click="showUserInfoPanel" title="用户信息">
        <div class="control-icon">
          <img src="/source/user_ico.svg" alt="用户">
        </div>
         <span class="control-text" style="color:#caf98c; opacity: 0.6;">用户</span>
      </div>
      <!-- 设置按钮 -->
      <div class="control-item" @click="showSettingsPanel" title="设置">
        <div class="control-icon">
          <img src="/source/setting.png" alt="设置">
        </div>
        <span class="control-text" style="color:black; opacity: 0.7;">设置</span>
      </div>
    </div>
  </div>

    <!-- 搜索筛选面板 -->
    <div class="search-filter-panel" :class="{ active: showfilterpanel }">
      <div class="filter-header">
        <h3>筛选条件</h3>
        <div class="filter-actions">
          <button @click="clearFilters">重置</button>
          <button class="close-filter-btn" @click="closeSearchFilterPanel"type="button">
            <img src="/source/close.svg" alt="关闭">
          </button>
        </div>
      </div>
      <div class="filter-options">
        <div class="filter-group">
          <label>分类</label>
          <select v-model="searchFilters.category">
            <option value="">全部</option>
            <option value="movie">影视</option>
            <option value="music">音乐</option>
            <option value="picture">图片</option>
            <option value="file">文件</option>
          </select>
        </div>
        <div class="filter-group">
          <label>大小</label>
          <select v-model="searchFilters.size">
            <option value="">全部</option>
            <option value="small">小于 10MB</option>
            <option value="medium">10MB - 100MB</option>
            <option value="large">大于 100MB</option>
          </select>
        </div>
        <div class="filter-group">
  <label>日期</label>
  <select v-model="searchFilters.dateRange">
    <option value="">全部</option>
    <option value="today">今天</option>
    <option value="week">本周</option>
    <option value="month">本月</option>
    <option value="custom">自定义</option>
  </select>
</div>
<div class="filter-group" v-if="searchFilters.dateRange === 'custom'">
  <label>开始日期</label>
  <input type="date" v-model="searchFilters.startDate">
</div>

<div class="filter-group" v-if="searchFilters.dateRange === 'custom'">
  <label>结束日期</label>
  <input type="date" v-model="searchFilters.endDate">
</div>
        <button class="apply-filter-btn" @click="applyFilters">应用筛选</button>
      </div>
    </div>



<!--  设置面板 -->    
    <div class="overlay" v-show="SettingsOverlay" @click="closeSettingsPanel"></div>
    <div class="overlay" v-show="UserInfoOverlay" @click="closeUserInfoPanel"></div>

    <div class="settings-panel" :class="{ active: SettingsPanel }">
      <div class="settings-header">
        <h2>系统设置</h2>
        <button id="close-settings" @click="closeSettingsPanel">■</button>
      </div>
      <div id="user-avatar">用户头像</div>
      <div class="settings-section">
        <h3>个人信息</h3>
        <div class="form-group">
          <label>用户名</label>
          <input type="text" v-model="settings.username">
        </div>
        <div class="form-group">
          <label>电子邮件</label>
          <input type="email" v-model="settings.email">
        </div>
      </div>

      <div class="settings-section">
        <h3>存储设置</h3>
        <div class="form-group">
          <label>总空间</label>
          <input type="text" value="2TB" disabled>
        </div>
        <div class="form-group">
<label>已使用</label>
          <input type="text" value="1.2TB (60%)" disabled>
        </div>
      </div>

      <div class="settings-section">
<h3>系统设置</h3>
        <div class="form-group">
          <label>主题</label>
          <select v-model="settings.theme">
            <option value="default">默认主题</option>
            <option value="dark">深色模式</option>
            <option value="light">浅色模式</option>
          </select>
        </div>
        <div class="form-group">
          <label>语言</label>
          <select v-model="settings.language">
            <option value="zh-CN">简体中文</option>
            <option value="en">English</option>
          </select>
        </div>
      </div>
      <button id="submit-btn" @click="saveSettings">保存设置</button>
    </div>
  <!-- 用户信息面板 -->
   <UserInfo ref="userInfoComponent" 
    :show="UserInfoPanel"
   :name="username"
    @close-panel="closeUserInfoPanel"
  
   />

    </div>
</template>

<script>
import Aurora from "@/components/Aurora.vue"
import Content from "@/components/content.vue"
import UserInfo from "@/components/userinfo.vue"
import { resourceApi as api } from '../api' 
import { ElMessage, ElMessageBox } from 'element-plus'

export default {

  name: 'plan_B',

  components: {
    Aurora,
    UserInfo,
    Content
  },
  data() {
    return {
      username: '',
      selectedMenu: 'movie',
      SettingsPanel: false,
      SettingsOverlay: false,
      UserInfoPanel: false,
      UserInfoOverlay: false,
      searchQuery: '',
      hoveredIcons: {},
      isSearchFocused: false,
       isDragOver: false, 
      isDragActive: false,
      // 响应式状态
      isMobileView: false,
      showTopSearch: false,
      screenWidth: 0,
      settings: {
        username: '用户名',
        email: 'user@example.com',
        theme: 'default',
        language: 'zh-CN'
      },
      menuItems: [
        { id: 'movie', text: '影视', icon: 'movie' },
        { id: 'music', text: '音乐', icon: 'music' },
        { id: 'picture', text: '图片', icon: 'picture' },
        { id: 'file', text: '文件', icon: 'file' },
        { id: 'share', text: '共享', icon: 'share' },
        { id: 'upload', text: '上传', icon: 'upload' }
      ],
      iconMappings: {
        'movie': 'film',
        'music': 'music',
        'picture': 'image',
        'file': 'file',
        'share': 'share-alt',
        'upload': 'cloud-upload-alt'
      },
      typeNames: {
        'movie': '影视',
        'music': '音乐',
        'picture': '图片',
'file': '文件',
        'share': '共享',
        'upload': '上传'
      },
      //search
      showfilterpanel: false,
       searchResults: [],
      isSearching: false,
      showSearchResults: false,
       searchFilters: {
      category: '',
      size: '',
      dateRange: '',
      startDate: '',
      endDate: ''
    }
  
  }
  },

  computed: {
    currentTypeName() {
      return this.typeNames[this.selectedMenu] || '资源';
    },
    searchStats() {
      if (!this.showSearchResults) return { total: 0, categories: {}, totalSize: 0 };
    return {
      total: this.searchResults.length,
      categories: this.getSearchCategories(),
      totalSize: this.calculateTotalSize()
    };
    },
    // 添加筛选状态计算
    hasActiveFilters() {
      return Object.values(this.searchFilters).some(value => 
        value !== '' && value !== null && value !== undefined
      );
    },
    activeFilterCount() {
      return Object.values(this.searchFilters).filter(value => 
        value !== '' && value !== null && value !== undefined
      ).length;
    }
  },

  mounted() {
    // 获取用户名
    if (localStorage.getItem('user')) {
      const userData = localStorage.getItem('user');
      const user = JSON.parse(userData)
      this.username = user.username;
      this.settings.username = this.username;
      ElMessage.success('欢迎回来，' + this.username + '！');
    }
    else {  
      ElMessage.info('请先登录');
    }

    // 初始化屏幕尺寸检测
    this.screenWidth = window.innerWidth; // 添加这行
  this.handleResize();
    window.addEventListener('resize', this.handleResize);
    document.addEventListener('click', this.closeFunctionSelector);
    
  },



beforeUnmount() {
  window.removeEventListener('resize', this.handleResize);
    document.removeEventListener('click', this.closeFunctionSelector);

  },

  methods: {
    // 获取图标路径 - 修改为使用绝对路径
getIconPath(iconName, itemId) {
      const suffix = this.selectedMenu === itemId || this.hoveredIcons[itemId]
        ? '_mouseOver.svg'
        : '.svg';
      return `/source/${iconName}${suffix}`;
    },

    // 处理拖动开始
    handleDragStart() {
      console.log('Content组件开始拖动')
      this.isDragActive = true
    },
    
    // 处理拖动结束
    handleDragEnd() {
      console.log('Content组件拖动结束')
      this.isDragActive = false
      this.isDragOver = false
    },
    
    // 处理资源拖动删除
    handleResourceDrop(event) {
      event.preventDefault()
      this.isDragOver = false
      this.isDragActive = false
      
      try {
        // 获取拖动数据
        const dragData = JSON.parse(event.dataTransfer.getData('application/json'))
        
        if (dragData.type === 'resource') {
          const resource = dragData.resource
          console.log('拖动删除资源:', resource)
          // 显示确认对话框
          ElMessageBox.confirm(
            `确定要删除资源 "${resource.name}" 吗？`,
            '删除确认',
            {
              confirmButtonText: '确定',
              cancelButtonText: '取消',
              type: 'warning',
            }
          ).then(async () => {
            // 调用删除API
            const response = await api.deleteResource(resource.id)
            
            if (response.status === 200) {
              ElMessage.success('资源删除成功')
              
              // 触发Content组件的刷新
              if (this.$refs.contentComponent && this.$refs.contentComponent.refreshResources) {
                this.$refs.contentComponent.refreshResources()
              }
            } else {
              ElMessage.error('删除失败: ' + response.message)
            }
          }).catch(() => {
            // 用户取消删除
            ElMessage.info('已取消删除')
          })
        }
      } catch (error) {
        console.error('拖动删除处理错误:', error)
        ElMessage.error('删除失败，请重试')
      }
    },
    
    // 拖动悬停处理
    handleDragOver(event) {
      event.preventDefault()
      event.dataTransfer.dropEffect = 'move'
    },
    
    // 拖动进入处理
    handleDragEnter(event) {
      event.preventDefault()
      this.isDragOver = true
    },
    
    // 拖动离开处理
    handleDragLeave(event) {
      // 只有当离开删除区域时才取消高亮
      if (!event.currentTarget.contains(event.relatedTarget)) {
        this.isDragOver = false
      }
    },

    // 鼠标悬停效果
    hoverIcon(itemId) {
      this.hoveredIcons[itemId] = true;
    },
    unhoverIcon(itemId) {
      // 只有在不是当前选中项时才移除悬停状态
      if (this.selectedMenu !== itemId) {
        this.hoveredIcons[itemId] = false;
      }
    },
    //选中
    selectMenu(menuId) {
      // 检查是否正在预览文件
      if (this.$refs.contentComponent && this.$refs.contentComponent.showPreviewPage) {
        // 显示确认对话框
        ElMessageBox.confirm(
          '选择其他资源库会关闭当前文件预览，取消或者确定',
          '确认切换',
          {
            distinguishCancelAndClose: true,
            confirmButtonText: '确定',
            cancelButtonText: '取消'
          }
        ).then(() => {
          // 用户点击确定，关闭预览并切换菜单
          this.performMenuSwitch(menuId);
        }).catch(action => {
          // 用户点击取消，不进行任何操作
          if (action === 'cancel') {
            console.log('用户取消切换菜单');
          }
        });
      }else 
          if(this.$refs.contentComponent.isShowingSearchResults){
      ElMessage.warning('请先关闭搜索结果再切换菜单');
      }
       else {
        // 没有预览文件，直接切换菜单
        this.performMenuSwitch(menuId);
      }
    },
    
    // 执行菜单切换逻辑
    performMenuSwitch(menuId) {
      this.selectedMenu = menuId;

      switch(menuId){
      case 'upload' :
        this.$refs.contentComponent.showUpload();
         this.$refs.contentComponent.showPreviewPage = false;
        break;
        
      default:
        this.$refs.contentComponent.loadResources(menuId);
        this.$refs.contentComponent.showResourceLibrary();
        this.$refs.contentComponent.showPreviewPage = false;
        break;
      }

      this.hoveredIcons[menuId] = true;
      Object.keys(this.hoveredIcons).forEach(key => {
        if (key !== menuId) {
          this.hoveredIcons[key] = false;
        }
      });
    },

     handleResourceClick(resource) {
console.log('父组件收到资源点击:', resource);
    },
  

    //搜索相关逻辑------------------------------------
    // 显示关闭搜索筛选面板
    showSearchFilterPanel() {
      if (this.showfilterpanel===true) 
        this.closeSearchFilterPanel();
      else
      this.showfilterpanel = true;
    },
    closeSearchFilterPanel() {
      this.showfilterpanel = false;
    },


    async handleSearch() {
      const query = this.searchQuery.trim();
       if (!query && this.isAllFiltersEmpty()) {
    ElMessage.warning('请输入搜索关键词或设置筛选条件');
    return;
  }
  
  this.isSearching = true;
  this.showSearchResults = true;
 this.$refs.contentComponent.showPreviewPage = false;
 this.$refs.contentComponent.showUploadPage = false; 
  
  try {
    // 构建搜索参数
    const searchParams = {
      keyword: query
    };
    
    if (this.searchFilters.category) {
      searchParams.category = this.searchFilters.category;
    }
    
    if (this.searchFilters.size) {
      searchParams.size = this.searchFilters.size;
    }
    
if (this.searchFilters.dateRange) {
      searchParams.dateRange = this.searchFilters.dateRange;
      
      // 只有当 dateRange 是 'custom' 时才传递 startDate 和 endDate
      if (this.searchFilters.dateRange === 'custom') {
        if (this.searchFilters.startDate) {
          searchParams.startDate = this.searchFilters.startDate;
        }
        if (this.searchFilters.endDate) {
          searchParams.endDate = this.searchFilters.endDate;
        }
      }
    }
    
    const response = await api.searchResources(searchParams);
    
    if (response.status === 200) {
      this.searchResults = response.data.data || response.data || [];
      console.log('搜索结果:', this.searchResults);
      ElMessage.success(`找到 ${this.searchResults.length} 个相关资源`);
      // 通知content组件显示搜索结果
      if (this.$refs.contentComponent && this.$refs.contentComponent.displaySearchResults) {
        this.$refs.contentComponent.displaySearchResults(this.searchResults, query);
      }
    } else {
      throw new Error('API返回错误状态');
    }
    
  } catch (apiError) {
    console.warn('API搜索失败，使用本地搜索:', apiError);
    this.performLocalSearch(query);
  } finally {
    this.isSearching = false;
}
},

    // 本地搜索（当API不可用时）
    performLocalSearch(query) {
    if (this.$refs.contentComponent && this.$refs.contentComponent.resources) {
    const resources = this.$refs.contentComponent.resources;
    if (!Array.isArray(resources)) {
    console.warn('资源列表不是数组:', resources);
    this.searchResults = [];
    return;
    }
    
    this.searchResults = resources.filter(resource => {
    if (!resource) return false;
    
    const searchText = query.toLowerCase();
    return (
    (resource.name && resource.name.toLowerCase().includes(searchText)) ||
    (resource.category && resource.category.toLowerCase().includes(searchText)) ||
    (resource.fileType && resource.fileType.toLowerCase().includes(searchText)) ||
    (resource.description && resource.description.toLowerCase().includes(searchText))
    );
    });
    
    ElMessage.info(`本地搜索找到 ${this.searchResults.length} 个相关资源`);
    } else {
    ElMessage.warning('无法执行搜索，请先加载资源');
    this.searchResults = [];
    }
    },
// 检查所有筛选条件是否为空
    isAllFiltersEmpty() {
    return !this.searchFilters.category && 
           !this.searchFilters.size && 
           !this.searchFilters.dateRange;
  },
  // 应用筛选条件
  applyFilters() {
    // 即使没有搜索关键词，也可以应用筛选条件
    if (!this.searchQuery.trim() && this.isAllFiltersEmpty()) {
      ElMessage.warning('请设置筛选条件');
      return;
    }
    
    this.handleSearch();
  },
  
  // 清除筛选条件
  clearFilters() {
    this.searchFilters = {
      category: '',
      size: '',
      dateRange: '',
      startDate: '',
      endDate: ''
    };
    
    // 如果有搜索关键词，重新搜索
    if (this.searchQuery.trim()) {
      this.handleSearch();
    } else {
      // 清除筛选面板
      this.showfilterpanel = false;
      
      // 通知content组件恢复正常显示
      if (this.$refs.contentComponent && this.$refs.contentComponent.showResourceLibrary) {
        this.$refs.contentComponent.showResourceLibrary();
      }
    }
  },

    // 清除搜索
    clearSearch() {
      this.searchQuery = '';
      this.searchResults = [];
      this.showSearchResults = false;
      this.searchFilters = {
        category: '',
        size: '',
        dateRange: ''
      };
      
      // 通知content组件恢复正常显示
      if (this.$refs.contentComponent && this.$refs.contentComponent.showResourceLibrary) {
        this.$refs.contentComponent.clearSearchResults();
      }
    },

    // 获取搜索结果的分类统计
    getSearchCategories() {
      const categories = {};
      if (!this.searchResults || this.searchResults.length === 0) {
        return categories;
      }
      this.searchResults.forEach(resource => {
        const category = resource.category || '其他';
        categories[category] = (categories[category] || 0) + 1;
      });
      return categories;
    },

    // 计算搜索结果总大小
    calculateTotalSize() {
      if (!this.searchResults || this.searchResults.length === 0) {
        return 0;
      }
      return this.searchResults.reduce((total, resource) => total + (resource.size || 0), 0);
    },

    // 搜索框焦点事件增强
    onSearchFocus() {
      this.isSearchFocused = true;
    },
    
    onSearchBlur() {
      setTimeout(() => {
        this.isSearchFocused = false;
      }, 200);
    },
    
 handleKeyDown(event) {
      if (event.key === 'Escape') {
        this.clearSearch();
      } else if (event.key === 'Enter' && !event.shiftKey) {
        event.preventDefault();
        this.handleSearch();
      }
    },

    // 设置面板控制
    showSettingsPanel() {
      this.SettingsPanel = true;
      this.SettingsOverlay = true;
    },

    closeSettingsPanel() {
      this.SettingsPanel = false;
      this.SettingsOverlay = false;
    },

    // 用户信息面板控制
    showUserInfoPanel() {
      this.UserInfoPanel = true;
      this.UserInfoOverlay = true;
    },

    closeUserInfoPanel() {
      this.UserInfoPanel = false;
      this.UserInfoOverlay = false;
    },

    // 保存设置
    saveSettings() {
      // 更新用户名
      this.username = this.settings.username;
      sessionStorage.setItem('username', this.username);

      alert('设置已保存！');
      this.closeSettingsPanel();
    },

    handleResize() {
      this.screenWidth = window.innerWidth;
      this.isMobileView = this.screenWidth <= 768;
    },
    
    // 切换顶部搜索面板
    toggleTopSearch() {
      this.showTopSearch = !this.showTopSearch;
      if (this.showTopSearch) {
        // 延迟聚焦输入框，确保动画完成后聚焦
        setTimeout(() => {
          const searchInput = document.getElementById('global_search');
          if (searchInput) {
            searchInput.focus();
          }
        }, 300);
      }
    },
     

  },

};
</script>


<style>

/* 响应式设计 */
@media (max-width: 1024px) {
  #footer {
    padding: 0 20px;
  }
  
  #search_container {
    flex: 0 0 40%;
  }
  
  .search-btn .search-text {
    display: none;
  }
  
  .search-btn {
    padding: 0 15px;
  }
}

/* 移动端响应式优化 */
@media (max-width: 768px) {
  #user_info {
    display: none;
  }

  #search_container {
    display: none !important
  }
  /* 调整底部布局 */
  #footer {
    padding: 0 10px;
    justify-content: center;
  }
  
  #footer_controls {
    flex: 1;
    max-width: 500px;
  }
    .search-text {
    display: none;
  }

}

@media (max-width:480px) {

  
/* 调整底部布局以适应小屏幕 */
  #footer {
    padding: 0 5px;
    justify-content: space-between;
  }
  
  /* 减小右边三个按钮的间距 */
  #footer_controls {
    gap: 8px !important;
    max-width: 100%;
    flex: 1;
    justify-content: center;
  }


  /* 隐藏按钮文字，只显示图标 */
  .control-text {
    display: none;
  }
  
}



.problematic-element {
    transform: translate3d(0, 0, 0);
}
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0%;
}

:root {
  --transition: all 0.3s ease;
  --maincolor: #4087da;
}

html,
body {
  background: transparent !important;
  width: 100vw;
  height: 100%;
  margin: 0;
  padding: 0;
  overflow: hidden;

}

#mainpage {
  position: fixed;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background-color: black;
}

.aurora-bg {
  position: fixed !important;
  top: 0 !important;
  left: 0 !important;
  width: 100vw !important;
  height: 100vh !important;
  z-index: -10 !important;
  /* 放在最底层 */
}

#home_page {
  position: relative;
  /* 确保内容在背景之上 */
  z-index: 1;
  width: 100%;
  height: 90%;
}

#header {
  float: left;
  width: 20%;
  height: 100%;
}



.items {
  box-sizing: border-box;
  transition: all 0.3s ease;
  display: flex; /* 改为flex布局 */
  align-items: center;
  justify-content: flex-start;
  margin: 5px 0 0 10px;
  padding: 0 15px;
  height: 80px;
  width: 80px;
  border-radius: 40px;
  position: relative;
  cursor: pointer;
  overflow: hidden; 
}


.items.hovered {
  width: 200px !important;
  height: 80px !important;
  cursor: pointer !important;
}


.items.selected {
  width: 200px !important;
  height: 80px !important;
  cursor: pointer !important;
  transform: translateX(5px) !important;

}

.items.selected.hovered {
  cursor: pointer;
  transform: translateX(8px) scale(1.02);
  box-shadow: -12px 8px 20px rgba(0, 0, 0, 0.4) !important;
}
/* 修改 .text 样式 */
.text {
  font-size: 30px;
  font-weight: 700;
  text-align: center;
  float: right;
  text-shadow: none;
  margin: auto 20px;
  position: relative;
  opacity: 0; /* 初始透明 */
  width: 0; /* 初始宽度为0 */
}

/* 显示文字时的样式 */
.items.selected .text,
.items.hovered .text {
  opacity: 1;
  width: auto; /* 自动宽度 */
  transition: opacity 0.3s ease 0.2s ; /* 延迟显示 */
}
.movie.selected {
  background-color: #3D155F !important;
  color: #DF678C !important;
}

.music.selected {
  background-color: #FFFFFF !important;
  color: #FA2941 !important;
}

.picture.selected {
  background-color: #caf98c !important;
  color: #4831D4 !important;
}

.file.selected {
  background-color: #02A7F0 !important;
  color: white !important;
}

.share.selected {
  background-color: #E3A327 !important;
  color: #4A171E !important;
}

.upload.selected {
  background-image: linear-gradient(to right, #B88746, #FDF5A6) !important;
  color: black !important;
}

.movie.hovered {
  background-color: #3D155F !important;
  color: #DF678C !important;
}

.music.hovered {
  background-color: #FFFFFF !important;
  color: #FA2941 !important;
}

.picture.hovered {
  background-color: #caf98c !important;
  color: #4831D4 !important;
}

.file.hovered {
  background-color: #02A7F0 !important;
  color: white !important;
}

.share.hovered {
  background-color: #E3A327 !important;
  color: #4A171E !important;
}

.upload.hovered {
  background-image: linear-gradient(to right, #B88746, #FDF5A6) !important;
  color: black !important;
}

.movie.selected.hovered {
  background-color: #3D155F !important;
  color: #DF678C !important;
}

.music.selected.hovered {
  background-color: #FFFFFF !important;
  color: #FA2941 !important;
}

.picture.selected.hovered {
  background-color: #caf98c !important;
  color: #4831D4 !important;
}

#file.selected.hovered {
  background-color: #02A7F0 !important;
  color: white !important;
}

.share.selected.hovered {
  background-color: #E3A327 !important;
  color: #4A171E !important;
}

.upload.selected.hovered {
  background-image: linear-gradient(to right, #B88746, #FDF5A6) !important;
  color: black !important;
}

.ico {
  float: left;
  position: relative;
  z-index: 1;
}

#footer {
  height: 80px;
  width: 100%;
background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(12px);
  border-top: 1px solid rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  position: relative;
  z-index: 100;
  box-shadow: 0 -8px 32px rgba(0, 0, 0, 0.18);
}

#user_info {
  flex: 0 0 auto;
  cursor: pointer;
  transition: all 0.3s ease;
}

#user_info:hover {
  transform: translateY(-2px);
}

.avatar-container {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transition: all 0.3s ease;
}

#user_info:hover .avatar {
  border-color: var(--maincolor);
  transform: scale(1.05);
  box-shadow: 0 6px 20px rgba(52, 152, 219, 0.3);
}

.user-details {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

#username_display {
  font-size: 1.1rem;
  font-weight: 600;
  color: #2c3e50;
  white-space: nowrap;
}

.user-status {
  font-size: 0.85rem;
  color: #27ae60;
  background: rgba(39, 174, 96, 0.1);
  padding: 2px 8px;
  border-radius: 10px;
  width: fit-content;
}

/* 中间：搜索区域 */
#search_container {
  flex: 0 0 50%;
  max-width: 600px;
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
}

#search_bar {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.search-wrapper {
  display: flex;
  align-items: stretch; /* 改为stretch让子元素等高 */
  width: 100%;
  height: 50px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 30px;
  padding: 0;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  border: 2px solid transparent;
  overflow: hidden; /* 防止内容溢出 */
}

.search-wrapper:focus-within {
  background: rgba(255, 255, 255, 0.8);
  border-color: var(--maincolor);
  box-shadow: 0 6px 25px rgba(52, 152, 219, 0.2);
  transform: translateY(-2px);
}

#global_search {
  flex: 1;
  min-width: 0; /* 防止flex item溢出 */
  border: none;
  background: transparent;
  font-size: 1rem;
  color: #2c3e50;
  outline: none;
  padding: 0 20px;
  height: 100%;
  line-height: 46px; /* 与高度对齐 */
  border-radius: 30px 0 0 30px; /* 只设置左侧圆角 */
}

#global_search::placeholder {
  color: rgba(44, 62, 80, 0.5);
  font-size: 1rem;
}

.search-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 100%;
  min-width: 100px; /* 设置最小宽度 */
  padding: 0 25px;
  border: none;
  background: linear-gradient(135deg, var(--maincolor), #2a6cb3);
  color: white;
  font-size: 1rem;
  font-weight: 600;
  border-radius: 0 25px 25px 0; /* 只设置右侧圆角 */
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap; /* 防止文字换行 */
}

.search-btn:hover {
  background: linear-gradient(135deg, #2a6cb3, var(--maincolor));
  box-shadow: 0 4px 15px rgba(52, 152, 219, 0.3);
}

.search-btn:active {
  transform: translateY(1px);
}

.search-btn img {
  width: 18px;
  height: 18px;
filter: brightness(0) invert(1);
  transition: transform 0.3s ease;
}

.search-btn:hover img {
  transform: scale(1.1);
}

.search-text {
  display: inline-block;
  font-weight: 600;
}

.search-hints {
  position: absolute;
  bottom: -25px;
  left: 0;
  right: 0;
  text-align: center;
  font-size: 0.8rem;
  color: rgba(44, 62, 80, 0.7);
  opacity: 0;
  transform: translateY(10px);
  transition: all 0.3s ease;
  pointer-events: none;
}

.search-wrapper:focus-within ~ .search-hints {
  opacity: 1;
  transform: translateY(0);
}

/* 如果希望保持毛玻璃效果一致 */
.search-wrapper {
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  background: rgba(255, 255, 255, 0.4);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.search-wrapper:focus-within {
  background: rgba(255, 255, 255, 0.6);
  border-color: rgba(64, 135, 218, 0.5);
  box-shadow: 0 6px 25px rgba(64, 135, 218, 0.15);
}

/* 确保输入框和按钮高度完全对齐 */
#global_search, .search-btn {
  box-sizing: border-box;
}

/* 添加输入框聚焦时的内部效果 */
#global_search:focus {
  background: rgba(255, 255, 255, 0.2);
}

  /* 顶部搜索面板样式 */
  /* 顶部搜索面板样式 */
  .top-search-panel {
    position: fixed;
    top: -100px;
    left: 0;
    right: 0;
    background: rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(20px);
    padding: 15px 20px;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
    z-index: 1000;
    transition: top 0.3s ease;
    display: block !important; /* 确保显示 */
  }
  
  .top-search-panel.active {
    top: 0;
  }
  
  .search-panel-content {
    display: flex;
    align-items: center;
    gap: 15px;
    max-width: 600px;
    margin: 0 auto;
  }
  
  #search_bar {
    flex: 1;
  }
  
  .search-wrapper {
    position: relative;
    display: flex;
    align-items: center;
    background: rgba(255, 255, 255, 0.9);
    border-radius: 25px;
    border: 1px solid #e0e0e0;
    overflow: hidden;
  }
  
  #global_search {
    flex: 1;
    border: none;
    outline: none;
    padding: 12px 20px;
    font-size: 16px;
    background: transparent;
  }
  
  .clear-btn {
    background: none;
    border: none;
    padding: 0 10px;
    cursor: pointer;
    font-size: 20px;
    color: #999;
  }
  
  .search-btn {
    background: linear-gradient(135deg, var(--maincolor), #2a6cb3);
    border: none;
    padding: 12px 20px;
    color: white;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 8px;
    transition: all 0.3s ease;
  }
  
  .search-btn:hover:not(:disabled) {
    opacity: 0.9;
  }
  
  .search-btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }
  
  .close-search-panel {
    background: none;
    border: none;
    font-size: 24px;
    color: #999;
    cursor: pointer;
    width: 40px;
    height: 40px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all 0.3s ease;
  }
  
  .close-search-panel:hover {
    background: rgba(0, 0, 0, 0.1);
    color: #666;
  }


/* 右侧：控制区域 */
#footer_controls {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 20px;
}

.control-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 15px;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
}

.control-item:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-2px);
}

.control-item:active {
  transform: translateY(0);
}

.control-icon {
  position: relative;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 50%;
  transition: all 0.3s ease;
}

.control-item:hover .control-icon {
background: rgba(255, 255, 255, 0.3);
  transform: rotate(15deg);
}

.control-icon img {
  width: 20px;
  height: 20px;
  filter: brightness(0.7);
}

@keyframes pulse {
  0% { transform: scale(1); }
  50% { transform: scale(1.1); }
  100% { transform: scale(1); }
}

.control-text {
  font-size: 1rem;
  font-weight: 800;
  color: #2a6cb3;
}



#user_info img {
  width: 50px;
  height: 50px;
  background-color: #ffffff;
  border-radius: 50%;
  margin-right: 15px;
  cursor: pointer;
  object-fit: cover;
  border: 2px solid rgba(255, 255, 255, 0.5);
  transition: var(--transition);
}

#user_info img:hover {
  transform: scale(1.05);
  border-color: var(--maincolor);
}

#user_info span {
  color: rgb(0, 0, 0);
  font-size: 1.2rem;
  font-weight: 600;
  white-space: nowrap;
}



#user_setting {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 25%;
  min-width: 120px;
  cursor: pointer;
  transition: var(--transition);
  padding: 10px 15px;
  border-radius: 25px;
}

#user_setting:hover {
  background: rgba(255, 255, 255, 0.2);
  transform: translateY(-2px);
}

#user_setting img {
  width: 28px;
  height: 28px;
  transition: var(--transition);
}

#user_setting:hover img {
  transform: rotate(90deg);
}

#user_setting span {
  font-size: 1.1rem;
  color: #222;
  font-weight: 600;
  margin-left: 10px;
}

/* 搜索按钮点击效果 */
#search_bar button[type="submit"]:active {
  transform: translateY(0);
  opacity: 0.9;
}

#user_setting {
  width: 20%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: right;
  float: right;
  margin-right: 5%;
}

#user_setting img {
  cursor: pointer;
  width: 3vw;
  height: 3vw;

}

#user_setting img:hover {
  transition: var(--transition);
  transform: rotateZ(-30deg);
}

#user_setting span {
  font-size: 1.5vw;
  color: #222;
  font-weight: 600;
  margin-left: 0.5vw;
}

.settings-panel {
  position: fixed;
  top: 0;
  right: -400px;
  width: 380px;
  height: 100%;
  overflow-y: auto;
  scrollbar-width: none;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(15px);
  z-index: 1000;
  transition: var(--transition);
  padding: 30px 25px;
  box-shadow: -5px 0 35px rgba(0, 0, 0, 0.25);
  border-left: 1px solid rgba(255, 255, 255, 0.2);
}

/* 滚动条隐藏 */
.settings-panel::-webkit-scrollbar {
  width: 0;
}

.settings-panel.active {
  right: 0;
}
.settings-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
  padding-bottom: 15px;
  border-bottom: 1px solid #e0e0e0;
}

.settings-header h2 {
  color: #2c3e50;
  font-size: 24px;
  font-weight: 600;
  margin: 0;
}

#close-settings {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #e74c3c;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: all 0.2s ease;
}

#close-settings:hover {
  color: #fff;
  background-color: #e74c3c;
  transform: rotate(90deg);
}
/* 拖动删除区域样式 */
.drag-delete.drag-active {
  background: rgba(231, 76, 60, 0.1);
  border: 1px dashed #e74c3c;
}

.drag-delete.drag-over {
  background: rgba(231, 76, 60, 0.2);
  border: 2px solid #e74c3c;
  transform: scale(1.1);
}

.drag-delete .drag-hint {
  color: #e74c3c;
  font-weight: bold;
  animation: pulse 1s infinite;
}

.drag-delete.drag-active .drag-hint {
  display: block;
}

@keyframes pulse {
  0% { opacity: 0.7; }
  50% { opacity: 1; }
  100% { opacity: 0.7; }
}

.control-item.drag-delete {
  position: relative;
  transition: all 0.3s ease;
}

.control-item.drag-delete.drag-over {
  background: rgba(220, 53, 69, 0.2) !important;
  border: 2px dashed #dc3545;
  transform: scale(1.1);
}

.control-item.drag-delete.drag-over .control-icon {
  background: rgba(220, 53, 69, 0.3);
}

.control-item.drag-delete.drag-over .control-icon img {
  filter: brightness(0) invert(1);
}

.drag-hint {
  position: absolute;
  top: -25px;
  left: 50%;
  transform: translateX(-50%);
  background: #dc3545;
  color: white;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 0.8rem;
  white-space: nowrap;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateX(-50%) translateY(-10px); }
  to { opacity: 1; transform: translateX(-50%) translateY(0); }
}

/* 删除图标样式 */
.control-item.drag-delete .control-icon img {
  width: 20px;
  height: 20px;
  filter: brightness(0.7);
  transition: all 0.3s ease;
}

.control-item.drag-delete:hover .control-icon img {
  filter: brightness(0) invert(0.3) sepia(1) saturate(5) hue-rotate(320deg);
}

.control-item.drag-delete.drag-over .control-text {
  color: #dc3545;
  font-weight: bold;
}
/* 头像部分 */
#user-avatar {
  width: 90px;
  height: 90px;
  border-radius: 50%;
  margin: 0 auto 25px;
  background: linear-gradient(135deg, #3498db, #2ecc71);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 600;
  font-size: 16px;
border: 4px solid rgba(255, 255, 255, 0.8);
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
}

/* 设置部分样式 */
.settings-section {
  margin-bottom: 30px;
  width: 100%;
}

.settings-section h3 {
  margin-bottom: 18px;
  color: #3498db;
  font-size: 18px;
  font-weight: 600;
  text-align: left;
  padding-bottom: 8px;
  border-bottom: 1px solid #eee;
}

/* 表单组居中样式 */
.settings-panel .form-group {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  margin-bottom: 20px;
  width: 100%;
}

.settings-panel .form-group label {
  display: block;
  font-weight: 600;
  color: #555;
  margin-bottom: 8px;
  font-size: 14px;
  text-align: left;
  width: 100%;
}

.settings-panel .form-group input[type="text"],
.settings-panel .form-group input[type="email"],
.settings-panel .form-group select {
  width: 100%;
  height: 42px;
  padding: 0 15px;
  border-radius: 8px;
  border: 1px solid #ddd;
  font-size: 15px;
  color: #333;
  outline: none;
  background: rgba(255, 255, 255, 0.9);
  transition: all 0.3s ease;
}

.settings-panel .form-group input:focus,
.settings-panel .form-group select:focus {
  border-color: #3498db;
  box-shadow: 0 0 0 3px rgba(52, 152, 219, 0.1);
  background: white;
}

.settings-panel .form-group input:disabled,
.settings-panel .form-group select:disabled {
  background: #f5f5f5;
  color: #888;
  cursor: not-allowed;
}

/* 选择框样式 */
.settings-panel .form-group select {
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' fill='%23333' viewBox='0 0 16 16'%3E%3Cpath d='M7.247 11.14L2.451 5.658C1.885 5.013 2.345 4 3.204 4h9.592a1 1 0 0 1 .753 1.659l-4.796 5.48a1 1 0 0 1-1.506 0z'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 15px center;
  padding-right: 40px;
}

/* 提交按钮 */
#submit-btn {
  display: block;
  width: 100%;
  height: 48px;
  border-radius: 8px;
  border: none;
  background: linear-gradient(135deg, #3498db, #2ecc71);
  color: white;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  margin-top: 20px;
  box-shadow: 0 4px 15px rgba(52, 152, 219, 0.2);
}

#submit-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(52, 152, 219, 0.3);
}

/* 搜索框样式增强 */
#global_search {
  flex: 1;
  min-width: 0;
  border: none;
  background: transparent;
  padding: 0 20px;
  font-size: 1rem;
  color: #2c3e50;
  outline: none;
height: 100%;
}

#global_search::placeholder {
  color: #7f8c8d;
  font-size: 0.95rem;
}

.search-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--maincolor);
  border: none;
  padding: 0 25px;
  cursor: pointer;
  transition: all 0.3s ease;
  height: 100%;
  min-width: 100px;
}

.search-btn:hover:not(:disabled) {
  background: #2980b9;
  transform: scale(1.02);
}

.search-btn:disabled {
  background: #bdc3c7;
  cursor: not-allowed;
  opacity: 0.7;
}

.search-btn img {
  width: 20px;
  height: 20px;
  margin-right: 8px;
}

.search-text {
  color: white;
  font-weight: 600;
  font-size: 0.95rem;
}

.clear-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent !important;
  border: none !important;
  padding: 0 15px;
  cursor: pointer;
  font-size: 1.5rem;
  transition: all 0.3s ease;
  height: 100%;
  color: #7f8c8d;
  border-radius: 0;
  margin: 0;
  outline: none;
  box-shadow: none !important;
}

.clear-btn:hover {
  color: #e74c3c;
  transform: scale(1.1);
background: transparent !important;
  border: none !important;
  box-shadow: none !important;
}

.clear-btn:active {
  background: transparent !important;
  border: none !important;
}

.clear-btn:focus {
  background: transparent !important;
  border: none !important;
  outline: none;
  box-shadow: none !important;
}

.clear-btn-container {
  background: transparent !important;
  border: none !important;
  margin: 0 !important;
  padding: 0 !important;
}


/* 搜索结果统计 - 调整位置 */
.search-stats {
  position: absolute;
  top: -40px; /* 改为负值，向上移动 */
  left: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  padding: 10px 20px;
  border-radius: 10px 10px 0 0; /* 圆角调整 */
  box-shadow: 0 -4px 15px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 0.9rem;
  color: #2c3e50;
  z-index: 999;
}

.stats-text {
  font-weight: 500;
}

.category-stats {
  margin-left: 10px;
  font-size: 0.85rem;
  color: rgba(44, 62, 80, 0.7);
}

.category-item {
  margin-right: 10px;
}

.category-item:last-child {
  margin-right: 0;
}

.clear-search-btn {
  background: rgba(231, 76, 60, 0.1);
  color: #e74c3c;
  border: none;
  padding: 4px 12px;
  border-radius: 15px;
  font-size: 0.8rem;
  cursor: pointer;
  transition: all 0.2s ease;
}

.clear-search-btn:hover {
  background: #e74c3c;
  color: white;
}

/* 搜索筛选面板 - 调整位置和样式 */
.search-filter-panel {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  padding: 20px;
  z-index: 1001;
  transform: translateY(-100%);
  transition: all 0.3s ease;
}

.search-filter-panel.active {
  transform: translateY(0);
}

.filter-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.filter-header h3 {
  margin: 0;
  font-size: 1.2rem;
  color: #2c3e50;
}

.filter-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-header button {
  background: rgba(231, 76, 60, 0.1);
  color: #e74c3c;
  border: none;
  padding: 6px 15px;
  border-radius: 15px;
  cursor: pointer;
  transition: all 0.2s ease;
  font-size: 0.9rem;
  font-weight: 500;
}

.filter-header button:hover {
  background: #e74c3c;
  color: white;
}

.close-filter-btn {
  background: transparent !important;
  border: none !important;
  border-radius: 0 !important;
  width: 40px;
  height: 40px;
  padding: 0 !important;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: opacity 0.2s ease;
}

.close-filter-btn img {
  width: 40px;
  height: 40px;
  object-fit: contain;
}

.close-filter-btn:hover {
  background: transparent !important;
  color: transparent !important;
  opacity: 0.7;
}

.filter-options {
  display: flex;
  gap: 20px;
  align-items: center;
  flex-wrap: wrap;
}

.filter-group {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-group label {
  font-size: 0.9rem;
  color: #2c3e50;
  font-weight: 500;
  white-space: nowrap;
}

.filter-group select {
  padding: 6px 12px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  background: white;
  font-size: 0.9rem;
  color: #2c3e50;
  min-width: 120px;
}

.apply-filter-btn {
  background: var(--maincolor);
  color: white;
  border: none;
  padding: 8px 20px;
  border-radius: 20px;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}

.apply-filter-btn:hover {
  background: #2a6cb3;
  transform: translateY(-1px);
}

/* 遮罩层样式 */
.overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  z-index: 999;
  cursor: pointer;
  transition: opacity 0.3s ease;
}

/* 确保设置面板和用户信息面板在遮罩层之上 */
.settings-panel,
.user-info-panel {
  z-index: 1000;
}

</style>