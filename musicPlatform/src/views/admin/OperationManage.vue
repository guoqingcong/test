<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input
          v-model="query.title"
          placeholder="搜索标题"
          class="search-input"
          clearable
          @clear="fetchData"
          @keyup.enter="fetchData"
        >
          <template #prefix
            ><el-icon><Search /></el-icon
          ></template>
        </el-input>

        <el-select
          v-model="query.status"
          placeholder="状态"
          clearable
          style="width: 100px"
          @change="fetchData"
        >
          <el-option label="上架" :value="1" />
          <el-option label="下架" :value="0" />
        </el-select>

        <el-button type="primary" @click="fetchData">查询</el-button>
      </div>

      <div class="actions">
        <el-button type="primary" @click="handleOpenDialog(null)">
          <el-icon><Plus /></el-icon> 新增轮播图
        </el-button>
      </div>
    </div>

    <el-table :data="tableData" border stripe v-loading="loading">
      <el-table-column label="预览" width="220">
        <template #default="{ row }">
          <el-image
            :src="row.imageUrl"
            style="width: 180px; height: 80px; border-radius: 4px"
            fit="cover"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
          />
        </template>
      </el-table-column>

      <el-table-column prop="title" label="标题" min-width="150" />
      <el-table-column
        prop="linkUrl"
        label="跳转链接"
        min-width="200"
        show-overflow-tooltip
      />
      <el-table-column
        prop="sortOrder"
        label="权重"
        width="80"
        align="center"
        sortable
      />

      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-switch
            v-model="row.status"
            :active-value="1"
            :inactive-value="0"
            @change="handleStatusChange(row)"
          />
        </template>
      </el-table-column>

      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleOpenDialog(row)"
            >编辑</el-button
          >
          <el-button link type="danger" @click="handleDelete(row)"
            >删除</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchData"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑轮播图' : '新增轮播图'"
      width="500px"
      @close="resetForm"
    >
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="如：周杰伦新专辑首发" />
        </el-form-item>

        <el-form-item label="封面图片">
          <el-upload
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleFileChange"
          >
            <img
              v-if="previewUrl || form.imageUrl"
              :src="previewUrl || form.imageUrl"
              class="banner-preview"
            />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="tips">建议尺寸 800x300</div>
        </el-form-item>

        <el-form-item label="跳转链接">
          <el-input
            v-model="form.linkUrl"
            placeholder="http://... 或 内部路由"
          />
        </el-form-item>
        <el-form-item label="排序权重">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting"
          >确定</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
// 引入更新后的 API
import {
  getBannerList,
  addBanner,
  updateBanner,
  updateBannerStatus,
  deleteBanner,
  uploadFile,
} from '@/api/modules/admin'

const loading = ref(false)
const submitting = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)

const fileRaw = ref(null)
const previewUrl = ref('')

const query = reactive({
  title: '',
  status: null,
  page: 1,
  size: 10,
})

const form = reactive({
  id: null, // 关键：区分新增还是编辑
  title: '',
  imageUrl: '',
  linkUrl: '',
  sortOrder: 0,
})

// 1. 获取列表
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getBannerList(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

// 2. 状态切换 (上架/下架)
const handleStatusChange = async (row) => {
  try {
    await updateBannerStatus(row.id, row.status)
    ElMessage.success('状态已更新')
  } catch (e) {
    // 失败回滚
    row.status = row.status === 1 ? 0 : 1
  }
}

// 3. 打开弹窗 (解决：点击新增显示上一次内容)
const handleOpenDialog = (row = null) => {
  resetForm() // 🔥 关键：先清空
  if (row) {
    // 编辑模式：回显数据
    Object.assign(form, row)
  }
  // 新增模式：resetForm 已经清空了 id，所以 form.id 为 null
  dialogVisible.value = true
}

// 4. 重置表单
const resetForm = () => {
  form.id = null
  form.title = ''
  form.imageUrl = ''
  form.linkUrl = ''
  form.sortOrder = 0
  fileRaw.value = null
  previewUrl.value = ''
}

// 5. 文件选择
const handleFileChange = (file) => {
  fileRaw.value = file.raw
  previewUrl.value = URL.createObjectURL(file.raw)
}

// 6. 提交 (新增 + 编辑)
const submitForm = async () => {
  if (!fileRaw.value && !form.imageUrl) return ElMessage.warning('请选择图片')
  submitting.value = true

  try {
    // 如果有新图片，先上传
    if (fileRaw.value) {
      const res = await uploadFile(
        fileRaw.value,
        'cover',
        'banner',
        'home',
        form.title
      )
      form.imageUrl = res.data.url||res.data
    }

    if (form.id) {
      // 有ID -> 编辑更新
      await updateBanner(form)
      ElMessage.success('更新成功')
    } else {
      // 无ID -> 新增
      await addBanner(form)
      ElMessage.success('发布成功')
    }

    dialogVisible.value = false
    fetchData()
  } catch (e) {
    console.error(e)
  } finally {
    submitting.value = false
  }
}

// 7. 删除
const handleDelete = (row) => {
  ElMessageBox.confirm('确定删除该轮播图吗？', '提示', {
    type: 'warning',
  }).then(async () => {
    await deleteBanner(row.id)
    ElMessage.success('已删除')
    fetchData()
  })
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page {
  padding: 20px;
  background: #fff;
  min-height: 100%;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
}
.filters {
  display: flex;
  gap: 10px;
}
.search-input {
  width: 200px;
}
.banner-preview {
  width: 100%;
  height: 120px;
  object-fit: cover;
  border-radius: 4px;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100px;
  height: 100px;
  text-align: center;
  line-height: 100px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
}
.tips {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
