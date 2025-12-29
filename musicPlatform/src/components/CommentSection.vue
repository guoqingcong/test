<template>
  <div class="comment-section" v-loading="loading">
    <div class="section-title">
      <h3>
        评论 <span class="count">{{ total }}</span>
      </h3>
    </div>

    <div class="input-area" :class="{ 'is-focus': isFocus }">
      <el-avatar
        :size="50"
        :src="userStore.userInfo?.avatar || defaultAvatar"
      />
      <div class="input-main">
        <el-input
          ref="inputRef"
          v-model="content"
          type="textarea"
          :autosize="{ minRows: 3, maxRows: 6 }"
          :placeholder="
            replyTarget
              ? `回复 @${replyTarget.nickname}:`
              : '期待你的精彩评论...'
          "
          @focus="isFocus = true"
          @blur="isFocus = false"
          maxlength="140"
          show-word-limit
        />
        <div class="input-tools">
          <el-popover placement="top-start" :width="300" trigger="click">
            <template #reference>
              <div class="emoji-btn">
                <el-icon><ChatDotRound /></el-icon> 表情
              </div>
            </template>
            <div class="emoji-picker">
              <span v-for="e in emojiList" :key="e" @click="addEmoji(e)">{{
                e
              }}</span>
            </div>
          </el-popover>

          <div class="btns">
            <el-button v-if="replyTarget" size="small" @click="cancelReply"
              >取消</el-button
            >
            <el-button
              type="primary"
              size="small"
              :disabled="!content.trim()"
              @click="handlePost"
              >发表评论</el-button
            >
          </div>
        </div>
      </div>
    </div>

    <div class="list-container">
      <el-skeleton :loading="loading" animated :count="3">
        <template #template>
          <div style="padding: 20px; display: flex; gap: 15px">
            <el-skeleton-item
              variant="circle"
              style="width: 40px; height: 40px"
            />
            <div style="flex: 1">
              <el-skeleton-item
                variant="text"
                style="width: 30%; margin-bottom: 10px"
              />
              <el-skeleton-item variant="p" style="width: 100%" />
            </div>
          </div>
        </template>

        <template #default>
          <div v-if="hotComments.length > 0" class="comment-group">
            <div class="group-title">精彩评论</div>
            <CommentItem
              v-for="item in hotComments"
              :key="'hot-' + item.id"
              :data="item"
              @reply="onReplyClick"
              @like="onLikeClick"
              @delete="onDeleteClick"
              @report="onReportClick"
            />
          </div>

          <div class="comment-group">
            <div class="group-title">最新评论 ({{ total }})</div>
            <div v-if="latestComments.length === 0" class="empty-state">
              <el-empty
                description="暂时没有评论，快来抢沙发吧~"
                :image-size="100"
              />
            </div>
            <TransitionGroup name="list">
              <CommentItem
                v-for="item in latestComments"
                :key="item.id"
                :data="item"
                @reply="onReplyClick"
                @like="onLikeClick"
                @delete="onDeleteClick"
                @report="onReportClick"
              />
            </TransitionGroup>
          </div>
        </template>
      </el-skeleton>

      <div class="pagination-box" v-if="total > query.limit">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="query.limit"
          v-model:current-page="query.page"
          @current-change="loadComments"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/userStore'
import CommentItem from './CommentItem.vue'
import {
  getCommentList,
  sendComment,
  toggleLike,
  deleteMyComment,
  submitReport
} from '@/api/modules/comment' // 假设已封装

const props = defineProps({
  type: { type: String, required: true }, // SONG, ALBUM...
  targetId: { type: [Number, String], required: true },
})

const userStore = useUserStore()
const content = ref('')
const loading = ref(false)
const isFocus = ref(false)
const replyTarget = ref(null)
const inputRef = ref(null)



const hotComments = ref([])
const latestComments = ref([])
const total = ref(0)
const query = reactive({ page: 1, limit: 20 })

const emojiList = [
  '😊',
  '😂',
  '😍',
  '😭',
  '😎',
  '👍',
  '❤️',
  '🔥',
  '🎵',
  '👏',
  '🤔',
  '😲',
  '✨',
  '🙌',
]

// --- 核心逻辑 ---

