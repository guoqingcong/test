<template>
  <div class="level-center-container" v-loading="loading">
    <div class="main-content" v-if="levelInfo.currentLevel !== undefined">
      
      <div class="level-hero-card">
        <div class="hero-inner">
          <div class="level-meta">
            <p class="sub-title">MY MUSIC LEVEL</p>
            <div class="level-main">
              <span class="lv-label">Lv.</span>
              <span class="lv-num">{{ levelInfo.currentLevel }}</span>
            </div>
            <div class="identity-tag">
              <el-icon class="tag-icon"><Medal /></el-icon>
              {{ levelInfo.levelName || '资深乐迷' }}
            </div>
          </div>
          
          <div class="hero-decoration">
            <div class="circle-ring"></div>
            <el-icon class="big-icon"><Trophy /></el-icon>
          </div>
        </div>
      </div>

      <div class="glass-section progress-box">
        <div class="section-hd">
          <span class="title-text">等级进度详情</span>
          <el-tooltip content="听歌量计算标准：每日听歌需超过30秒" placement="top">
            <el-icon class="info-icon"><QuestionFilled /></el-icon>
          </el-tooltip>
        </div>

        <div class="stats-row">
          <div class="stat-card">
            <span class="stat-label">当前听歌数</span>
            <span class="stat-value">{{ levelInfo.currentListenCount }}<small>首</small></span>
          </div>
          <div class="vertical-line"></div>
          <div class="stat-card">
            <span class="stat-label">下一级所需</span>
            <span class="stat-value">{{ levelInfo.nextLevelThreshold || 'Max' }}<small>首</small></span>
          </div>
        </div>

        <div class="progress-wrap">
          <el-progress 
            :percentage="levelInfo.progressPercentage" 
            :stroke-width="14" 
            :color="customColors"
            :show-text="false"
            striped
            striped-flow
          />
          <div class="progress-footer">
            <span class="current-lv">Lv.{{ levelInfo.currentLevel }}</span>
            <div class="needed-text" v-if="levelInfo.songsNeeded > 0">
              还差 <span class="num">{{ levelInfo.songsNeeded }}</span> 首升级
            </div>
            <span class="next-lv">Lv.{{ levelInfo.nextLevel || 'Max' }}</span>
          </div>
        </div>
      </div>

      <div class="glass-section rights-box">
        <div class="section-hd">
          <span class="title-text">等级特权</span>
        </div>
        <div class="rights-grid">
          <div 
            v-for="(item, index) in mockRights" 
            :key="index" 
            class="right-item"
            :class="{ locked: index + 1 > levelInfo.currentLevel / 2 }"
          >
            <div class="icon-wrap">
              <el-icon><component :is="item.icon" /></el-icon>
            </div>
            <span class="r-name">{{ item.name }}</span>
          </div>
        </div>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getUserLevelApi } from '@/api/modules/client'
import { 
  Medal, Trophy, QuestionFilled, Microphone, 
  Cloudy, ChatLineRound, VideoCamera, Star, User 
} from '@element-plus/icons-vue'

const route = useRoute()
const loading = ref(true)
const levelInfo = ref({})

// 进度条颜色渐变
const customColors = [
  { color: '#f56c6c', percentage: 20 },
  { color: '#e6a23c', percentage: 40 },
  { color: '#ffd700', percentage: 100 }
]

// 模拟特权列表
const mockRights = [
  { name: '专属标识', icon: 'Medal' },
  { name: '音乐云盘', icon: 'Cloudy' },
  { name: '动态特权', icon: 'ChatLineRound' },
  { name: '直播礼物', icon: 'Star' },
  { name: '黑胶体验', icon: 'VideoCamera' },
  { name: '个性装扮', icon: 'User' }
]

