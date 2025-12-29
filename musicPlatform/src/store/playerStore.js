import { defineStore } from 'pinia'
import { ref, watch, computed } from 'vue'
import { useUserStore } from './userStore'
import { getRemoteQueues, syncRemoteQueues,incrementSongPlayCount } from '@/api/modules/client'
import { debounce } from 'lodash'

export const usePlayerStore = defineStore('player', () => {
  const userStore = useUserStore()
  // 关键标志位：防止在数据加载完成前触发自动保存，导致本地数据被空数据覆盖
  const isDataLoaded = ref(false)

  // --- 辅助：获取带用户ID的存储Key ---
  // 格式统一为: key_uid (例如: player_song_guest, player_queues_123)
  const getStorageKey = (key) => {
    const uid = userStore.userInfo?.id || 'guest'
    return `${key}_${uid}`
  }

  // --- State ---
  // 初始值给空或默认，实际数据由下方的 watch(userId) 填充
  const queues = ref([{ id: 'default', name: '默认列表', songs: [] }])
  const currentQueueId = ref('default')
  const currentSong = ref(null)
  
  const isPlaying = ref(false)
  const currentTime = ref(0)
  const duration = ref(0)
  const showDetail = ref(false)
  const playMode = ref(0)

  // --- Getters ---
  const activeQueue = computed(() => {
    return queues.value.find(q => q.id === currentQueueId.value) || queues.value[0]
  })

  const playlist = computed(() => activeQueue.value?.songs || [])

  // --- Actions: 数据加载与同步 ---

    // 从云端初始化（仅拉取队列结构）
  const initRemote = async () => {
    if (!userStore.token) return
    try {
      const res = await getRemoteQueues()
      if (res.data && res.data.queueData && res.data.queueData.length > 0) {
        // 暂时关闭保存，防止触发云端回环同步
        const wasLoaded = isDataLoaded.value
        isDataLoaded.value = false
        
        queues.value = res.data.queueData
        if (res.data.currentId) {
          currentQueueId.value = res.data.currentId
        }
        
        isDataLoaded.value = wasLoaded
      } else {
        syncToCloud()
      }
    } catch (e) {
      console.warn('同步播放列表失败', e)
    }
  }

  // 🔥 核心修复：监听用户ID变化，安全加载数据 🔥
  watch(() => userStore.userInfo?.id, (newId) => {
    // 暂停自动保存
    isDataLoaded.value = false
    
    // 生成当前用户的 Key，必须与 getStorageKey 逻辑保持一致
    const uid = newId || 'guest'
    const uidKey = (k) => `${k}_${uid}`

    console.log(`[PlayerStore] Loading data for user: ${uid}`)

    try {
      // 1. 读取 LocalStorage
      const localQueues = localStorage.getItem(uidKey('player_queues'))
      const localId = localStorage.getItem(uidKey('player_active_id'))
      const localSong = localStorage.getItem(uidKey('player_song'))
      const localMode = localStorage.getItem(uidKey('player_mode'))

      // 2. 赋值 State
      if (localQueues) {
        queues.value = JSON.parse(localQueues)
      } else {
        // 如果是完全的新用户（本地无记录），保持默认初始化
        queues.value = [{ id: 'default', name: '默认列表', songs: [] }]
      }

      if (localId) currentQueueId.value = localId
      
      // 恢复歌曲信息
      if (localSong && localSong !== 'null' && localSong !== 'undefined') {
        currentSong.value = JSON.parse(localSong)
      } else {
        currentSong.value = null
      }
      
      if (localMode) playMode.value = Number(localMode)

    } catch (e) {
      console.error('[PlayerStore] Load local data error:', e)
    } finally {
      // 3. 允许自动保存
      isDataLoaded.value = true
      
      // 4. 尝试从云端拉取更新（如果已登录）
      if (newId) {
        initRemote()
      }
    }

  }, { immediate: true })


  // --- Actions: 队列管理 ---
  const switchQueue = (queueId) => {
    const target = queues.value.find(q => q.id === queueId)
    if (target) currentQueueId.value = queueId
  }

  const createQueueFromPlaylist = (playlistName, songs) => {
    const newId = `q_${Date.now()}`
    const newQueue = { id: newId, name: playlistName, songs: [...songs] }
    queues.value.unshift(newQueue)
    if (queues.value.length > 5) queues.value.pop()
    currentQueueId.value = newId
    if (songs.length > 0) playSong(songs[0])
  }

  const removeQueue = (queueId) => {
    if (queues.value.length <= 1) return
    const index = queues.value.findIndex(q => q.id === queueId)
    if (index > -1) {
      queues.value.splice(index, 1)
      if (currentQueueId.value === queueId) {
        currentQueueId.value = queues.value[0].id
      }
    }
  }

  const clearQueue = (queueId) => {
    const target = queues.value.find(q => q.id === queueId)
    if (target) {
      target.songs = []
      if (currentQueueId.value === queueId) {
        isPlaying.value = false
        currentTime.value = 0
      }
    }
  }

  // --- Actions: 播放控制 ---
  const playSong = (song) => {
    const list = playlist.value
    const exists = list.find(s => s.id === song.id)
    if (!exists) list.unshift(song)
    currentSong.value = song
    isPlaying.value = true
  }

  const playList = (list, index = 0) => {
    activeQueue.value.songs = [...list]
    if (list.length > 0) {
      currentSong.value = list[index]
      isPlaying.value = true
    }
  }

  const addToQueue = (song) => {
    const list = playlist.value
    const exists = list.find(s => s.id === song.id)
    if (!exists) list.push(song)
  }

  const removeSong = (index) => {
    const list = playlist.value
    const removingSong = list[index]
    const isPlayingCurrent = removingSong && currentSong.value && removingSong.id === currentSong.value.id
    
    list.splice(index, 1)

    if (list.length === 0) {
      isPlaying.value = false
      currentTime.value = 0
      return
    }

    if (isPlayingCurrent) {
      const nextIndex = index >= list.length ? 0 : index
      currentSong.value = list[nextIndex]
      isPlaying.value = true
    }
  }

  const togglePlay = () => {
    if (playlist.value.length === 0 && currentSong.value) {
      playlist.value.push(currentSong.value)
    }
    isPlaying.value = !isPlaying.value
  }

  const toggleMode = () => {
    playMode.value = (playMode.value + 1) % 3
  }

  const switchSong = (direction) => {
    const list = playlist.value
    if (!currentSong.value || list.length === 0) return
    if (list.length === 1) {
      currentTime.value = 0
      isPlaying.value = true
      return
    }
    const currentIndex = list.findIndex(s => s.id === currentSong.value.id)
    let nextIndex = 0
    if (playMode.value === 2) { 
      nextIndex = Math.floor(Math.random() * list.length)
    } else {
      nextIndex = (currentIndex + direction + list.length) % list.length
    }
    currentSong.value = list[nextIndex]
    isPlaying.value = true
    

  }

  const nextSong = () => switchSong(1)
  const prevSong = () => switchSong(-1)
  const updateTime = (t) => { currentTime.value = t }

  // --- Persistence (监听变化自动保存) ---

  // 1. 本地持久化 (实时)
  watch([queues, currentQueueId, currentSong, playMode], () => {
    // ⛔️ 如果数据还没加载完，绝对不要保存
    if (!isDataLoaded.value) return 

    // 🔥 修复：直接使用 getStorageKey 获取正确的键名
    localStorage.setItem(getStorageKey('player_queues'), JSON.stringify(queues.value))
    localStorage.setItem(getStorageKey('player_active_id'), currentQueueId.value)
    localStorage.setItem(getStorageKey('player_song'), JSON.stringify(currentSong.value))
    localStorage.setItem(getStorageKey('player_mode'), playMode.value)
  }, { deep: true })

  // 2. 云端同步 (防抖)
  const syncToCloud = debounce(async () => {
    if (!userStore.token || !isDataLoaded.value) return
    try {
      await syncRemoteQueues({
        queueData: queues.value,
        currentId: currentQueueId.value
      })
    } catch (e) {
      console.warn('同步失败', e)
    }
  }, 2000)

  watch([queues, currentQueueId], syncToCloud, { deep: true })

  // --- 监听歌曲变化与上报播放量 ---
  let playTimer = null

  watch(() => currentSong.value?.id, (newId) => {
    // 1. 切歌时，立即清除上一次的计时器（防止快速切歌导致刷数据）
    if (playTimer) {
      clearTimeout(playTimer)
      playTimer = null
    }

    if (newId) {
      // 2. 设置 5 秒倒计时
      playTimer = setTimeout(() => {
        // 3. 5秒后再次检查：当前播放的歌曲是否还是这一首，且正在播放中
        // (如果不加检查，用户切歌后，上一个定时器触发会给上一首歌计数，或者暂停了也计数)
        if (currentSong.value?.id === newId && isPlaying.value) {
          const userId = userStore.userInfo?.id || null
          console.log("UserID",userId);
          console.log("userStore.userInfo",userStore.userInfo);
          
          
          incrementSongPlayCount(newId,userId)
            .then(() => console.log(`[Player] 歌曲 ${newId} 播放量 +1`))
            .catch(e => console.warn('[Player] 播放量上报失败', e))
        }
      }, 5000) // 5000毫秒 = 5秒
    }
  })

  return {
    queues,
    currentQueueId,
    currentSong,
    isPlaying,
    currentTime,
    duration,
    showDetail,
    playMode,
    activeQueue,
    playlist,
    init: initRemote,
    switchQueue,
    createQueueFromPlaylist,
    removeQueue,
    clearQueue,
    playSong,
    playList,
    addToQueue,
    removeSong,
    togglePlay,
    toggleMode,
    nextSong,
    prevSong,
    updateTime
  }
})