const loadComments = async () => {
  if (!props.targetId) return
  loading.value = true
  try {
    
    const res = await getCommentList({
      type: props.type,
      targetId: props.targetId,
      offset: (query.page - 1) * query.limit,
      limit: query.limit,
    })

    if (res.code === 200) {
      latestComments.value = res.data.latestComments
      console.log("评论",res);
      
      total.value = res.data.total
      if (query.page === 1) hotComments.value = res.data.hotComments || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}


const userInfo = userStore.userInfo;
console.log("用户信息",userInfo);

const handlePost = async () => {
  console.log("准备发送的 Payload:", {
    type: props.type,
    targetId: props.targetId,
    content: content.value
  });
  if (!userStore.token) return ElMessage.warning('登录后即可发表评论')
  if (!content.value.trim()) return ElMessage.warning('评论内容不能为空')
  try {
    const res = await sendComment({
      type: props.type,
      targetId: props.targetId,
      content: content.value,
      parentId: replyTarget.value?.id,
      nickname: userInfo.nickname, 
      avatar: userInfo.avatar,
      replyToUserId: replyTarget.value?.targetUserId,
    replyToNickname: replyTarget.value?.nickname
    })
    if (res.code === 200) {
      ElMessage.success('评论成功')
      content.value = ''
      replyTarget.value = null
      query.page = 1
      loadComments()
    }
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

const onLikeClick = async (item) => {
  if (!userStore.token) return ElMessage.warning('登录后点赞')

  // 乐观更新：先改 UI
  const originalLiked = item.isLiked
  item.isLiked = !item.isLiked
  item.isLiked ? item.likeCount++ : item.likeCount--

  try {
    // 2. 调用 Redis 版本的 toggleLike
    const res = await toggleLike(item.id) 
    if (res.code === 200) {
      // 3. 强制同步后端真实状态 (res.data 为 boolean)
      item.isLiked = res.data 
    }
  } catch (e) {
    // 失败回滚
    item.isLiked = originalLiked
    item.isLiked ? item.likeCount++ : item.likeCount--
    ElMessage.error('点赞失败')
  }
}

const onDeleteClick = (id) => {
  ElMessageBox.confirm('确定删除这条评论吗？', '提示').then(async () => {
    await deleteMyComment(id)
    ElMessage.success('已删除')
    loadComments()
  })
}

const onReplyClick = (target) => {
  // 🔥 关键点：无论点哪一层，回复的 parentId 必须是主评论 ID
  // 如果 item 有 parentId，说明点击的是子评论，那么父 ID 应该是 item.parentId
  // 如果 item 没有 parentId，说明点击的是主评论，那么父 ID 就是 item.id
  const rootId = target.parentId ? target.parentId : target.id;
  
  replyTarget.value = {
    id: rootId,           // 这个 ID 给后端的 parentId 赋值
    targetUserId: target.userId, // 这个 ID 给后端的 replyToUserId 赋值
    nickname: target.nickname    // 这个昵称显示在输入框占位符
  };
  inputRef.value.$el.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

const cancelReply = () => (replyTarget.value = null)
const addEmoji = (e) => (content.value += e)

watch(
  () => props.targetId,
  () => {
    query.page = 1
    replyTarget.value = null
    loadComments()
  },
  { immediate: true }
)

const onReportClick = (id) => {
  if (!userStore.token) return ElMessage.warning('请登录后再操作');

  // 弹出选择框
  ElMessageBox.prompt('请选择举报理由', '举报反馈', {
    confirmButtonText: '提交',
    cancelButtonText: '取消',
    inputPlaceholder: '例如：色情低俗、政治敏感、人身攻击...',
    inputValidator: (value) => {
      if (!value) return '原因不能为空';
    }
  }).then(async ({ value }) => {
    try {
      const res = await submitReport({
        commentId: id,
        reason: value
      });
      if (res.code === 200) {
        ElMessage.success('举报已收到，我们会尽快核实内容快照');
      }
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '举报失败');
    }
  });
};

onMounted(loadComments)
</script>

<style scoped lang="scss">
.comment-section {
  margin-top: 40px;
}

.section-title {
  border-bottom: 2px solid #c20c0c;
  padding-bottom: 8px;
  h3 {
    font-size: 20px;
    .count {
      font-size: 12px;
      color: #666;
      margin-left: 10px;
      font-weight: normal;
    }
  }
}

.input-area {
  display: flex;
  gap: 15px;
  margin-top: 20px;
  &.is-focus {
    .input-main {
      border-color: #aaa;
      box-shadow: 0 0 8px rgba(0, 0, 0, 0.05);
    }
  }
}

.input-main {
  flex: 1;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 10px;
  transition: all 0.3s;
  .input-tools {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 10px;
    .emoji-btn {
      cursor: pointer;
      color: #999;
      font-size: 14px;
      display: flex;
      align-items: center;
      gap: 4px;
      &:hover {
        color: #666;
      }
    }
  }
}

.emoji-picker {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 8px;
  font-size: 20px;
  span {
    cursor: pointer;
    text-align: center;
    &:hover {
      background: #eee;
      border-radius: 4px;
    }
  }
}

.group-title {
  font-size: 12px;
  font-weight: bold;
  color: #333;
  border-bottom: 1px solid #eee;
  padding: 20px 0 8px;
  margin-bottom: 10px;
}

.list-enter-active,
.list-leave-active {
  transition: all 0.5s ease;
}
.list-enter-from,
.list-leave-to {
  opacity: 0;
  transform: translateX(30px);
}

.pagination-box {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}
</style>