onMounted(async () => {
  const userId = route.params.id
  try {
    const res = await getUserLevelApi(userId)
    if (res.code === 200) {
      levelInfo.value = res.data
    }
  } catch (error) {
    console.error('获取等级数据失败', error)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped lang="scss">
.level-center-container {
  padding: 40px 20px;
  background-color: #fcfcfc;
  min-height: calc(100vh - 140px);
  display: flex;
  justify-content: center;
}

.main-content {
  width: 100%;
  max-width: 680px;
}

/* --- 1. Hero Card 样式优化 --- */
.level-hero-card {
  position: relative;
  height: 200px;
  background: linear-gradient(135deg, #1c1c1c 0%, #3a3a3a 100%);
  border-radius: 20px;
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.2);
  margin-bottom: 25px;
  color: #fff;
  overflow: hidden;

  .hero-inner {
    padding: 30px 40px;
    height: 100%;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .sub-title { font-size: 11px; letter-spacing: 2px; color: rgba(255, 255, 255, 0.4); margin: 0; }
  
  .level-main {
    margin: 8px 0;
    .lv-label { font-size: 32px; font-weight: 800; color: #ffd700; font-style: italic; }
    .lv-num { font-size: 68px; font-weight: 900; color: #ffd700; margin-left: 5px; font-family: 'Arial Black', sans-serif; }
  }

  .identity-tag {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    background: linear-gradient(90deg, rgba(255, 215, 0, 0.2), transparent);
    border-left: 3px solid #ffd700;
    padding: 4px 12px;
    font-size: 13px;
    color: #ffd700;
    border-radius: 0 4px 4px 0;
  }

  .hero-decoration {
    position: relative;
    .big-icon { font-size: 120px; color: rgba(255, 215, 0, 0.05); }
    .circle-ring {
      position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
      width: 140px; height: 140px;
      border: 1px solid rgba(255, 215, 0, 0.1);
      border-radius: 50%;
    }
  }
}

/* --- 通用面板样式 --- */
.glass-section {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 16px;
  padding: 30px;
  margin-bottom: 20px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.02);

  .section-hd {
    display: flex; align-items: center; gap: 8px; margin-bottom: 25px;
    .title-text { font-size: 16px; font-weight: 600; color: #333; }
    .info-icon { color: #ccc; cursor: help; font-size: 14px; }
  }
}

/* --- 2. 进度条样式优化 --- */
.stats-row {
  display: flex; align-items: center; justify-content: center;
  margin-bottom: 30px;
  .stat-card {
    flex: 1; text-align: center;
    .stat-label { display: block; font-size: 13px; color: #999; margin-bottom: 8px; }
    .stat-value { font-size: 24px; font-weight: 700; color: #333; small { font-size: 12px; color: #999; margin-left: 3px; } }
  }
  .vertical-line { width: 1px; height: 40px; background: #f0f0f0; }
}

.progress-wrap {
  .progress-footer {
    display: flex; justify-content: space-between; align-items: center;
    margin-top: 12px; font-size: 12px; color: #999;
    .needed-text {
      background: #fdf2f2; color: #f56c6c; padding: 2px 12px; border-radius: 12px;
      .num { font-weight: bold; }
    }
  }
}

/* --- 3. 特权网格样式 --- */
.rights-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px;
  .right-item {
    display: flex; flex-direction: column; align-items: center; gap: 10px;
    padding: 15px; border-radius: 12px; background: #fafafa;
    transition: all 0.3s ease;

    .icon-wrap {
      width: 48px; height: 48px; border-radius: 50%;
      background: #fff; border: 1px solid #eee;
      display: flex; align-items: center; justify-content: center;
      .el-icon { font-size: 22px; color: #f56c6c; }
    }
    .r-name { font-size: 13px; color: #666; }

    &.locked {
      opacity: 0.5; filter: grayscale(1);
      background: #f5f5f5;
      .icon-wrap { border-style: dashed; }
    }
    &:not(.locked):hover {
      background: #fdf2f2; transform: translateY(-4px);
    }
  }
}
</style>