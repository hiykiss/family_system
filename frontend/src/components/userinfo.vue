<template>
    <div class="user-info-panel" :class="{ active: show }">
        <div class="user-info-header">
            <h2>用户信息</h2>
            <button id="close-user-info" @click="closeUserInfoPanel">■</button>
        </div>
        <div class="user-avatar">
            <img src="/source/user_ico.svg" alt="用户头像">
        </div>
        <div class="user-info-section">
            <h3>基本信息</h3>
            <div class="form-group">
                <label>用户名</label>
                <input type="text" :value="name" disabled>
            </div>
            <div class="form-group">
                <label>上次登录时间</label>
                <input type="text" :value="getlastLoginTime()" disabled>
            </div>
        </div>
        <div class="user-info-section">
            <h3>存储信息</h3>
            <div class="form-group">
                <label>总空间</label>
                <input type="text" :value="getAllSpace()" disabled>
            </div>
            <div class="form-group">
                <label>已使用</label>
                <input type="text" @click="showSpaceUsage" :value="getUsedSpace()" readonly class="clickable-space">
            </div>
        </div>
         <!-- 退出登录按钮 -->
        <div class="logout-section">
            <button class="logout-button" @click="handleLogout">
                退出登录
            </button>
        </div>
        
        
        <!-- 空间使用详情面板 -->
        <div class="space-usage-panel" v-if="showSpaceUsageDetail">
            <div class="space-usage-header">
                <h3>空间使用详情</h3>
                <button class="close-space-usage" @click="hideSpaceUsage">×</button>
            </div>
            <div class="space-visualization">
                <div class="circle-chart">
                    <div class="chart-container">
                        <svg width="200" height="200" viewBox="0 0 200 200">
                            <!-- 背景圆 -->
                            <circle cx="100" cy="100" r="80" fill="none" stroke="#f0f0f0" stroke-width="16"/>
                            <!-- 使用比例圆环 -->
                            <circle cx="100" cy="100" r="80" fill="none" stroke="#3498db" stroke-width="16" 
                                    stroke-dasharray="502.4" :stroke-dashoffset="502.4 - (502.4 * usedPercentage / 100)"/>
                            <!-- 中心文字 -->
                            <text x="100" y="95" text-anchor="middle" font-size="20" font-weight="bold" fill="#3498db">{{ usedPercentage }}%</text>
                            <text x="100" y="115" text-anchor="middle" font-size="12" fill="#666">已使用</text>
                        </svg>
                    </div>
                </div>
                <div class="space-breakdown">
                    <h4>资源类型分布</h4>
                    <div class="resource-list">
                        <div class="resource-item" v-for="resource in resourceUsage" :key="resource.type">
                            <div class="resource-color" :style="{backgroundColor: resource.color}"></div>
                            <span class="resource-type">{{ resource.type }}</span>
                            <span class="resource-size">{{ resource.size }}</span>
                            <span class="resource-percentage">{{ resource.percentage }}%</span>
                        </div>
                    </div>
                </div>
            </div>
            <div class="space-summary">
                <div class="summary-item">
                    <span class="summary-label">剩余空间:</span>
                    <span class="summary-value">{{ getRemainingSpace() }}</span>
                </div>
                <div class="summary-item">
                    <span class="summary-label">使用率:</span>
                    <span class="summary-value">{{ usedPercentage }}%</span>
                </div>
            </div>
        </div>
    </div>

</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'

export default {
    name: 'UserInfo',
    props: {
        name: {
            type: String,
            default: 'admin'
        },
        show: {
            type: Boolean,
            default: false
        },
    },
    data() {
        return {
            showSpaceUsageDetail: false,
            usedPercentage: 60,
            resourceUsage: [
                { type: '音乐', size: '300GB', percentage: 25, color: '#e74c3c' },
                { type: '图片', size: '250GB', percentage: 21, color: '#f39c12' },
                { type: '视频', size: '400GB', percentage: 33, color: '#9b59b6' },
                { type: '文档', size: '150GB', percentage: 13, color: '#2ecc71' },
                { type: '其他', size: '100GB', percentage: 8, color: '#95a5a6' }
            ]
        }
    },
    methods: {
        closeUserInfoPanel() {
            this.$emit('close-panel');
        },
        getlastLoginTime() {
            const registerTime = new Date('2023-01-02');
            return registerTime.toLocaleDateString();
        },
        getAllSpace() {
            return '1TB';
        },
        getUsedSpace() {
            return '1.2TB (60%)';
        },
        getRemainingSpace() {
            return '800GB';
        },
        showSpaceUsage() {
            this.showSpaceUsageDetail = true;
        },
        hideSpaceUsage() {
            this.showSpaceUsageDetail = false;
        },

           async handleLogout() {
            try {
                // 确认退出登录
                await ElMessageBox.confirm(
                    '确定要退出登录吗？',
                    '退出登录',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning',
                    }
                )
                
                // 调用store的logout action
                this.$store.dispatch('logout')
                
                // 关闭用户信息面板
                this.closeUserInfoPanel()
                
                // 显示退出成功消息
                ElMessage.success('退出登录成功')
                
                // 跳转到登录页面
                this.$router.push('/login')
                
            } catch (error) {
                // 用户取消了操作
                if (error !== 'cancel') {
                    console.error('退出登录失败:', error)
                    ElMessage.error('退出登录失败，请重试')
                }
    }
}

}
}
</script>


