<template>
  <el-dialog 
    v-model="visible" 
    title="编辑歌单信息" 
    width="720px" 
    :close-on-click-modal="false"
    append-to-body
    class="playlist-info-edit-dialog"
  >
    <div class="edit-layout">
      <div class="form-section">
        <el-form label-position="top" :model="form">
          <el-form-item label="歌单名" required>
            <el-input v-model="form.title" maxlength="40" show-word-limit />
          </el-form-item>
          
          <el-form-item label="标签选择">
            <div class="tags-selection-area">
              <div v-for="cat in categories" :key="cat.name" class="tag-category-row">
                <div class="category-label">{{ cat.name }}：</div>
                <div class="category-tags">
                  <span 
                    v-for="tag in cat.tags" 
                    :key="tag"
                    class="tag-checkable-item"
                    :class="{ active: isTagSelected(cat.name, tag) }"
                    @click="toggleTag(cat.name, tag)"
                  >
                    {{ tag }}
                  </span>
                </div>
              </div>
            </div>
          </el-form-item>
          
          <el-form-item label="介绍">
            <el-input 
              v-model="form.description" 
              type="textarea" 
              :rows="4" 
              maxlength="1000" 
              show-word-limit 
              placeholder="请输入歌单介绍"
            />
          </el-form-item>
        </el-form>
      </div>

      <div class="cover-section">
        <div class="cover-label">歌单封面</div>
        <div class="cover-wrapper">
          <img :src="form.cover || 'default_cover.png'" class="current-cover" />
          <div class="upload-mask" @click="triggerSelect">
            <span class="edit-text">编辑封面</span>
          </div>
        </div>
        <div class="tip-text">支持 jpg/png/bmp，5M以内</div>
      </div>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="submit">保存</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { updatePlaylist } from '@/api/modules/client'
import { PLAYLIST_CATEGORIES } from '@/utils/constants' // 引入分类常量

const emit = defineEmits(['refresh', 'edit-cover'])

const visible = ref(false)
const loading = ref(false)
const categories = PLAYLIST_CATEGORIES

// 表单数据
const form = reactive({
  id: null,
  title: '',
  description: '',
  cover: '',
  // tags 结构示例: { '语种': ['华语'], '风格': ['流行', '电子'] }
  tags: {} 
})

// // 判断标签是否已选中
// const isTagSelected = (catName, tag) => {
//   return form.tags[catName] && form.tags[catName].includes(tag)
// }

// 判断标签是否已选中
const isTagSelected = (catName, tag) => {
  // 加上 ?. 和 || 判断，防止报错
  const tagsInCategory = form.tags[catName]
  return tagsInCategory && tagsInCategory.includes(tag)
}

// // 切换标签选中状态
// const toggleTag = (catName, tag) => {
//   // 如果该分类数组不存在，先初始化
//   if (!form.tags[catName]) {
//     form.tags[catName] = []
//   }
  
//   const index = form.tags[catName].indexOf(tag)
//   if (index > -1) {
//     // 已存在，移除
//     form.tags[catName].splice(index, 1)
//   } else {
//     // 限制逻辑（可选）：比如限制总共只能选 5 个，或者每个分类限制 3 个
//     // 这里暂时不做严格限制，或者你可以加一个总数判断
//     // let total = 0;
//     // Object.values(form.tags).forEach(arr => total += arr.length);
//     // if(total >= 5) return ElMessage.warning('最多只能选择5个标签');

//     form.tags[catName].push(tag)
//   }
// }


// 切换标签选中状态（修改版：每个分类下单选）
const toggleTag = (catName, tag) => {
  // 1. 确保该分类的数组已初始化
  if (!form.tags[catName]) {
    form.tags[catName] = []
  }

  // 2. 获取当前分类已选的标签列表
  const currentCategoryTags = form.tags[catName]

  // 3. 判断当前点击的标签是否已经选中
  if (currentCategoryTags.includes(tag)) {
    // A. 如果已选中，再次点击则取消选中（清空）
    // 如果你希望“必选一个”，可以注释掉下面这行
    form.tags[catName] = [] 
  } else {
    // B. 如果未选中，直接覆盖整个数组，只保留当前这一个
    // 这实现了“单选”效果：点击新的，旧的就被替换了
    form.tags[catName] = [tag]
  }
}

// // 打开弹窗，初始化数据
// const open = async (playlist) => {
//   if (!playlist) return
//   form.id = playlist.id
//   form.title = playlist.title || ''
//   form.description = playlist.description || ''
//   form.cover = playlist.cover || ''
  
//   // 初始化 Tags 结构
//   form.tags = {} 
//   categories.forEach(cat => {
//     form.tags[cat.name] = []
//   })

//   // 数据回显逻辑
//   // 假设后端传回来的 playlist.tags 是一个 JSON 对象 (Map)
//   // 如果后端传的是 JSON 字符串，需要 JSON.parse(playlist.tags)
//   let originTags = playlist.tags
  
//   // 容错处理：如果是字符串，尝试解析
//   if (typeof originTags === 'string') {
//     try {
//       originTags = JSON.parse(originTags)
//     } catch (e) {
//       originTags = {} 
//     }
//   }

//   // 这里的处理取决于你的后端存的是什么格式：
//   // 情况A：存的是 {"风格": ["流行"], "语种": ["华语"]} (推荐)
//   if (originTags && typeof originTags === 'object' && !Array.isArray(originTags)) {
//       // 深度拷贝一下，避免引用问题
//       form.tags = JSON.parse(JSON.stringify(originTags))
//   }
//   // 情况B：存的是 ["流行", "华语"] 这种扁平数组
//   else if (Array.isArray(originTags)) {
//       // 需要反向查找标签属于哪个分类
//       originTags.forEach(tag => {
//           for (const cat of categories) {
//               if (cat.tags.includes(tag)) {
//                    if (!form.tags[cat.name]) form.tags[cat.name] = []
//                    form.tags[cat.name].push(tag)
//                    break;
//               }
//           }
//       })
//   }
  
