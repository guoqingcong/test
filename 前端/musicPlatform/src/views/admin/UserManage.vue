<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input 
          v-model="query.nickname" 
          placeholder="搜索昵称" 
          class="search-input" 
          clearable 
          @clear="fetchData"
          @keyup.enter="fetchData"
        />
        <el-input 
          v-model="query.contact" 
          placeholder="搜索邮箱或手机号" 
          class="search-input" 
          clearable 
          @clear="fetchData"
          @keyup.enter="fetchData"
        />
        <el-select v-model="query.status" placeholder="状态" clearable style="width: 100px" @change="fetchData">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="fetchData">查询</el-button>
        <el-button type="success" plain @click="handleExport">
  <el-icon><Download /></el-icon> 导出用户
</el-button>
      </div>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" sortable />
      
      <el-table-column label="头像" width="80">
        <template #default="{ row }">
          <el-avatar :src="row.avatar || 'default_avatar.png'" />
        </template>
      </el-table-column>

      <el-table-column prop="nickname" label="昵称" width="150" />

      <el-table-column label="性别" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.gender === 1" type="primary" size="small">男</el-tag>
          <el-tag v-else-if="row.gender === 0" type="danger" size="small">女</el-tag>
          <el-tag v-else type="info" size="small">保密</el-tag>
        </template>
      </el-table-column>

      <el-table-column label="账号信息" min-width="220">
        <template #default="{ row }">
          <div v-if="row.email"><el-icon><Message /></el-icon> {{ row.email }}</div>
          <div v-if="row.phone"><el-icon><Iphone /></el-icon> {{ row.phone }}</div>
        </template>
      </el-table-column>

      <el-table-column prop="createTime" label="注册时间" width="180" />

      <el-table-column label="操作" min-width="150" align="center" fixed="right">
        <template #default="{ row }">
          <el-switch
            v-model="row.status"
            :active-value="1"
            :inactive-value="0"
            active-text="正常"
            inactive-text="禁用"
            inline-prompt
            style="--el-switch-on-color: #13ce66; --el-switch-off-color: #ff4949"
            @change="handleStatusChange(row)"
          />
          <el-button 
            type="primary" 
            link 
            icon="Key" 
            size="small"
            @click="handleResetPassword(row)"
          >
            重置密码
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="fetchData"
        @current-change="fetchData"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Message, Iphone } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import { getUserList, updateUserStatus,resetUserPassword,exportUsers, } from '@/api/modules/admin'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const query = reactive({
  nickname: '',
  contact: '',
  status: null,
  page: 1,
  size: 10
})

// 获取用户列表
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getUserList(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}


const handleExport = async () => {
  const loadingInstance = ElLoading.service({ text: '正在导出...', background: 'rgba(0,0,0,0.7)' })
  try {
    const blobData = await exportUsers()
    const url = window.URL.createObjectURL(new Blob([blobData]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', `用户报表_${new Date().toLocaleDateString()}.xlsx`)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
  } finally {
    loadingInstance.close()
  }
}

// 修改状态 (封号/解封)
const handleStatusChange = (row) => {
  const actionName = row.status === 1 ? '解封' : '封禁'
  const actionTip = row.status === 1 ? '该用户将恢复正常访问权限' : '该用户将被强制下线且无法登录'
  
  // 1. 先把开关状态改回去，等用户确认后再改
  // 这是一个常见的 UI 技巧，防止误操作
  const originalStatus = row.status === 1 ? 0 : 1
  row.status = originalStatus

  ElMessageBox.confirm(
    `${actionTip}，确定要${actionName}用户“${row.nickname}”吗？`,
    '安全警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    // 用户确认，发送请求
    const newStatus = originalStatus === 1 ? 0 : 1
    try {
      await updateUserStatus(row.id, newStatus)
      row.status = newStatus // 更新 UI
      ElMessage.success(`${actionName}成功`)
    } catch (e) {
      // 失败不做处理，UI 保持原样
    }
  }).catch(() => {
    // 用户取消，什么都不做
  })
}

// 重置密码逻辑
const handleResetPassword = (row) => {
  ElMessageBox.prompt(`请输入用户【${row.nickname}】的新密码`, '重置密码', {
    confirmButtonText: '确定重置',
    cancelButtonText: '取消',
    inputPattern: /^.{6,20}$/, // 正则校验：6-20位任意字符
    inputErrorMessage: '密码长度需在6-20位之间',
    inputType: 'password', // 输入框类型为密码，显示星号
    inputPlaceholder: '请输入新密码'
  }).then(async ({ value }) => {
    // 用户点击确定，value 为输入的新密码
    try {
      await resetUserPassword(row.id, value)
      ElMessage.success('密码重置成功')
    } catch (e) {
      // 错误处理交由拦截器
    }
  }).catch(() => {
    // 用户点击取消，不做处理
  })
}

onMounted(() => fetchData())
</script>

<style scoped>
.admin-page { padding: 20px; background: #fff; min-height: 100%; }
.toolbar { display: flex; justify-content: space-between; margin-bottom: 20px; }
.filters { display: flex; gap: 10px; }
.search-input { width: 200px; }
.pagination { margin-top: 20px; display: flex; justify-content: flex-end; }
</style>