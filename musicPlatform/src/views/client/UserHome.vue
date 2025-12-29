<template>
  <div class="user-home-page">
    <div class="main-layout shadow-card" v-if="userData.user">
      <div class="user-info-header">
        <div class="avatar-column">
          <div
            class="avatar-wrap"
            :class="{ 'can-edit': isMyHome }"
            @click="isMyHome && handleEditAvatarOnly()"
          >
            <div class="avatar-inner">
              <el-image
                :src="userData.user.avatar || defaultAvatar"
                class="u-avatar"
                fit="cover"
              />
              <div class="avatar-mask" v-if="isMyHome">
                <el-icon class="camera-icon"><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </div>
          </div>
        </div>

        <div class="info-column">
          <div class="header-main-row">
            <div class="name-area">
              <h2 class="username">{{ userData.user.nickname }}</h2>
              <div class="gender-box" v-if="userData.user.gender !== null">
                <el-icon
                  v-if="userData.user.gender === 1"
                  class="gender-icon male"
                  ><Male
                /></el-icon>
                <el-icon
                  v-else-if="userData.user.gender === 0"
                  class="gender-icon female"
                  ><Female
                /></el-icon>
                <el-icon v-else class="gender-icon secret"><Lock /></el-icon>
              </div>
              <span class="level-tag" @click="goToLevelCenter">
                Lv.{{
                  userData.user.listenCount
                    ? calculateLevel(userData.user.listenCount)
                    : 0
                }}
              </span>
              <el-tooltip content="修改资料" placement="top" v-if="isMyHome">
                <el-icon class="edit-btn-icon" @click="handleEdit"
                  ><EditPen
                /></el-icon>
              </el-tooltip>
            </div>

            <div class="header-action-area">
              <el-button
                v-if="isMyHome"
                class="btn-modern"
                plain
                @click="handleEdit"
                >编辑个人资料</el-button
              >
              <div v-else class="btns">
                <el-button type="primary" size="small" :icon="Plus"
                  >关注</el-button
                >
                <el-button size="small" :icon="Message">私信</el-button>
              </div>
            </div>
          </div>

          <div class="stats-row">
            <div class="stat-item">
              <span class="num">0</span>
              <span class="label">动态</span>
            </div>
            <div class="stat-item">
              <span class="num">1</span>
              <span class="label">关注</span>
            </div>
            <div class="stat-item">
              <span class="num">0</span>
              <span class="label">粉丝</span>
            </div>
          </div>

          <div class="personal-detail-box">
            <div class="detail-item" v-if="userData.user.location">
              <span class="label">所在地区：</span>
              <span class="content"
                ><el-icon><Location /></el-icon
                >{{ userData.user.location }}</span
              >
            </div>
            <div class="detail-item">
              <span class="label">个人介绍：</span>
              <span class="content intro">{{
                userData.user.intro || '这家伙很懒，什么都没有留下'
              }}</span>
            </div>
          </div>
        </div>
      </div>

      <div class="section-box">
        <div class="section-hd">
          <div class="hd-left">
            <h3 class="title">听歌排行</h3>
            <span class="sub-text"
              >累计听歌 {{ userData.user.listenCount || 0 }} 首</span
            >
          </div>
          <div class="time-tabs">
            <span
              :class="{ active: rankType === 'week' }"
              @click="rankType = 'week'"
              >最近一周</span
            >
            <span class="divider">|</span>
            <span
              :class="{ active: rankType === 'all' }"
              @click="rankType = 'all'"
              >所有时间</span
            >
          </div>
        </div>
        <div class="rank-table-wrapper" v-if="userData.listenRank?.length">
          <el-table
            :data="userData.listenRank"
            stripe
            class="modern-music-table"
            @row-dblclick="playOne"
          >
            <el-table-column width="55" align="right">
              <template #default="scope">
                <span class="index" :class="{ 'top-3': scope.$index < 3 }"
                  >{{ scope.$index + 1 }}.</span
                >
              </template>
            </el-table-column>
            <el-table-column width="45">
              <template #default="{ row }">
                <el-icon class="play-btn" @click.stop="playOne(row.song)"
                  ><VideoPlay
                /></el-icon>
              </template>
            </el-table-column>
            <el-table-column label="歌曲" min-width="250">
              <template #default="{ row }">
                <div class="song-info">
                  <span
                    class="song-name link"
                    @click.stop="toSongDetail(row.song.id)"
                    >{{ row.song.title }}</span
                  >
                  <span class="artist-name"
                    >-
                    <span
                      v-for="(name, idx) in row.song.artistName"
                      :key="idx"
                      class="link secondary"
                      @click.stop="toArtistDetail(row.song.artistId[idx])"
                    >
                      {{ name
                      }}{{ idx < row.song.artistName.length - 1 ? '/' : '' }}
                    </span>
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column width="140">
              <template #default="{ row }">
                <div class="hover-ops">
                  <el-icon @click.stop="addToQueue(row.song)"><Plus /></el-icon>
                  <el-icon @click.stop="collectSong(row.song)"
                    ><FolderAdd
                  /></el-icon>
                  <el-icon><Download /></el-icon>
                </div>
              </template>
            </el-table-column>
            <el-table-column width="100" align="right">
              <template #default="{ row }">
                <span class="play-count">{{ row.playCount }}次</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-empty v-else description="暂无听歌记录" :image-size="60" />
      </div>

      <div class="section-box">
        <div class="section-hd">
          <h3 class="title">
            我创建的歌单 ({{ userData.createdPlaylists?.length || 0 }})
          </h3>
        </div>
        <div class="playlist-grid">
          <div
            v-for="item in userData.createdPlaylists"
            :key="item.id"
            class="playlist-card"
          >
            <div class="cover-wrap" @click="toPlaylistDetail(item.id)">
              <el-image :src="item.cover" fit="cover" lazy />
              <div class="cover-mask">
                <div class="listen">
                  <el-icon><Headset /></el-icon
                  >{{ formatPlayCount(item.playCount) }}
                </div>
                <el-icon class="play-icon"><VideoPlay /></el-icon>
              </div>
            </div>
            <p class="name link" @click="toPlaylistDetail(item.id)">
              {{ item.name }}
            </p>
          </div>
        </div>
      </div>

      <div class="section-box">
        <div class="section-hd">
          <h3 class="title">
            我收藏的歌单 ({{ userData.collectedPlaylists?.length || 0 }})
          </h3>
        </div>
        <div class="playlist-grid" v-if="userData.collectedPlaylists?.length">
          <div
            v-for="item in userData.collectedPlaylists"
            :key="item.id"
            class="playlist-card"
          >
            <div class="cover-wrap" @click="toPlaylistDetail(item.id)">
              <el-image :src="item.cover" fit="cover" lazy />
              <div class="cover-mask">
                <div class="listen">
                  <el-icon><Headset /></el-icon
                  >{{ formatPlayCount(item.playCount) }}
                </div>
                <el-icon class="play-icon"><VideoPlay /></el-icon>
              </div>
            </div>
            <p class="name link" @click="toPlaylistDetail(item.id)">
              {{ item.name || item.title }}
            </p>
          </div>
        </div>
        <el-empty v-else description="暂无收藏歌单" :image-size="60" />
      </div>
    </div>

    <AddToPlaylistDialog ref="addDialogRef" />
    <UserProfileEditDialog ref="userEditDialogRef" @refresh="fetchData" />
    <AvatarCropperDialog
      ref="avatarCropperRef"
      @success="handleAvatarSuccess"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  VideoPlay,
  Headset,
  Location,
  Plus,
  FolderAdd,
  Download,
  Male,
  Female,
  Lock,
  Camera,
  EditPen,
  Message,
} from '@element-plus/icons-vue'
import { getUserHome, getUserRank, updateUserInfo } from '@/api/modules/client'
import { usePlayerStore } from '@/store/playerStore'
import { useUserStore } from '@/store/userStore'
import { ElMessage } from 'element-plus'