<style scoped>
.user-info-panel {
    position: fixed;
    text-align: center;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    width: 400px;
    background-color: white;
    border-radius: 8px;
    box-shadow: 0 5px 15px rgba(0, 0, 0, 0.2);
    padding: 20px;
    z-index: 1001;
    display: none;
}

.user-info-panel.active {
    display: block;
}

.user-info-panel .form-group {
    display: flex;
    flex-direction: column;
    align-items: center;
    margin-bottom: 15px;
    width: 100%;
 
}

.user-info-panel .form-group label {
    display: block;
    text-align: center;
    /* label文字居中 */
    margin-bottom: 5px;
    font-weight: 600;
    color: #333;
    width: 100%;
}

.user-info-panel .form-group input[type="text"] {
    width: 80%;
    /* 设置固定宽度 */
    margin: 0 auto;
    /* 水平居中 */
    height: 35px;
    padding: 0 10px;
    border-radius: 5px;
    border: 1px solid #ccc;
    font-size: 16px;
    color: #333;
    text-align: center;
    /* 输入框文字居中 */
    display: block;
    /* 确保是块级元素 */
}

.user-info-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    padding-bottom: 10px;
    border-bottom: 1px solid #eee;
}

.user-info-header h2 {
    margin: 0;
    color: #3498db;
}

#close-user-info {
    background: none;
    border: none;
    font-size: 20px;
    cursor: pointer;
    color: #777;
}

#close-user-info:hover {
    color: #e74c3c;
}

.user-avatar {
    width: 80px;
    height: 80px;
    border-radius: 50%;
    margin: 0 auto 20px;
    overflow: hidden;
    border: 2px solid #3498db;
}

.user-avatar img {
    width: 100%;
    height: 100%;
    object-fit: cover;
}

/* 只针对可点击的空间使用输入框 */
.clickable-space {
    cursor: pointer;
    transition: all 0.2s ease;
}

.clickable-space:hover {
    background-color: #f0f8ff;
    border-color: #3498db;
    box-shadow: 0 0 5px rgba(8, 139, 226, 0.3);
}

.clickable-space:active {
    transform: scale(0.98);
}
.user-info-section {
    margin-bottom: 20px;
}

.user-info-section h3 {
    margin-top: 0;
    margin-bottom: 15px;
    color: #3498db;
}
/* 退出登录按钮样式 */
.logout-section {
    margin-top: 30px;
    padding-top: 20px;
    border-top: 1px solid #eee;
}

.logout-button {
    width: 80%;
    height: 40px;
    background-color: #e74c3c;
    color: white;
    border: none;
    border-radius: 5px;
    font-size: 16px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.3s ease;
    display: block;
    margin: 0 auto;
}

.logout-button:hover {
    background-color: #c0392b;
    transform: translateY(-2px);
    box-shadow: 0 4px 8px rgba(231, 76, 60, 0.3);
}

.logout-button:active {
    transform: translateY(0);
    box-shadow: 0 2px 4px rgba(231, 76, 60, 0.3);
}

/* 空间使用详情面板样式 */
.space-usage-panel {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: white;
    border-radius: 8px;
    padding: 20px;
    z-index: 1002;
    display: flex;
    flex-direction: column;
}

.space-usage-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
    padding-bottom: 10px;
    border-bottom: 1px solid #eee;
}

.space-usage-header h3 {
    margin: 0;
    color: #3498db;
}

.close-space-usage {
    background: none;
    border: none;
    font-size: 24px;
    cursor: pointer;
    color: #777;
    width: 30px;
    height: 30px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.close-space-usage:hover {
    color: #e74c3c;
    background-color: #f5f5f5;
    border-radius: 50%;
}

.space-visualization {
    display: flex;
    gap: 20px;
    margin-bottom: 20px;
    flex: 1;
}

.circle-chart {
    flex: 1;
    display: flex;
    justify-content: center;
    align-items: center;
}

.chart-container {
    position: relative;
}

.space-breakdown {
    flex: 1;
}

.space-breakdown h4 {
    margin: 0 0 15px 0;
    color: #333;
    text-align: left;
}

.resource-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.resource-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 5px 0;
}

.resource-color {
    width: 12px;
    height: 12px;
    border-radius: 2px;
}

.resource-type {
    flex: 1;
    text-align: left;
    font-size: 14px;
    color: #333;
}

.resource-size {
    font-size: 12px;
    color: #666;
    min-width: 50px;
    text-align: right;
}

.resource-percentage {
    font-size: 12px;
    color: #666;
    min-width: 30px;
    text-align: right;
}

.space-summary {
    display: flex;
    justify-content: space-around;
    padding: 15px;
    background-color: #f8f9fa;
    border-radius: 5px;
    margin-top: auto;
}

.summary-item {
    display: flex;
    flex-direction: column;
    align-items: center;
}

.summary-label {
    font-size: 12px;
    color: #666;
    margin-bottom: 5px;
}

.summary-value {
    font-size: 16px;
    font-weight: bold;
    color: #3498db;
}

/* 响应式设计 */
@media (max-width: 480px) {
    .space-visualization {
        flex-direction: column;
    }
    
    .circle-chart {
        margin-bottom: 20px;
    }
}
</style>