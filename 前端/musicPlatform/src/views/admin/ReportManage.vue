<template>
  <div class="admin-page">
    <el-tabs v-model="status" @tab-change="fetchData">
      <el-tab-pane label="待处理" :name="0"></el-tab-pane>
      <el-tab-pane label="已处理" :name="1"></el-tab-pane>
      <el-tab-pane label="已忽略" :name="2"></el-tab-pane>
    </el-tabs>

    <el-table :data="tableData" border stripe>
      <el-table-column prop="createTime" label="举报时间" width="180" />
      <el-table-column label="举报对象" width="120">
        <template #default="{ row }">
          <el-tag>{{ ['歌曲','用户','评论'][row.type] }}</el-tag>
          <span style="margin-left: 5px">ID: {{ row.targetId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" width="150" />
      <el-table-column prop="description" label="详细描述" show-overflow-tooltip />
      <el-table-column prop="reporterName" label="举报人" width="120" />
      
      <el-table-column label="操作" width="200" v-if="status === 0">
        <template #default="{ row }">
          <el-button type="success" size="small" @click="handle(row, 1)">处罚/生效</el-button>
          <el-button type="info" size="small" @click="handle(row, 2)">忽略</el-button>
        </template>
      </el-table-column>
      <el-table-column prop="handleRemark" label="处理结果" v-else />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getReportList, handleReport } from '@/api/modules/admin'
import { ElMessageBox, ElMessage } from 'element-plus'

const status = ref(0)
const tableData = ref([])

const fetchData = async () => {
  const res = await getReportList({ status: status.value, page: 1, size: 50 })
  tableData.value = res.data.records
}

const handle = (row, actionStatus) => {
  ElMessageBox.prompt('请输入处理备注', '处理举报', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
  }).then(async ({ value }) => {
    await handleReport(row.id, actionStatus, value || '管理员操作')
    ElMessage.success('已处理')
    fetchData()
  })
}

onMounted(fetchData)
</script>