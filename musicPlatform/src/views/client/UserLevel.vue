<template>
  <div class="level-center-container" v-loading="loading">
    <div class="main-content" v-if="levelInfo.currentLevel !== undefined">
      
      <div class="level-hero-card">
        <div class="hero-inner">
          <div class="level-meta">
            <p class="sub-title">LEVEL IDENTITY</p>
            <div class="level-main">
              <span class="lv-label">Lv.</span>
              <span class="lv-num">{{ levelInfo.currentLevel }}</span>
            </div>
            <div class="identity-tag">
              <el-icon class="tag-icon"><Medal /></el-icon>
              <span class="tag-text">{{ levelInfo.levelName || '乐坛新人' }}</span>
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
          <el-tooltip content="听歌量计算标准：同一首歌1分钟只计算一次" placement="top">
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

      <!-- <div class="glass-section rights-box">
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
      </div> -->

    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getUserLevelApi } from '@/api/modules/client'
import { 
  Medal, Trophy, QuestionFilled, Microphone, 
  Cloudy, ChatLineRound, VideoCamera, Star, 
  User, ChatDotSquare, Upload, InfoFilled 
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

// 特权列表（融合两个版本的特权项）
const mockRights = [
  { name: '专属标识', icon: 'Medal' },
  { name: '音乐云盘', icon: 'Cloudy' },
  { name: '评论表情', icon: 'ChatDotSquare' },
  { name: '直播特权', icon: 'VideoCamera' },
  { name: '黑胶体验', icon: 'Star' },
  { name: '音乐上传', icon: 'Upload' }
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

/* --- 修正后的 Hero Card 样式 --- */
.level-hero-card {
  position: relative;
  /* 关键修改：从 height 改为 min-height，确保内容撑开而不缩水 */
  min-height: 220px; 
  background: linear-gradient(135deg, #1c1c1c 0%, #3a3a3a 100%);
  border-radius: 20px;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.25);
  margin-bottom: 30px;
  color: #fff;
  overflow: hidden;
  box-sizing: border-box;

  .hero-inner {
    padding: 40px 45px; /* 增加内边距 */
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .level-meta {
    flex: 1;
    z-index: 2;

    .sub-title { 
      font-size: 12px; 
      letter-spacing: 3px; 
      color: rgba(255, 255, 255, 0.3); 
      margin-bottom: 5px; 
      font-family: 'Arial', sans-serif;
    }
    
    .level-main {
      line-height: 1; /* 消除数字上下多余行高 */
      margin-bottom: 15px;
      .lv-label { font-size: 36px; font-weight: 800; color: #ffd700; font-style: italic; }
      .lv-num { font-size: 82px; font-weight: 900; color: #ffd700; margin-left: 8px; font-family: 'Arial Black', sans-serif; }
    }

    .identity-tag {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: linear-gradient(90deg, rgba(255, 215, 0, 0.25), transparent);
      border-left: 4px solid #ffd700;
      padding: 6px 16px;
      font-size: 14px;
      font-weight: 500;
      color: #ffd700;
      border-radius: 0 4px 4px 0;
    }
  }

  /* 装饰背景优化 */
  .hero-decoration {
    position: relative;
    user-select: none;
    .big-icon { font-size: 140px; color: rgba(255, 215, 0, 0.04); }
    .circle-ring {
      position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
      width: 160px; height: 160px;
      border: 1px solid rgba(255, 215, 0, 0.08);
      border-radius: 50%;
    }
  }
}

/* --- 其他面板保持美化 --- */
.glass-section {
  background: #fff;
  border-radius: 16px;
  padding: 30px;
  margin-bottom: 20px;
  border: 1px solid #f0f0f0;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.02);

  .section-hd {
    display: flex; align-items: center; gap: 8px; margin-bottom: 25px;
    .title-text { font-size: 16px; font-weight: 600; color: #333; }
    .info-icon { color: #ccc; cursor: help; font-size: 14px; }
  }
}

.stats-row {
  display: flex; align-items: center; margin-bottom: 30px;
  .stat-card {
    flex: 1; text-align: center;
    .stat-label { display: block; font-size: 13px; color: #999; margin-bottom: 8px; }
    .stat-value { font-size: 26px; font-weight: 700; color: #333; small { font-size: 12px; margin-left: 4px; } }
  }
  .vertical-line { width: 1px; height: 40px; background: #f0f0f0; }
}

.progress-wrap {
  .progress-footer {
    display: flex; justify-content: space-between; align-items: center;
    margin-top: 15px; font-size: 12px; color: #999;
    .needed-text { background: #fdf2f2; color: #f56c6c; padding: 3px 14px; border-radius: 20px; }
  }
}

.rights-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px;
  .right-item {
    display: flex; flex-direction: column; align-items: center; gap: 10px;
    padding: 20px 10px; border-radius: 12px; background: #fafafa;
    .icon-wrap {
      width: 50px; height: 50px; border-radius: 50%; background: #fff; border: 1px solid #eee;
      display: flex; align-items: center; justify-content: center;
      .el-icon { font-size: 24px; color: #f56c6c; }
    }
    &.locked { opacity: 0.4; filter: grayscale(1); background: #f5f5f5; }
    &:not(.locked):hover { background: #fdf2f2; transform: translateY(-5px); box-shadow: 0 5px 15px rgba(0,0,0,0.05); }
  }
}
</style>