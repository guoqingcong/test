<template>
  <div class="comment-item" :class="{ 'is-child': isChild }">
    <el-avatar 
      :size="isChild ? 32 : 40" 
      :src="data.avatar || defaultAvatar" 
      lazy
      class="avatar" 
    />

    <div class="content-box">
      <div class="user-info">
        <span class="nickname" @click="toUserCenter(data.userId)">{{ data.nickname }}</span>
        <template v-if="data.replyToNickname">
          <span class="reply-text">回复</span>
          <span class="nickname" @click="toUserCenter(data.replyToUserId)">@{{ data.replyToNickname }}</span>
        </template>
        <span class="content">：{{ data.content }}</span>
      </div>

      <div v-if="data.topReplies && data.topReplies.length > 0" class="replies-wrapper">
        <CommentItem
          v-for="reply in data.topReplies"
          :key="reply.id"
          :data="reply"
          :is-child="true"
          @reply="$emit('reply', $event)"
          @like="$emit('like', $event)"
          @delete="$emit('delete', $event)"
        />
      </div>

      <div class="item-footer">
        <div class="footer-left">
          <span class="time">{{ formatTime(data.createTime) }}</span>
        </div>
        
        <div class="actions">
          <span 
            class="action-btn like-wrapper" 
            :class="{ 'liked': data.isLiked }" 
            @click="$emit('like', data)"
          >
            <el-icon class="icon-animate"><Pointer /></el-icon> 
            <span class="count">{{ data.likeCount || '' }}</span>
          </span>
          
          <el-divider direction="vertical" />
          <span class="action-btn" @click="$emit('reply', data)">回复</span>
          
          <template v-if="isOwner(data.userId)">
            <el-divider direction="vertical" />
            <span class="action-btn delete" @click="$emit('delete', data.id)">删除</span>
          </template>
          
          <el-divider direction="vertical" />
          <span class="action-btn report" @click="$emit('report', data.id)">举报</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { Pointer } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'
import { useUserStore } from '@/store/userStore'
import { useRouter } from 'vue-router'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const props = defineProps({
  data: Object,
  isChild: { type: Boolean, default: false }
})
const router = useRouter()

const emit = defineEmits(['reply', 'like', 'report', 'delete'])
const userStore = useUserStore()
const defaultAvatar = 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const formatTime = (time) => dayjs(time).fromNow()
const isOwner = (userId) => userStore.userInfo?.id === userId
const toUserCenter = (id) => {
  if (id) {
    router.push(`/user/home/${id}`)
  }
}

</script>

<style scoped lang="scss">
.comment-item {
  display: flex;
  padding: 16px 0;
  border-bottom: 1px solid rgba(0,0,0,0.05);
  transition: background 0.3s;
  
  &:hover { background: rgba(0,0,0,0.01); }
  &.is-child {
    padding: 10px 0 10px 10px;
    border-bottom: none;
    border-left: 2px solid #eee;
    margin-left: 10px;
  }
}

.avatar { margin-right: 12px; flex-shrink: 0; transition: transform 0.3s; &:hover { transform: rotate(360deg); } }
.content-box { flex: 1; font-size: 13px; }
.nickname { color: #507daf; cursor: pointer; font-weight: 500; &:hover { text-decoration: underline; } }
.reply-text { margin: 0 4px; color: #666; }
.content { color: #333; line-height: 1.8; word-break: break-all; }

.replies-wrapper {
  background: #f9f9f9;
  border-radius: 4px;
  margin-top: 10px;
}

.item-footer {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 8px; font-size: 12px; color: #999;
}

.actions {
  display: flex; align-items: center;
  .action-btn {
    cursor: pointer; display: flex; align-items: center; gap: 4px;
    &:hover { color: #333; }
    &.liked { 
      color: #c20c0c; 
      .icon-animate { animation: heartBeat 0.4s; }
    }
    &.delete:hover { color: #f56c6c; }
  }
}

@keyframes heartBeat {
  0% { transform: scale(1); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}
</style>