import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
import UserProfileEditDialog from '@/components/UserProfileEditDialog.vue'
import AvatarCropperDialog from '@/components/AvatarCropperDialog.vue'

const userStore = useUserStore()
const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()

const addDialogRef = ref(null)
const userEditDialogRef = ref(null)
const avatarCropperRef = ref(null)

// 初始数据结构，包含收藏歌单
const userData = ref({
  user: null,
  listenRank: [],
  createdPlaylists: [],
  collectedPlaylists: [],
})
const rankType = ref('all')
const defaultAvatar =
  'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

const isMyHome = computed(
  () => String(route.params.id) === String(userStore.userInfo.id)
)

const fetchData = async () => {
  const id = route.params.id || userStore.userInfo.id
  if (!id) return
  try {
    const res = await getUserHome(id)
    if (res.code === 200) {
      userData.value = res.data
      if (isMyHome.value) userStore.setUserInfo(res.data.user)
    }
  } catch (error) {
    console.error('加载数据失败', error)
  }
}

const formatPlayCount = (num) =>
  num >= 100000 ? (num / 10000).toFixed(1) + '万' : num || 0

const handleEditAvatarOnly = () =>
  avatarCropperRef.value.open(null, userData.value.user.id)
const handleAvatarSuccess = async (url) => {
  try {
    await updateUserInfo({ id: userData.value.user.id, avatar: url })
    userStore.setUserInfo({ avatar: url })
    fetchData()
    ElMessage.success('头像更新成功')
  } catch (e) {
    console.error(e)
  }
}

