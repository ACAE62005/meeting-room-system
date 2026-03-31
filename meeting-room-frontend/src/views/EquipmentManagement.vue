<template>
  <div class="section-shell">
    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">设备管理</h2>
            <p class="card-subtitle">维护会议室设备信息，让推荐结果更贴合真实会议需求。</p>
          </div>
          <el-button type="primary" @click="openCreateDialog">新增设备</el-button>
        </div>
      </template>

      <div class="metric-strip">
        <div class="info-chip"><strong>当前页</strong> {{ pagination.current }}</div>
        <div class="info-chip"><strong>每页数量</strong> {{ pagination.size }}</div>
        <div class="info-chip"><strong>总记录</strong> {{ pagination.total }}</div>
      </div>

      <el-form label-position="top" :model="query" class="query-grid">
        <el-form-item label="会议室 ID">
          <el-input-number v-model="query.roomId" :min="1" :controls="false" placeholder="会议室 ID" />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="设备名称" clearable />
        </el-form-item>
      </el-form>

      <div class="toolbar-line toolbar-line--wrap query-actions">
        <div class="table-caption">可按会议室 ID 和设备名称检索，便于快速维护房间设备清单。</div>
        <div class="table-actions">
          <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="tableData" border style="margin-top: 16px">
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="roomId" label="会议室 ID" width="120" />
        <el-table-column prop="equipmentName" label="设备名称" min-width="220" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total"
          :current-page="pagination.current"
          :page-size="pagination.size"
          :page-sizes="[5, 10, 20, 50]"
          @current-change="handleCurrentChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="dialog-grid">
          <el-form-item label="会议室 ID" prop="roomId">
            <el-input-number v-model="form.roomId" :min="1" />
          </el-form-item>
          <el-form-item label="设备名称" prop="equipmentName">
            <el-input v-model="form.equipmentName" placeholder="请输入设备名称" />
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <div class="table-actions">
          <el-button @click="dialog.visible = false">取消</el-button>
          <el-button type="primary" :loading="dialog.submitting" @click="submitForm">确认</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminEquipment,
  deleteAdminEquipment,
  getAdminEquipmentPage,
  updateAdminEquipment
} from '../api/admin'

const loading = ref(false)
const tableData = ref([])
const formRef = ref()

const query = reactive({
  roomId: null,
  keyword: ''
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const dialog = reactive({
  visible: false,
  title: '新增设备',
  editingId: null,
  submitting: false
})

const form = reactive({
  roomId: 1,
  equipmentName: ''
})

const rules = {
  roomId: [{ required: true, message: '请输入会议室 ID', trigger: 'change' }],
  equipmentName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }]
}

const normalizePage = (data) => {
  if (Array.isArray(data)) {
    return { list: data, total: data.length }
  }
  const list = data?.records || data?.items || data?.list || []
  const total = data?.total ?? list.length
  return { list, total }
}

const loadTable = async () => {
  loading.value = true
  try {
    const res = await getAdminEquipmentPage({
      current: pagination.current,
      size: pagination.size,
      roomId: query.roomId,
      keyword: query.keyword
    })

    if (res.code !== 200) {
      ElMessage.error(res.message || '设备列表加载失败')
      return
    }

    const page = normalizePage(res.data)
    tableData.value = page.list
    pagination.total = page.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadTable()
}

const resetQuery = () => {
  query.roomId = null
  query.keyword = ''
  pagination.current = 1
  loadTable()
}

const handleCurrentChange = (current) => {
  pagination.current = current
  loadTable()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.current = 1
  loadTable()
}

const openCreateDialog = () => {
  dialog.title = '新增设备'
  dialog.editingId = null
  dialog.visible = true
}

const openEditDialog = (row) => {
  dialog.title = '编辑设备'
  dialog.editingId = row.id
  form.roomId = row.roomId
  form.equipmentName = row.equipmentName
  dialog.visible = true
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.roomId = 1
  form.equipmentName = ''
  dialog.editingId = null
}

const submitForm = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  dialog.submitting = true
  try {
    const payload = {
      roomId: form.roomId,
      equipmentName: form.equipmentName
    }

    const res = dialog.editingId
      ? await updateAdminEquipment(dialog.editingId, payload)
      : await createAdminEquipment(payload)

    if (res.code !== 200) {
      ElMessage.error(res.message || '操作失败')
      return
    }

    ElMessage.success(dialog.editingId ? '设备更新成功' : '设备创建成功')
    dialog.visible = false
    await loadTable()
  } finally {
    dialog.submitting = false
  }
}

const handleDelete = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `确定删除设备“${row.equipmentName}”吗？`,
    '删除确认',
    { type: 'warning' }
  ).catch(() => false)
  if (!confirmed) return

  const res = await deleteAdminEquipment(row.id)
  if (res.code !== 200) {
    ElMessage.error(res.message || '删除失败')
    return
  }

  ElMessage.success('设备删除成功')
  if (tableData.value.length === 1 && pagination.current > 1) {
    pagination.current -= 1
  }
  loadTable()
}

onMounted(loadTable)
</script>

<style scoped>
.section-title {
  font-size: clamp(1.25rem, 1.05rem + 0.4vw, 1.7rem);
}

.metric-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}

.query-grid,
.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 16px;
}

.query-actions {
  margin-top: 8px;
}

.table-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 768px) {
  .query-grid,
  .dialog-grid {
    grid-template-columns: 1fr;
  }
}
</style>
