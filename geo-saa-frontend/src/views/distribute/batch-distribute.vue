<template>
  <div class="batch-distribute">
    <el-row :gutter="20">
      <!-- 左侧：内容编辑 -->
      <el-col :xs="24" :lg="14">
        <el-card shadow="hover" class="content-card">
          <template #header>
            <div class="card-header">
              <span>内容编辑</span>
              <el-tag type="info" size="small">支持 Markdown</el-tag>
            </div>
          </template>
          <el-form :model="contentForm" label-width="80px">
            <el-form-item label="标题" required>
              <el-input
                v-model="contentForm.title"
                placeholder="请输入内容标题"
                maxlength="100"
                show-word-limit
              />
            </el-form-item>
            <el-form-item label="标签">
              <el-input
                v-model="contentForm.tags"
                placeholder="多个标签用逗号分隔，如：GEO,AAO,SEO"
              />
            </el-form-item>
            <el-form-item label="正文" required>
              <el-input
                v-model="contentForm.content"
                type="textarea"
                :rows="12"
                placeholder="请输入内容正文，支持 Markdown 格式..."
              />
            </el-form-item>
            <el-form-item label="定时发布">
              <el-date-picker
                v-model="contentForm.scheduledTime"
                type="datetime"
                placeholder="不选则立即发布"
                style="width: 100%"
              />
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <!-- 右侧：平台选择 -->
      <el-col :xs="24" :lg="10">
        <el-card shadow="hover" class="platform-card">
          <template #header>
            <div class="card-header">
              <span>选择分发平台</span>
              <el-tag type="success" size="small">已选 {{ selectedPlatforms.length }} 个</el-tag>
            </div>
          </template>
          <div class="platform-groups">
            <div v-for="group in platformGroups" :key="group.category" class="platform-group">
              <div class="group-title">
                <span>{{ group.category }}</span>
                <el-checkbox
                  :model-value="isGroupAllSelected(group.platforms)"
                  @change="toggleGroup(group.platforms, $event)"
                >全选</el-checkbox>
              </div>
              <div class="platform-list">
                <el-checkbox
                  v-for="p in group.platforms"
                  :key="p.code"
                  :model-value="selectedPlatforms.includes(p.code)"
                  @change="togglePlatform(p.code)"
                  class="platform-item"
                >
                  <span class="platform-name">{{ p.name }}</span>
                  <el-tag v-if="p.apiSupported" type="success" size="small" class="api-tag">API</el-tag>
                  <el-tag v-else type="info" size="small" class="api-tag">手动</el-tag>
                </el-checkbox>
              </div>
            </div>
          </div>
          <div class="action-buttons">
            <el-button type="primary" size="large" @click="handlePreview" :loading="previewing" :disabled="selectedPlatforms.length === 0">
              预览适配效果
            </el-button>
            <el-button type="success" size="large" @click="handleDistribute" :loading="distributing" :disabled="!canDistribute">
              一键分发 ({{ selectedPlatforms.length }})
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 内容预览弹窗 -->
    <el-dialog v-model="previewVisible" title="内容适配预览" width="80%" top="5vh">
      <el-tabs v-model="activePreviewTab">
        <el-tab-pane v-for="p in previewPlatforms" :key="p.code" :label="p.name">
          <div class="preview-content">
            <h3>{{ previewData[p.code]?.title }}</h3>
            <div class="preview-meta">
              <el-tag size="small">标签: {{ previewData[p.code]?.tags || '无' }}</el-tag>
              <el-tag size="small" type="info">摘要: {{ previewData[p.code]?.summary?.substring(0, 50) }}...</el-tag>
            </div>
            <div class="preview-body" v-html="renderMarkdown(previewData[p.code]?.content || '')"></div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 分发结果弹窗 -->
    <el-dialog v-model="resultVisible" title="分发结果" width="600px">
      <div class="result-summary">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="批量ID">{{ distributeResult.batchId }}</el-descriptions-item>
          <el-descriptions-item label="总平台数">{{ distributeResult.totalPlatforms }}</el-descriptions-item>
          <el-descriptions-item label="成功">{{ distributeResult.successCount }}</el-descriptions-item>
          <el-descriptions-item label="失败">{{ distributeResult.failCount }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <el-table :data="distributeResult.tasks" style="margin-top: 16px">
        <el-table-column prop="platformName" label="平台" width="120" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'" size="small">
              {{ row.success ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adaptedTitle" label="适配标题" show-overflow-tooltip />
        <el-table-column prop="error" label="错误信息" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getPlatforms, previewAdapt, batchDistribute } from '@/api/distribute'

const contentForm = ref({
  title: '',
  content: '',
  tags: '',
  scheduledTime: null
})

const allPlatforms = ref([])
const selectedPlatforms = ref([])
const previewVisible = ref(false)
const previewing = ref(false)
const previewData = ref({})
const activePreviewTab = ref('')
const resultVisible = ref(false)
const distributing = ref(false)
const distributeResult = ref({})

const platformGroups = computed(() => {
  const groups = {}
  allPlatforms.value.forEach(p => {
    if (!groups[p.category]) {
      groups[p.category] = { category: p.category, platforms: [] }
    }
    groups[p.category].platforms.push(p)
  })
  return Object.values(groups)
})

const previewPlatforms = computed(() => {
  return allPlatforms.value.filter(p => selectedPlatforms.value.includes(p.code))
})

const canDistribute = computed(() => {
  return contentForm.value.title && contentForm.value.content && selectedPlatforms.value.length > 0
})

onMounted(() => {
  loadPlatforms()
})

async function loadPlatforms() {
  try {
    const res = await getPlatforms()
    allPlatforms.value = res.data || []
  } catch (e) {
    ElMessage.error('加载平台列表失败')
  }
}

function togglePlatform(code) {
  const idx = selectedPlatforms.value.indexOf(code)
  if (idx > -1) {
    selectedPlatforms.value.splice(idx, 1)
  } else {
    selectedPlatforms.value.push(code)
  }
}

function isGroupAllSelected(platforms) {
  return platforms.every(p => selectedPlatforms.value.includes(p.code))
}

function toggleGroup(platforms, checked) {
  platforms.forEach(p => {
    const idx = selectedPlatforms.value.indexOf(p.code)
    if (checked && idx === -1) {
      selectedPlatforms.value.push(p.code)
    } else if (!checked && idx > -1) {
      selectedPlatforms.value.splice(idx, 1)
    }
  })
}

async function handlePreview() {
  if (selectedPlatforms.value.length === 0) {
    ElMessage.warning('请至少选择一个平台')
    return
  }
  previewing.value = true
  try {
    const res = await previewAdapt({
      title: contentForm.value.title,
      content: contentForm.value.content,
      tags: contentForm.value.tags,
      platforms: selectedPlatforms.value
    })
    previewData.value = res.data || {}
    activePreviewTab.value = selectedPlatforms.value[0]
    previewVisible.value = true
  } catch (e) {
    ElMessage.error('预览失败')
  } finally {
    previewing.value = false
  }
}

async function handleDistribute() {
  if (!canDistribute.value) {
    ElMessage.warning('请填写标题、正文并选择平台')
    return
  }
  distributing.value = true
  try {
    const res = await batchDistribute({
      title: contentForm.value.title,
      content: contentForm.value.content,
      tags: contentForm.value.tags,
      platforms: selectedPlatforms.value,
      scheduledTime: contentForm.value.scheduledTime
    })
    distributeResult.value = res.data || {}
    resultVisible.value = true
    ElMessage.success(`分发任务创建成功：${distributeResult.value.successCount}个平台`)
  } catch (e) {
    ElMessage.error('分发失败: ' + (e.message || '未知错误'))
  } finally {
    distributing.value = false
  }
}

function renderMarkdown(text) {
  if (!text) return ''
  return text
    .replace(/^### (.*$)/gm, '<h4>$1</h4>')
    .replace(/^## (.*$)/gm, '<h3>$1</h3>')
    .replace(/^# (.*$)/gm, '<h2>$1</h2>')
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.*?)\*/g, '<em>$1</em>')
    .replace(/\n/g, '<br>')
}
</script>

<style scoped>
.batch-distribute {
  padding: 0;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.platform-groups {
  max-height: 400px;
  overflow-y: auto;
}
.platform-group {
  margin-bottom: 16px;
}
.group-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
  margin-bottom: 8px;
  padding-bottom: 4px;
  border-bottom: 1px solid #eee;
}
.platform-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.platform-item {
  width: 48%;
  margin-right: 0 !important;
}
.platform-name {
  font-size: 13px;
}
.api-tag {
  margin-left: 4px;
  transform: scale(0.8);
}
.action-buttons {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}
.action-buttons .el-button {
  flex: 1;
}
.preview-content {
  padding: 16px;
  background: #f9f9f9;
  border-radius: 4px;
}
.preview-meta {
  margin: 12px 0;
  display: flex;
  gap: 8px;
}
.preview-body {
  line-height: 1.8;
  font-size: 14px;
}
.result-summary {
  margin-bottom: 16px;
}
</style>