const handleEdit = () => userEditDialogRef.value.open(userData.value.user)
const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}
const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已加入播放队列')
}
const collectSong = (song) => addDialogRef.value.open([song.id])

const toSongDetail = (id) => router.push(`/song/${id}`)
const toArtistDetail = (id) => router.push(`/artist/${id}`)
const toPlaylistDetail = (id) => router.push(`/playlist/${id}`)

watch(rankType, async (newType) => {
  const userId = route.params.id
  if (!userId) return
  try {
    const res = await getUserRank(userId, newType)
    if (res.code === 200) userData.value.listenRank = res.data
  } catch (e) {
    console.error(e)
  }
})

const calculateLevel = (count) =>
  count < 10 ? 0 : count < 100 ? 1 : Math.floor(count / 100) + 1
const goToLevelCenter = () =>
  router.push(`/user/level/${userData.value.user.id}`)

onMounted(fetchData)
watch(() => route.params.id, fetchData)
</script>

<style scoped lang="scss">
$primary-red: #c20c0c;
$border-color: #d3d3d3;

.user-home-page {
  background: #f5f5f5;
  min-height: 100vh;
  padding: 30px 0;
}

.main-layout {
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid $border-color;
  padding: 40px;
  min-height: 800px;
  &.shadow-card {
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  }
}

/* 个人信息头部 */
.user-info-header {
  display: flex;
  gap: 40px;
  margin-bottom: 40px;
}

.avatar-column {
  .avatar-wrap {
    width: 194px;
    height: 194px;
    padding: 3px;
    border: 1px solid #d5d5d5;
    background: #fff;
    cursor: default;
    &.can-edit {
      cursor: pointer;
    }

    .avatar-inner {
      width: 100%;
      height: 100%;
      position: relative;
      overflow: hidden;
      .u-avatar {
        width: 100%;
        height: 100%;
        transition: transform 0.5s;
      }
      .avatar-mask {
        position: absolute;
        inset: 0;
        background: rgba(0, 0, 0, 0.4);
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        color: #fff;
        opacity: 0;
        transition: opacity 0.3s;
        font-size: 12px;
        .camera-icon {
          font-size: 24px;
          margin-bottom: 5px;
        }
      }
      &:hover {
        .avatar-mask {
          opacity: 1;
        }
        .u-avatar {
          transform: scale(1.05);
        }
      }
    }
  }
}

.info-column {
  flex: 1;
  .header-main-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-bottom: 1px solid #ddd;
    padding-bottom: 12px;
    margin-bottom: 20px;

    .name-area {
      display: flex;
      align-items: center;
      gap: 12px;
      .username {
        font-size: 24px;
        font-weight: normal;
        color: #000;
        margin: 0;
      }
      .gender-icon {
        font-size: 18px;
        &.male {
          color: #409eff;
        }
        &.female {
          color: #f56c6c;
        }
      }
      .level-tag {
        font-size: 12px;
        font-weight: bold;
        color: $primary-red;
        border: 1px solid $primary-red;
        padding: 0 8px;
        border-radius: 10px;
        cursor: pointer;
        &:hover {
          background: #feecec;
        }
      }
      .edit-btn-icon {
        color: #999;
        cursor: pointer;
        &:hover {
          color: #666;
        }
      }
    }
    .btn-modern {
      border-radius: 4px;
      color: #333;
    }
  }
}

