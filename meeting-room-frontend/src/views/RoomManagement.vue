<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="toolbar">
          <span class="title">Room Management</span>
          <el-button type="primary" @click="openCreateDialog">Create Room</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="Keyword">
          <el-input v-model="query.keyword" placeholder="Room name / location" clearable />
        </el-form-item>
        <el-form-item label="Status">
          <el-select v-model="query.status" placeholder="All" clearable style="width: 140px">
            <el-option label="AVAILABLE" value="AVAILABLE" />
            <el-option label="UNAVAILABLE" value="UNAVAILABLE" />
            <el-option label="MAINTENANCE" value="MAINTENANCE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">Search</el-button>
          <el-button @click="resetQuery">Reset</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="Name" min-width="200" />
        <el-table-column prop="capacity" label="Capacity" width="100" />
        <el-table-column prop="location" label="Location" min-width="220" />
        <el-table-column label="Status" width="140">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="form.name" placeholder="Room name" />
        </el-form-item>
        <el-form-item label="Capacity" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="1000" />
        </el-form-item>
        <el-form-item label="Location" prop="location">
          <el-input v-model="form.location" placeholder="Room location" />
        </el-form-item>
        <el-form-item label="Status" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="AVAILABLE" value="AVAILABLE" />
            <el-option label="UNAVAILABLE" value="UNAVAILABLE" />
            <el-option label="MAINTENANCE" value="MAINTENANCE" />
          </el-select>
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
  createAdminRoom,
  deleteAdminRoom,
  getAdminRoomPage,
  updateAdminRoom
} from '../api/admin'

const loading = ref(false)
const tableData = ref([])
const formRef = ref()

const query = reactive({
  keyword: '',
  status: ''
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const dialog = reactive({
  visible: false,
  title: 'Create Room',
  editingId: null,
  submitting: false
})

const form = reactive({
  name: '',
  capacity: 10,
  location: '',
  status: 'AVAILABLE'
})

const rules = {
  name: [{ required: true, message: 'Please input room name', trigger: 'blur' }],
  capacity: [{ required: true, message: 'Please input capacity', trigger: 'change' }],
  location: [{ required: true, message: 'Please input location', trigger: 'blur' }],
  status: [{ required: true, message: 'Please select status', trigger: 'change' }]
}

const normalizePage = (data) => {
  if (Array.isArray(data)) {
    return {
      list: data,
      total: data.length
    }
  }

  const list = data?.records || data?.items || data?.list || []
  const total = data?.total ?? list.length
  return { list, total }
}

const loadTable = async () => {
  loading.value = true
  try {
    const res = await getAdminRoomPage({
      current: pagination.current,
      size: pagination.size,
      keyword: query.keyword,
      status: query.status
    })

    if (res.code !== 200) {
      ElMessage.error(res.message || 'Failed to load rooms')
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
  query.keyword = ''
  query.status = ''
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
  dialog.title = 'Create Room'
  dialog.editingId = null
  dialog.visible = true
}

const openEditDialog = (row) => {
  dialog.title = 'Edit Room'
  dialog.editingId = row.id
  form.name = row.name
  form.capacity = row.capacity
  form.location = row.location
  form.status = row.status
  dialog.visible = true
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.name = ''
  form.capacity = 10
  form.location = ''
  form.status = 'AVAILABLE'
  dialog.editingId = null
}

const submitForm = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  dialog.submitting = true
  try {
    const payload = {
      name: form.name,
      capacity: form.capacity,
      location: form.location,
      status: form.status
    }

    const res = dialog.editingId
      ? await updateAdminRoom(dialog.editingId, payload)
      : await createAdminRoom(payload)

    if (res.code !== 200) {
      ElMessage.error(res.message || 'Operation failed')
      return
    }

    ElMessage.success(dialog.editingId ? 'Room updated' : 'Room created')
    dialog.visible = false
    await loadTable()
  } finally {
    dialog.submitting = false
  }
}

const handleDelete = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `Delete room "${row.name}"?`,
    'Delete Confirmation',
    { type: 'warning' }
  ).catch(() => false)

  if (!confirmed) return

  const res = await deleteAdminRoom(row.id)
  if (res.code !== 200) {
    ElMessage.error(res.message || 'Delete failed')
    return
  }

  ElMessage.success('Room deleted')
  if (tableData.value.length === 1 && pagination.current > 1) {
    pagination.current -= 1
  }
  loadTable()
}

const statusTagType = (status) => {
  if (status === 'AVAILABLE') return 'success'
  if (status === 'UNAVAILABLE') return 'warning'
  return 'info'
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
