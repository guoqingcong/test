<template>
  <div class="dashboard-container">
    <h2 class="page-title">运营工作台</h2>

    <el-row :gutter="20">
      <el-col :span="8">
        <el-card shadow="hover" class="data-card blue">
          <div class="card-content">
            <div class="info">
              <div class="label">平台总用户</div>
              <div class="number">{{ stats.totalUser }}</div>
            </div>
            <el-icon class="icon"><User /></el-icon>
          </div>
          <div class="card-action">&nbsp;</div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="hover" class="data-card green">
          <div class="card-content">
            <div class="info">
              <div class="label">曲库总数量</div>
              <div class="number">{{ stats.totalSong }}</div>
            </div>
            <el-icon class="icon"><Headset /></el-icon>
          </div>
          <div class="card-action">&nbsp;</div>
        </el-card>
      </el-col>

      <el-col :span="8">
  <el-card
    shadow="hover"
    class="data-card red clickable"
    @click="$router.push('/admin/reports')" 
  >
    <div class="card-content">
      <div class="info">
        <div class="label">待处理举报</div>
        <div class="number">{{ stats.pendingReport }}</div>
      </div>
      <el-icon class="icon"><Warning /></el-icon> </div>
    <div class="card-action">前往处理投诉记录 -></div>
  </el-card>
</el-col>
    </el-row>

    <el-row style="margin-top: 20px;">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>
            <div class="chart-header">
              <span>数据趋势洞察</span>
            </div>
          </template>
          <div id="main-chart" style="width: 100%; height: 400px;"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { User, Headset, Timer, DataLine } from '@element-plus/icons-vue'
import { getDashboardStats } from '@/api/modules/admin'
import * as echarts from 'echarts';

const stats = ref({
  totalUser: 0,
  totalSong: 0,
 pendingReport: 0,
})

const loadStats = async () => {
  try {
    const res = await getDashboardStats()
    const data = res.data
    stats.value = {
      totalUser: data.totalUser,
      totalSong: data.totalSong,
      pendingReport: data.pendingReport
    }
    
    // 🔥 动态更新图表
    updateChart(data.trend)
  } catch (e) {
    console.error('统计加载失败', e)
  }
}

onMounted(() => {
  loadStats()
})

const updateChart = (trendData) => {
  const chartDom = document.getElementById('main-chart');
  if (!chartDom) return;
  const myChart = echarts.getInstanceByDom(chartDom) || echarts.init(chartDom);
  
  // 转换后端数据为 ECharts 需要的数组格式
  const xAxisData = trendData.map(item => item.day);
  const seriesData = trendData.map(item => item.count);

  const option = {
    title: { text: '近7日举报/反馈趋势' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: xAxisData },
    yAxis: { type: 'value' },
    series: [
      { name: '新增举报', type: 'line', smooth: true, data: seriesData, color: '#ff7a88' }
    ]
  };
  myChart.setOption(option);
}
</script>

<style scoped>
.dashboard-container {
  padding: 20px;
}
.page-title {
  margin-bottom: 20px; font-weight: bold; color: #303133;
}

.data-card {
  cursor: default;
  border: none;
  color: #fff;
  position: relative;
  overflow: hidden;
  border-radius: 12px;
  min-height: 100px; /* 更紧凑的高度 */
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: transform 0.22s cubic-bezier(0.2, 0.9, 0.2, 1),
    box-shadow 0.22s ease;
  will-change: transform, box-shadow;
}

.data-card:hover,
.data-card:focus {
  transform: translateY(-6px);
  box-shadow: 0 14px 36px rgba(34, 60, 80, 0.14);
}

.data-card:focus {
  outline: none;
  box-shadow: 0 14px 36px rgba(34, 60, 80, 0.18),
    0 0 0 3px rgba(64, 158, 255, 0.08);
}

.data-card.clickable {
  cursor: pointer;
}

/* 卡片颜色风格 */
.data-card.blue {
  background: linear-gradient(135deg, #3aa7f2 0%, #6b8cff 100%);
}
.data-card.green {
  background: linear-gradient(135deg, #2cd6a3 0%, #45e0d6 100%);
}
.data-card.red {
  background: linear-gradient(135deg, #ff7a88 0%, #ffb3d2 100%);
}

.card-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px; /* 略微收缩内边距 */
  flex: 1;
}

.info .label {
  font-size: 13px;
  opacity: 0.95;
  letter-spacing: 0.4px;
}
.info .number {
  font-size: 34px;
  font-weight: 700;
  margin-top: 6px;
  text-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
}

/* 将图标固定到卡片右上，降低干扰 */
.icon {
  position: absolute;
  right: 14px;
  top: 12px;
  font-size: 56px;
  opacity: 0.12;
  pointer-events: none;
}

.card-action {
  padding: 10px 14px;
  font-size: 13px;
  text-align: right;
  color: rgba(0, 0, 0, 0.55);
  background-color: rgba(255, 255, 255, 0.06); /* 更轻的底色，减少噪音 */
  border-bottom-left-radius: 12px;
  border-bottom-right-radius: 12px;
  min-height: 36px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.data-card.red .card-action {
  color: rgba(0, 0, 0, 0.72);
  font-weight: 600;
  background-color: rgba(255, 255, 255, 0.06);
}

.chart-placeholder {
  margin-top: 8px;
  height: 220px;
  display: flex;
  justify-content: center;
  align-items: center;
  border: 2px dashed #e8e8e8;
  background-color: #fbfbfb;
}
.placeholder-text {
  text-align: center;
  color: #909399;
  margin-top: 0;
}

/* 小屏幕适配 */
@media (max-width: 768px) {
  .dashboard-container .el-col {
    flex: 0 0 100%;
    max-width: 100%;
  }
  .card-content {
    padding: 12px 14px;
  }
  .data-card {
    min-height: 90px;
  }
  .info .number {
    font-size: 28px;
  }
  .icon {
    font-size: 40px;
    right: 12px;
    top: 8px;
  }
}
.chart-header { font-weight: bold; color: #333; }
</style>