.stats-row {
  display: flex;
  margin-bottom: 25px;
  .stat-item {
    padding: 0 25px;
    border-right: 1px solid #ddd;
    text-align: left;
    &:first-child {
      padding-left: 0;
    }
    &:last-child {
      border-right: none;
    }
    .num {
      display: block;
      font-size: 22px;
      color: #333;
    }
    .label {
      font-size: 12px;
      color: #666;
    }
  }
}

.personal-detail-box {
  .detail-item {
    font-size: 13px;
    color: #666;
    margin-bottom: 8px;
    .label {
      display: inline-block;
      width: 70px;
      color: #999;
    }
    .content {
      color: #333;
      &.intro {
        color: #666;
        line-height: 1.6;
      }
    }
    .el-icon {
      margin-right: 4px;
      vertical-align: middle;
    }
  }
}

/* 模块标题样式 */
.section-box {
  margin-top: 45px;
  .section-hd {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    border-bottom: 2px solid $primary-red;
    padding-bottom: 6px;
    margin-bottom: 15px;
    .title {
      font-size: 20px;
      font-weight: normal;
      color: #333;
      margin: 0;
    }
    .sub-text {
      font-size: 12px;
      color: #666;
      margin-left: 15px;
    }
    .time-tabs {
      font-size: 12px;
      span {
        color: #666;
        cursor: pointer;
        &.active {
          font-weight: bold;
          color: #333;
        }
      }
      .divider {
        margin: 0 10px;
        color: #ccc;
      }
    }
  }
}

/* 歌曲排行表格 */
.modern-music-table {
  font-size: 12px;
  .index {
    color: #999;
    &.top-3 {
      color: $primary-red;
      font-weight: bold;
    }
  }
  .play-btn {
    font-size: 18px;
    color: #999;
    cursor: pointer;
    &:hover {
      color: #666;
    }
  }
  .song-info {
    .song-name {
      color: #333;
    }
    .artist-name {
      color: #999;
      margin-left: 5px;
    }
  }
  .hover-ops {
    display: none;
    gap: 12px;
    align-items: center;
    .el-icon {
      font-size: 16px;
      color: #999;
      cursor: pointer;
      &:hover {
        color: #333;
      }
    }
  }
  .play-count {
    color: #999;
  }
  :deep(.el-table__row:hover) {
    .hover-ops {
      display: flex;
    }
    .play-count {
      display: none;
    }
  }
}

/* 歌单网格布局 */
.playlist-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 25px 20px;
  .playlist-card {
    .cover-wrap {
      position: relative;
      aspect-ratio: 1;
      border: 1px solid #eee;
      overflow: hidden;
      cursor: pointer;
      .el-image {
        width: 100%;
        height: 100%;
        transition: transform 0.4s;
      }
      .cover-mask {
        position: absolute;
        bottom: 0;
        left: 0;
        width: 100%;
        height: 27px;
        background: rgba(0, 0, 0, 0.4);
        color: #ccc;
        padding: 0 10px;
        display: flex;
        align-items: center;
        justify-content: space-between;
        font-size: 12px;
        .listen {
          display: flex;
          align-items: center;
          gap: 4px;
        }
        .play-icon {
          font-size: 16px;
          &:hover {
            color: #fff;
          }
        }
      }
      &:hover .el-image {
        transform: scale(1.05);
      }
    }
    .name {
      font-size: 13px;
      margin-top: 8px;
      line-height: 1.4;
      color: #333;
    }
  }
}

/* 通用链接样式 */
.link {
  cursor: pointer;
  &:hover {
    text-decoration: underline;
    color: #0c73c2;
  }
  &.secondary {
    color: #666;
  }
}
</style>
