<template>
  <div class="comment-section">
    <div class="section-title">
      <h3>评论 <span class="count">(共{{ total }}条评论)</span></h3>
    </div>

    <!-- 发表评论区域 -->
    <div class="comment-input-area">
      <el-avatar :size="50" src="https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png" class="my-avatar" />
      <div class="input-box">
        <el-input
          v-model="content"
          type="textarea"
          :rows="3"
          placeholder="评论"
          resize="none"
          maxlength="140"
          show-word-limit
        />
        <div class="action-row">
          <div class="icons">
            <i class="iconfont icon-smile"></i>
            <i class="iconfont icon-at"></i>
          </div>
          <el-button type="primary" size="small" :disabled="!content.trim()" @click="submitComment">评论</el-button>
        </div>
      </div>
    </div>

    <!-- 精彩评论 (模拟) -->
    <div class="comment-list" v-if="hotComments.length > 0">
      <div class="list-title">精彩评论</div>
      <div class="comment-item" v-for="item in hotComments" :key="item.id">
        <div class="avatar-col">
          <el-avatar :size="40" :src="item.avatar" />
        </div>
        <div class="content-col">
          <div class="text-con">
            <span class="user-link">{{ item.nickname }}</span>
            <img v-if="item.vip" src="https://p1.music.126.net/7BS...png" class="vip-icon" />
            <span>：{{ item.content }}</span>
          </div>
          <div class="info-row">
            <span class="time">{{ item.time }}</span>
            <div class="actions">
              <span class="act-btn like">
                <el-icon><Pointer /></el-icon> ({{ item.likedCount }})
              </span>
              <span class="divider">|</span>
              <span class="act-btn">回复</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 最新评论 -->
    <div class="comment-list">
      <div class="list-title">最新评论 ({{ total }})</div>
      <div class="comment-item" v-for="item in comments" :key="item.id">
        <div class="avatar-col">
          <el-avatar :size="40" :src="item.avatar" />
        </div>
        <div class="content-col">
          <div class="text-con">
            <span class="user-link">{{ item.nickname }}</span>
            <span>：{{ item.content }}</span>
          </div>
          <div class="be-replied" v-if="item.beReplied">
            <span class="user-link">@{{ item.beReplied.user }}</span>：{{ item.beReplied.content }}
          </div>
          <div class="info-row">
            <span class="time">{{ item.time }}</span>
            <div class="actions">
              <span class="act-btn like">
                <el-icon><Pointer /></el-icon> ({{ item.likedCount || 0 }})
              </span>
              <span class="divider">|</span>
              <span class="act-btn">回复</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper">
      <el-pagination 
        background 
        layout="prev, pager, next" 
        :total="total" 
        :page-size="20"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { Pointer } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const props = defineProps({
  id: {
    type: [String, Number],
    default: ''
  }
})

const content = ref('')
const total = ref(120)
const hotComments = ref([])
const comments = ref([])

// 模拟数据生成
const mockComments = () => {
  hotComments.value = [
    {
      id: 101,
      nickname: '云村用户A',
      avatar: 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
      content: '这首歌真的是宝藏！听第一遍就爱上了。',
      time: '2023年10月20日',
      likedCount: 1340,
      vip: true
    },
    {
      id: 102,
      nickname: 'MusicLover',
      avatar: 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png',
      content: '深夜听到这首，眼泪止不住流下来。',
      time: '2023年11月01日',
      likedCount: 892,
      vip: false
    }
  ]

  comments.value = Array.from({ length: 10 }).map((_, i) => ({
    id: i,
    nickname: `用户_${Math.floor(Math.random() * 10000)}`,
    avatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
    content: '打卡，好听！',
    time: '刚刚',
    likedCount: 0
  }))
}

// 监听 ID 变化，重新加载评论 (实际开发中调用 API)
watch(() => props.id, (newId) => {
  if (newId) {
    // console.log('加载评论, 歌单ID:', newId)
    mockComments()
  }
}, { immediate: true })

const submitComment = () => {
  if (!content.value.trim()) return
  // 模拟提交
  comments.value.unshift({
    id: Date.now(),
    nickname: '我',
    avatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
    content: content.value,
    time: '刚刚',
    likedCount: 0
  })
  content.value = ''
  total.value++
  ElMessage.success('评论成功')
}

const handlePageChange = (page) => {
  // console.log('切换页码', page)
  // 实际需调用 API
}
</script>

<style scoped>
.comment-section {
  margin-top: 40px;
  padding-bottom: 40px;
}

.section-title {
  border-bottom: 1px solid #cfcfcf;
  padding-bottom: 5px;
  margin-bottom: 20px;
}
.section-title h3 {
  font-size: 20px;
  font-weight: normal;
  color: #333;
}
.section-title .count {
  font-size: 12px;
  color: #666;
  margin-left: 10px;
}

/* 输入框区域 */
.comment-input-area {
  display: flex;
  margin-bottom: 30px;
}
.my-avatar {
  margin-right: 15px;
}
.input-box {
  flex: 1;
}
.action-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}
.icons i {
  font-size: 20px;
  margin-right: 10px;
  color: #999;
  cursor: pointer;
}

/* 评论列表 */
.list-title {
  font-size: 12px;
  font-weight: bold;
  color: #333;
  border-bottom: 1px solid #cfcfcf;
  padding-bottom: 5px;
  margin-bottom: 15px;
  margin-top: 30px;
}

.comment-item {
  display: flex;
  padding: 15px 0;
  border-bottom: 1px solid #eee; /* 改为虚线或实线 */
  border-bottom: 1px dotted #ccc;
}
.comment-item:last-child {
  border-bottom: none;
}

.avatar-col {
  width: 50px;
  margin-right: 10px;
}
.content-col {
  flex: 1;
}

.text-con {
  font-size: 12px;
  line-height: 20px;
  color: #333;
}
.user-link {
  color: #0c73c2;
  cursor: pointer;
}
.user-link:hover {
  text-decoration: underline;
}

.vip-icon {
  height: 12px;
  margin: 0 4px;
  vertical-align: middle;
}

.be-replied {
  background: #f4f4f4;
  border: 1px solid #dedede;
  padding: 8px 10px;
  margin-top: 10px;
  font-size: 12px;
  color: #666;
  line-height: 20px;
}

.info-row {
  margin-top: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}
.time {
  color: #999;
}
.actions {
  color: #999;
}
.act-btn {
  cursor: pointer;
}
.act-btn:hover {
  text-decoration: underline;
}
.act-btn.like {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}
.divider {
  margin: 0 8px;
  color: #ccc;
}

.pagination-wrapper {
  margin-top: 30px;
  display: flex;
  justify-content: center;
}
</style>