import request from './request'

/**
 * 多渠道分发相关接口
 * 对应后端 com.geosaa.modules.distribute.controller.DistributeController
 * 基础路径：/api/v1/distribute
 */

/** 分页查询分发任务 params: { pageNum, pageSize, targetPlatform, status } */
export function getTaskList(params) {
  return request.get('/distribute/list', { params })
}

export function getTaskDetail(id) {
  return request.get(`/distribute/${id}`)
}

/** 创建分发任务 */
export function createTask(data) {
  return request.post('/distribute/create', data)
}

export function cancelTask(id) {
  return request.post(`/distribute/${id}/cancel`)
}

export function deleteTask(id) {
  return request.delete(`/distribute/${id}`)
}

/** 获取可用渠道列表 */
export function getChannels() {
  return request.get('/distribute/channels')
}

/** 轮询分发进度 */
export function getTaskProgress(id) {
  return request.get(`/distribute/${id}/progress`)
}

/** 分发统计概览 */
export function getDistributeStats() {
  return request.get('/distribute/stats')
}

// ==================== 一键批量分发 ====================

/** 一键批量分发到多个平台
 * data: { title, content, tags, platforms: [], scheduledTime? }
 */
export function batchDistribute(data) {
  return request.post('/distribute/batch', data)
}

/** 预览内容在各平台的适配效果（不实际发布）
 * data: { title, content, tags, platforms: [] }
 */
export function previewAdapt(data) {
  return request.post('/distribute/preview', data)
}

/** 根据批量ID获取所有分发任务 */
export function getBatchTasks(batchId) {
  return request.get(`/distribute/batch/${batchId}`)
}

// ==================== 平台列表 ====================

/** 获取所有平台详细信息（含分类、API支持、描述等） */
export function getPlatforms() {
  return request.get('/distribute/platforms')
}

// ==================== 平台账号管理 ====================

/** 获取所有平台账号配置 */
export function getAccounts() {
  return request.get('/distribute/accounts')
}

/** 获取已启用的平台账号 */
export function getEnabledAccounts() {
  return request.get('/distribute/accounts/enabled')
}

/** 新增或更新平台账号 */
export function saveAccount(data) {
  return request.post('/distribute/accounts', data)
}

/** 删除平台账号 */
export function deleteAccount(id) {
  return request.delete(`/distribute/accounts/${id}`)
}

/** 测试平台账号连通性 */
export function testAccount(id) {
  return request.post(`/distribute/accounts/${id}/test`)
}
