<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input 
          v-model="query.adminName" 
          placeholder="操作人姓名" 
          class="search-input" 
          clearable 
          @clear="fetchData"
          @keyup.enter="fetchData"
        />
        <el-select v-model="query.module" placeholder="操作模块" clearable @change="fetchData">
          <el-option label="歌曲管理" value="歌曲管理" />
          <el-option label="用户管理" value="用户管理" />
          <el-option label="歌手管理" value="歌手管理" />
        </el-select>
        <el-button type="primary" @click="fetchData">查询</el-button>
      </div>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="adminName" label="操作人" width="120">
        <template #default="{ row }">
          <el-tag effect="plain" type="info">{{ row.adminName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="module" label="功能模块" width="120" />
      <el-table-column prop="operation" label="操作内容" min-width="150" />
      <el-table-column prop="ip" label="IP地址" width="140" />
      <el-table-column prop="createTime" label="操作时间" min-width="100" />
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
import { getLogList } from '@/api/modules/admin'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)

const query = reactive({
  adminName: '',
  module: '',
  page: 1,
  size: 10
})

const fetchData = async () => {
  loading.value = true
  console.log(query);
  
  try {
    const res = await getLogList(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(() => fetchData())
</script>

<style scoped>
.admin-page { padding: 20px; background: #fff; min-height: 100%; }
.toolbar { display: flex; margin-bottom: 20px; }
.filters { display: flex; gap: 10px; }
.search-input { width: 200px; }
.pagination { margin-top: 20px; display: flex; justify-content: flex-end; }
</style>