<template>
  <div class="message-container">
    <div class="message-wrapper">
      <div class="message-sidebar">
        <h2 class="sidebar-title">我的消息</h2>
        <ul class="menu-list">
          <li
            :class="{ active: activeMenu === 'at' }"
            @click="activeMenu = 'at'"
          >
            <el-icon><Coordinate /></el-icon> @我的
          </li>
          <li
            :class="{ active: activeMenu === 'msg' }"
            @click="activeMenu = 'msg'"
          >
            <el-icon><ChatDotRound /></el-icon> 私信
          </li>
          <li
            :class="{ active: activeMenu === 'comment' }"
            @click="handleMenuClick('comment')"
          >
            <el-icon><ChatLineSquare /></el-icon> 评论
          </li>
          <li
            :class="{ active: activeMenu === 'notice' }"
            @click="activeMenu = 'notice'"
          >
            <el-icon><Notification /></el-icon> 通知
          </li>
          <li
            :class="{ active: activeMenu === 'report' }"
            @click="handleMenuClick('report')"
          >
            <el-icon><Warning /></el-icon> 我的举报
          </li>
        </ul>
        <div class="sidebar-footer">
          <el-button round class="read-all-btn">一键已读</el-button>
        </div>
      </div>

      <div class="message-content" v-loading="loading">
        <div class="content-header">
          <span>{{ menuTitleMap[activeMenu] }}</span>
        </div>

        <div v-if="activeMenu === 'report'" class="report-view">
          <el-table
            :data="reportList"
            stripe
            style="width: 100%"
            class="custom-table"
          >
            <el-table-column prop="createTime" label="时间" width="160" />
            <el-table-column prop="reason" label="原因" width="120" />
            <el-table-column label="内容快照" min-width="200">
              <template #default="{ row }">
                <el-tooltip :content="row.description" placement="top">
                  <div class="snapshot-text">{{ row.description }}</div>
                </el-tooltip>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="statusConfig[row.status].type" size="small">
                  {{ statusConfig[row.status].text }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column
              prop="handleRemark"
              label="官方回复"
              min-width="150"
            />
          </el-table>
        </div>

        <div v-if="activeMenu === 'comment'" class="comment-msg-list">
          <div v-for="item in commentList" :key="item.id" class="msg-item">
            <el-avatar :size="45" :src="item.avatar || 'default_avatar.png'" />
            <div class="msg-detail">
              <div class="msg-user">
                <span class="nickname">{{ item.nickname }}</span>
                <span class="action-text">回复了我：</span>
                <span class="time">{{ item.createTime }}</span>
              </div>
              <div class="msg-content">
                {{ item.content }}
              </div>
              <div class="msg-source" @click="toDetail(item)">
                原文：{{
                  item.content.length > 20
                    ? item.content.substring(0, 20) + '...'
                    : item.content
                }}
              </div>
            </div>
            <!-- <div class="msg-ops">
      <el-button link type="primary" @click="handleReply(item)">回复</el-button>
    </div> -->
          </div>

          <div v-if="commentList.length === 0" class="empty-state">
            <el-icon class="headset-icon"><Headset /></el-icon>
            <p>暂时还没有收到评论回复</p>
          </div>
        </div>

        <div v-else class="empty-state">
          <div class="empty-content">
            <el-icon class="headset-icon"><Headset /></el-icon>
            <p>暂时还没有收到{{ menuTitleMap[activeMenu] }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMyReports, getMyReceivedReplies } from '@/api/modules/client' // 请确保在 API 模块中定义了该方法
import {
  ChatDotRound,
  ChatLineSquare,
  Notification,
  Warning,
  Headset,
  Coordinate,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const activeMenu = ref('at')
const loading = ref(false)
const reportList = ref([])
const commentList = ref([]) // 存储收到的评论


const menuTitleMap = {
  at: '@我的',
  msg: '私信',
  comment: '评论',
  notice: '通知',
  report: '我的举报',
}

// 状态映射配置
const statusConfig = {
  0: { text: '处理中', type: 'info' },
  1: { text: '有效', type: 'success' },
  2: { text: '已驳回', type: 'danger' },
}

// const handleReportClick = async () => {
//   activeMenu.value = 'report'
//   loading.value = true
//   try {
//     // 调用之前定义的接口，从 MySQL 获取举报记录
//     const res = await getMyReports()
//     reportList.value = res.data.records || []
//   } finally {
//     loading.value = false
//   }
// }

// 统一菜单点击处理函数
const handleMenuClick = async (menu) => {
  activeMenu.value = menu
  loading.value = true
  try {
    if (menu === 'report') {
      const res = await getMyReports() // 获取举报记录
      reportList.value = res.data.records || []
    } else if (menu === 'comment') {
      const res = await getMyReceivedReplies() // 获取收到的回复
      commentList.value = res.data.records || []
      console.log('信息', res)
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.message-container {
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid #d3d3d3;
  min-height: calc(100vh - 150px);
}

.message-wrapper {
  display: flex;
  height: 100%;
}

/* 左侧侧边栏样式对齐 */
.message-sidebar {
  width: 200px;
  background: #f9f9f9;
  border-right: 1px solid #d3d3d3;
  padding-top: 20px;

  .sidebar-title {
    padding: 0 20px 15px;
    font-size: 16px;
    font-weight: bold;
  }

  .menu-list {
    list-style: none;
    padding: 0;
    margin: 0;

    li {
      padding: 12px 20px;
      font-size: 14px;
      cursor: pointer;
      display: flex;
      align-items: center;
      gap: 10px;
      transition: all 0.2s;

      &:hover {
        background: #eee;
      }
      &.active {
        background: #fff;
        border-left: 3px solid #c20c0c; // 网易云经典红色边框
        font-weight: bold;
      }
      .el-icon {
        font-size: 18px;
        color: #666;
      }
    }
  }
}

.sidebar-footer {
  padding: 30px 20px;
  .read-all-btn {
    width: 100%;
    font-size: 12px;
  }
}

/* 右侧内容区样式 */
.message-content {
  flex: 1;
  padding: 40px;

  .content-header {
    font-size: 16px;
    font-weight: bold;
    padding-bottom: 10px;
    border-bottom: 2px solid #c20c0c;
    margin-bottom: 20px;
  }

  .snapshot-text {
    font-size: 12px;
    color: #666;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

/* 空状态样式 */
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 300px;
  color: #999;
  text-align: center;

  .headset-icon {
    font-size: 60px;
    color: #e0e0e0;
    margin-bottom: 15px;
  }
}

.comment-msg-list {
  .msg-item {
    display: flex;
    padding: 20px 0;
    border-bottom: 1px solid #f2f2f2;
    &:last-child {
      border-bottom: none;
    }
  }
  .msg-detail {
    flex: 1;
    margin-left: 15px;
    .msg-user {
      font-size: 13px;
      color: #333;
      margin-bottom: 8px;
      .nickname {
        color: #0c73c2;
        font-weight: bold;
        cursor: pointer;
      }
      .action-text {
        color: #666;
        margin: 0 5px;
      }
      .time {
        color: #999;
        font-size: 12px;
      }
    }
    .msg-content {
      font-size: 14px;
      color: #000;
      line-height: 1.6;
    }
    .msg-source {
      margin-top: 10px;
      background: #f5f5f5;
      padding: 8px 12px;
      font-size: 12px;
      color: #666;
      cursor: pointer;
      border-left: 3px solid #ddd;
      &:hover {
        background: #eee;
      }
    }
  }
}
</style>
