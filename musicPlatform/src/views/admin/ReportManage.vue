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
          <el-tag>{{ ['歌曲', '用户', '评论'][row.type] }}</el-tag>
          <span style="margin-left: 5px">ID: {{ row.targetId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" width="150" />
      <el-table-column
        prop="description"
        label="详细描述"
        show-overflow-tooltip
      />
      <el-table-column prop="reporterName" label="举报人" width="120" />

      <el-table-column label="操作" width="200" v-if="status === 0">
        <template #default="{ row }">
          <el-button type="success" size="small" @click="handleAudit(row, 1)"
            >处罚/生效</el-button
          >
          <el-button type="info" size="small" @click="handleAudit(row, 2)"
            >忽略</el-button
          >
        </template>
      </el-table-column>
      <el-table-column prop="handleRemark" label="处理结果" v-else />
    </el-table>
  </div>

  <el-dialog
    v-model="auditVisible"
    :title="auditForm.status === 1 ? '违规处罚确认' : '忽略举报确认'"
    width="450px"
  >
    <el-form :model="auditForm" label-width="80px">
      <el-form-item label="处理备注">
        <el-input
          v-model="auditForm.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入详细处理理由..."
        />
        <div class="keyword-container">
          <span class="kw-label">常用快捷键：</span>
          <el-tag
            v-for="kw in currentKeywords"
            :key="kw"
            class="kw-tag"
            size="small"
            effect="plain"
            @click="auditForm.remark = kw"
          >
            {{ kw }}
          </el-tag>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="auditVisible = false">取消</el-button>
      <el-button
        :type="auditForm.status === 1 ? 'danger' : 'primary'"
        @click="confirmAudit"
        :loading="submitting"
      >
        确认执行
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, onMounted, computed, reactive } from 'vue'
import { getReportList, handleReport } from '@/api/modules/admin'
import { ElMessageBox, ElMessage } from 'element-plus'

const status = ref(0)
const tableData = ref([])

const auditVisible = ref(false)
const submitting = ref(false)
const auditForm = reactive({
  id: null,
  status: null,
  remark: '',
})

const fetchData = async () => {
  const res = await getReportList({ status: status.value, page: 1, size: 50 })
  tableData.value = res.data.records
}

// const handle = (row, actionStatus) => {
//   ElMessageBox.prompt('请输入处理备注', '处理举报', {
//     confirmButtonText: '确定',
//     cancelButtonText: '取消',
//   }).then(async ({ value }) => {
//     await handleReport(row.id, actionStatus, value || '管理员操作')
//     ElMessage.success('已处理')
//     fetchData()
//   })
// }

// 定义两组不同的关键词
const punishKeywords = [
  '涉及谩骂攻击',
  '色情低俗内容',
  '版权侵权违规',
  '恶意广告营销',
  '政治敏感言论',
]
const ignoreKeywords = [
  '不构成违规',
  '证据不足',
  '恶意举报/报复',
  '内容已修改',
  '无法核实',
]

// 根据当前操作类型动态切换显示的关键词
const currentKeywords = computed(() => {
  return auditForm.status === 1 ? punishKeywords : ignoreKeywords
})

// 修改原有的 handleAudit 方法
const handleAudit = (row, status) => {
  auditForm.id = row.id
  auditForm.status = status
  auditForm.remark = '' // 开启时重置备注
  auditVisible.value = true
}

// 提交处理请求
const confirmAudit = async () => {
  if (!auditForm.remark) return ElMessage.warning('请填写处理备注')

  submitting.value = true
  try {
    // 调用 API 接口
    const res = await handleReport(
      auditForm.id,
      auditForm.status,
      auditForm.remark
    )

    if (res.code === 200) {
      ElMessage.success(res.data || '操作成功')
      auditVisible.value = false
      fetchData() // 刷新列表
    }
  } catch (e) {
    ElMessage.error('处理失败')
  } finally {
    submitting.value = false
  }
}
onMounted(fetchData)
</script>
<style scoped>
.keyword-container {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  line-height: 1.5;
}

.kw-label {
  font-size: 12px;
  color: #909399;
  width: 100%;
  margin-bottom: 4px;
}

.kw-tag {
  cursor: pointer;
  user-select: none;
}

.kw-tag:hover {
  background-color: var(--el-color-primary-light-9);
  border-color: var(--el-color-primary);
}

/* 优化表格中标签与 ID 的显示 */
.el-tag {
  text-transform: capitalize;
}
</style>
