<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="toolbar">
          <span class="title">Equipment Management</span>
          <el-button type="primary" @click="openCreateDialog">Create Equipment</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="Room ID">
          <el-input-number v-model="query.roomId" :min="1" :controls="false" placeholder="Room ID" />
        </el-form-item>
        <el-form-item label="Keyword">
          <el-input v-model="query.keyword" placeholder="Equipment name" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">Search</el-button>
          <el-button @click="resetQuery">Reset</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="roomId" label="Room ID" width="110" />
        <el-table-column prop="equipmentName" label="Equipment Name" min-width="220" />
        <el-table-column label="Actions" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)">Edit</el-button>
            <el-button link type="danger" @click="handleDelete(row)">Delete</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="500px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="Room ID" prop="roomId">
          <el-input-number v-model="form.roomId" :min="1" />
        </el-form-item>
        <el-form-item label="Name" prop="equipmentName">
          <el-input v-model="form.equipmentName" placeholder="Equipment name" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialog.visible = false">Cancel</el-button>
        <el-button type="primary" :loading="dialog.submitting" @click="submitForm">Confirm</el-button>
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
  title: 'Create Equipment',
  editingId: null,
  submitting: false
})

const form = reactive({
  roomId: 1,
  equipmentName: ''
})

const rules = {
  roomId: [{ required: true, message: 'Please input room ID', trigger: 'change' }],
  equipmentName: [{ required: true, message: 'Please input equipment name', trigger: 'blur' }]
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
      ElMessage.error(res.message || 'Failed to load equipments')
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
  dialog.title = 'Create Equipment'
  dialog.editingId = null
  dialog.visible = true
}

const openEditDialog = (row) => {
  dialog.title = 'Edit Equipment'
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
      ElMessage.error(res.message || 'Operation failed')
      return
    }

    ElMessage.success(dialog.editingId ? 'Equipment updated' : 'Equipment created')
    dialog.visible = false
    await loadTable()
  } finally {
    dialog.submitting = false
  }
}

const handleDelete = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `Delete equipment "${row.equipmentName}"?`,
    'Delete Confirmation',
    { type: 'warning' }
  ).catch(() => false)
  if (!confirmed) return

  const res = await deleteAdminEquipment(row.id)
  if (res.code !== 200) {
    ElMessage.error(res.message || 'Delete failed')
    return
  }

  ElMessage.success('Equipment deleted')
  if (tableData.value.length === 1 && pagination.current > 1) {
    pagination.current -= 1
  }
  loadTable()
}

onMounted(loadTable)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 16px;
  font-weight: 600;
}

.query-form {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