//   visible.value = true
// }


// 打开弹窗，初始化数据
const open = async (playlist) => {
  if (!playlist) return
  form.id = playlist.id
  form.title = playlist.title || ''
  form.description = playlist.description || ''
  form.cover = playlist.cover || ''
  

  // 1. 🔥🔥🔥 关键步骤：先构造一个完整的空结构 🔥🔥🔥
  // 必须确保每个分类（如"语种"、"风格"）在 form.tags 里都有 key，且值为空数组
  // 否则 isTagSelected 访问 form.tags['风格'] 会报 undefined 或找不到
  const initializedTags = {}
  categories.forEach(cat => {
    initializedTags[cat.name] = []
  })

  // 2. 获取后端传来的原始标签数据
  let originTags = playlist.tags
  

  // 3. 容错处理：如果是 JSON 字符串，先转成对象
  if (typeof originTags === 'string') {
    try {
      // 只有非空字符串才解析
      if (originTags.trim()) {
        originTags = JSON.parse(originTags)
      } else {
        originTags = {}
      }
    } catch (e) {
      console.warn('标签解析失败，重置为空', e)
      originTags = {}
    }
  }

  // 4. 数据合并回显
  if (originTags) {
    // 情况 A：标准的新格式对象 { "语种": ["华语"], ... }
    if (typeof originTags === 'object' && !Array.isArray(originTags)) {
      for (const key in originTags) {
        // 只接收我们认识的分类（防止脏数据）
        if (initializedTags.hasOwnProperty(key)) {
          initializedTags[key] = originTags[key]
        }
      }
    } 
    // 情况 B：兼容旧数据的扁平数组 ["华语", "流行"]
    else if (Array.isArray(originTags)) {
      originTags.forEach(tag => {
        // 遍历所有分类，看这个 tag 属于谁
        for (const cat of categories) {
          if (cat.tags.includes(tag)) {
            // 找到了归属，放入对应分类
            // 注意：为了配合你的“单选”逻辑，如果你希望旧数据也强制单选，这里可以判断一下 length
            if (!initializedTags[cat.name].includes(tag)) {
                initializedTags[cat.name].push(tag)
            }
            break // 找到就跳出当前分类循环
          }
        }
      })
    }
  }

  // 5. 将处理好的数据赋值给 form
  form.tags = initializedTags
  
  visible.value = true
}

// 提交
const submit = async () => {
  if (!form.title.trim()) return ElMessage.warning('歌单名不能为空')
  
  loading.value = true
  try {
    // 提交前，可以在这里把 form.tags 清理一下，比如去掉空数组的分类
    // const cleanTags = {}
    // for(const key in form.tags) {
    //    if(form.tags[key].length > 0) cleanTags[key] = form.tags[key]
    // }

    await updatePlaylist({
      id: form.id,
      title: form.title,
      description: form.description,
      // 直接提交对象，让后端转成 JSON 存入 JSON 字段
      tags: form.tags 
    })
    ElMessage.success('保存成功')
    visible.value = false
    emit('refresh')
  } catch (e) {
    console.error(e)
    ElMessage.error(e.message || '保存失败')
  } finally {
    loading.value = false
  }
}

const triggerSelect = () => {
  emit('edit-cover', form.id)
}

const updateCoverPreview = (newUrl) => {
  form.cover = newUrl
}

defineExpose({ open, updateCoverPreview })
</script>

<style scoped>
/* 保持原有的布局样式... */
.playlist-info-edit-dialog :deep(.el-dialog__body) {
  padding: 0;
}
.edit-layout {
  display: flex;
  padding: 30px 40px;
}
.form-section {
  flex: 1;
  margin-right: 40px;
  border-right: 1px solid #f2f2f2;
  padding-right: 40px;
}
.cover-section {
  width: 200px;
  display: flex;
  flex-direction: column;
}
.cover-label {
  font-size: 14px;
  color: #333;
  margin-bottom: 10px;
  font-weight: bold;
}
.cover-wrapper {
  width: 160px;
  height: 160px;
  position: relative;
  border-radius: 4px;
  overflow: hidden;
  border: 1px solid #e5e5e5;
  background: #f9f9f9;
}
.current-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.upload-mask {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 28px;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.edit-text {
  color: #fff;
  font-size: 12px;
}
.tip-text {
  font-size: 12px;
  color: #999;
  margin-top: 10px;
}

/* --- 新增：标签选择区域样式 --- */
.tags-selection-area {
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 10px;
  background-color: #fafafa;
  max-height: 250px;
  overflow-y: auto; /* 内容过多时滚动 */
}

.tag-category-row {
  margin-bottom: 12px;
  display: flex;
  align-items: flex-start;
}

.category-label {
  font-size: 13px;
  font-weight: bold;
  color: #606266;
  width: 50px; /* 固定宽度对齐 */
  margin-top: 4px;
  flex-shrink: 0;
}

.category-tags {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-checkable-item {
  font-size: 12px;
  padding: 2px 10px;
  border-radius: 12px;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  color: #606266;
  background: #fff;
  transition: all 0.2s;
  user-select: none;
}

.tag-checkable-item:hover {
  color: #c20c0c;
  border-color: #c20c0c;
}

/* 选中状态：模仿网易云风格的红色 */
.tag-checkable-item.active {
  background-color: #c20c0c;
  border-color: #c20c0c;
  color: #fff;
}
</style>