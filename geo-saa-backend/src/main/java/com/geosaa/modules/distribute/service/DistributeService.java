package com.geosaa.modules.distribute.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.geosaa.common.Constant;
import com.geosaa.common.exception.BusinessException;
import com.geosaa.config.RabbitMqConfig;
import com.geosaa.modules.common.TaskProgressService;
import com.geosaa.modules.distribute.channel.PlatformChannel;
import com.geosaa.modules.distribute.dto.DistributeRequest;
import com.geosaa.modules.distribute.entity.DistributePlatformAccount;
import com.geosaa.modules.distribute.entity.DistributeTask;
import com.geosaa.modules.distribute.mapper.DistributeTaskMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DistributeService {

    private final DistributeTaskMapper distributeTaskMapper;
    private final ContentAdapterService contentAdapterService;
    private final PlatformAccountService platformAccountService;
    @Autowired(required = false)
    private RabbitTemplate rabbitTemplate;
    private final TaskProgressService taskProgressService;
    private final ObjectMapper objectMapper;

    public Page<DistributeTask> listTasks(int pageNum, int pageSize, String targetPlatform, Integer status) {
        LambdaQueryWrapper<DistributeTask> wrapper = new LambdaQueryWrapper<>();
        if (targetPlatform != null) {
            wrapper.eq(DistributeTask::getTargetPlatform, targetPlatform);
        }
        if (status != null) {
            wrapper.eq(DistributeTask::getStatus, status);
        }
        wrapper.orderByDesc(DistributeTask::getCreateTime);
        return distributeTaskMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    public DistributeTask getTaskById(Long id) {
        return distributeTaskMapper.selectById(id);
    }

    public DistributeTask createTask(DistributeRequest request, Long userId) {
        // 校验渠道是否存在（使用真实平台枚举）
        PlatformChannel channel = PlatformChannel.getByCode(request.getTargetPlatform());
        if (channel == null) {
            throw new BusinessException("不支持的渠道: " + request.getTargetPlatform());
        }

        DistributeTask task = new DistributeTask();
        task.setTaskName(request.getTaskName());
        task.setContentId(request.getContentId());
        task.setTargetPlatform(request.getTargetPlatform());
        task.setTargetAccount(request.getTargetAccount());
        task.setDistributeConfig(request.getDistributeConfig());
        task.setScheduledTime(request.getScheduledTime());
        task.setStatus(Constant.TASK_STATUS_PENDING);
        task.setCreatedBy(userId);
        distributeTaskMapper.insert(task);

        // 推送到 RabbitMQ 队列
        Map<String, Object> message = new HashMap<>();
        message.put("taskId", task.getId());
        message.put("contentId", request.getContentId());
        message.put("platform", request.getTargetPlatform());
        message.put("account", request.getTargetAccount());
        message.put("config", request.getDistributeConfig());
        message.put("scheduledTime", request.getScheduledTime());
        message.put("userId", userId);

        if (rabbitTemplate != null) {
            try {
                rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE_DISTRIBUTE,
                    RabbitMqConfig.ROUTING_KEY_DISTRIBUTE_TASK,
                    objectMapper.writeValueAsString(message)
                );
                log.info("分发任务已推送到队列: taskId={}, platform={}", task.getId(), request.getTargetPlatform());
            } catch (JsonProcessingException e) {
                log.error("序列化分发消息失败", e);
            }
        } else {
            log.warn("RabbitMQ 未启用，分发任务已跳过队列，直接处理");
        }

        // 初始化进度追踪
        taskProgressService.initProgress("distribute:" + task.getId(), 3);

        return task;
    }

    /**
     * 一键批量分发到多个平台。
     *
     * @param title 内容标题
     * @param content 内容正文（Markdown格式）
     * @param tags 标签（逗号分隔）
     * @param platformCodes 目标平台编码列表
     * @param scheduledTime 定时发布时间（null表示立即发布）
     * @param userId 用户ID
     * @return 批量分发结果，包含 batchId 和各平台任务详情
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchDistribute(String title, String content, String tags,
                                                List<String> platformCodes,
                                                LocalDateTime scheduledTime, Long userId) {
        if (platformCodes == null || platformCodes.isEmpty()) {
            throw new BusinessException("请至少选择一个分发平台");
        }

        String batchId = "batch_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> taskResults = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        log.info("开始批量分发: batchId={}, 平台数={}, 标题={}", batchId, platformCodes.size(), title);

        for (String platformCode : platformCodes) {
            Map<String, Object> taskResult = new LinkedHashMap<>();
            taskResult.put("platform", platformCode);

            try {
                PlatformChannel channel = PlatformChannel.getByCode(platformCode);
                if (channel == null) {
                    taskResult.put("success", false);
                    taskResult.put("error", "不支持的平台: " + platformCode);
                    failCount++;
                    taskResults.add(taskResult);
                    continue;
                }

                // 检查平台账号是否已配置
                DistributePlatformAccount account = platformAccountService.getByPlatformCode(platformCode);
                if (account == null) {
                    taskResult.put("success", false);
                    taskResult.put("error", "平台账号未配置: " + channel.getName());
                    failCount++;
                    taskResults.add(taskResult);
                    continue;
                }

                // 内容适配
                Map<String, String> adapted = contentAdapterService.adaptContent(platformCode, title, content, tags);

                // 创建分发任务
                DistributeTask task = new DistributeTask();
                task.setTaskName(title + " - " + channel.getName());
                task.setBatchId(batchId);
                task.setTargetPlatform(platformCode);
                task.setTargetAccount(account.getAccountName());
                task.setDistributeConfig(objectMapper.writeValueAsString(adapted));
                task.setScheduledTime(scheduledTime);
                task.setStatus(Constant.TASK_STATUS_PENDING);
                task.setCreatedBy(userId);
                distributeTaskMapper.insert(task);

                // 推送到队列
                Map<String, Object> message = new HashMap<>();
                message.put("taskId", task.getId());
                message.put("batchId", batchId);
                message.put("platform", platformCode);
                message.put("account", account.getAccountName());
                message.put("adaptedContent", adapted);
                message.put("scheduledTime", scheduledTime);
                message.put("userId", userId);

                if (rabbitTemplate != null) {
                    rabbitTemplate.convertAndSend(
                        RabbitMqConfig.EXCHANGE_DISTRIBUTE,
                        RabbitMqConfig.ROUTING_KEY_DISTRIBUTE_TASK,
                        objectMapper.writeValueAsString(message)
                    );
                }

                taskProgressService.initProgress("distribute:" + task.getId(), 3);

                taskResult.put("success", true);
                taskResult.put("taskId", task.getId());
                taskResult.put("platformName", channel.getName());
                taskResult.put("adaptedTitle", adapted.get("title"));
                successCount++;

            } catch (Exception e) {
                log.error("批量分发失败: platform={}, error={}", platformCode, e.getMessage(), e);
                taskResult.put("success", false);
                taskResult.put("error", e.getMessage());
                failCount++;
            }
            taskResults.add(taskResult);
        }

        result.put("batchId", batchId);
        result.put("totalPlatforms", platformCodes.size());
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("tasks", taskResults);

        log.info("批量分发完成: batchId={}, 成功={}, 失败={}", batchId, successCount, failCount);
        return result;
    }

    /**
     * 根据批量ID获取所有分发任务。
     */
    public List<DistributeTask> getTasksByBatchId(String batchId) {
        LambdaQueryWrapper<DistributeTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DistributeTask::getBatchId, batchId)
                .orderByDesc(DistributeTask::getCreateTime);
        return distributeTaskMapper.selectList(wrapper);
    }

    /**
     * 预览内容在各平台的适配效果（不实际发布）。
     */
    public Map<String, Map<String, String>> previewAdapt(String title, String content, String tags,
                                                          List<String> platformCodes) {
        return contentAdapterService.batchAdapt(title, content, tags, platformCodes);
    }

    public void cancelTask(Long id) {
        DistributeTask task = distributeTaskMapper.selectById(id);
        if (task != null) {
            task.setStatus(Constant.TASK_STATUS_FAILED);
            distributeTaskMapper.updateById(task);
            taskProgressService.failProgress("distribute:" + id, "任务已取消");
        }
    }

    public void deleteTask(Long id) {
        distributeTaskMapper.deleteById(id);
        taskProgressService.deleteProgress("distribute:" + id);
    }

    /**
     * 获取渠道列表（真实平台列表，共28个平台）
     */
    public Map<String, String> getChannelList() {
        Map<String, String> channels = new LinkedHashMap<>();
        for (PlatformChannel p : PlatformChannel.values()) {
            channels.put(p.getCode(), p.getName());
        }
        return channels;
    }

    /**
     * 获取渠道数量
     */
    public int getChannelCount() {
        return PlatformChannel.getPlatformCount();
    }

    /**
     * 获取所有平台详细信息（含分类、API支持、描述等）
     */
    public List<Map<String, Object>> getPlatformDetailList() {
        return PlatformChannel.getAllPlatformInfo();
    }

    /**
     * 获取任务进度
     */
    public Object getTaskProgress(Long taskId) {
        return taskProgressService.getProgress("distribute:" + taskId);
    }

    /**
     * 处理分发结果回调
     */
    public void handleCallback(Long taskId, boolean success, String resultInfo) {
        DistributeTask task = distributeTaskMapper.selectById(taskId);
        if (task == null) {
            log.warn("回调任务不存在: taskId={}", taskId);
            return;
        }
        task.setResultInfo(resultInfo);
        if (success) {
            task.setStatus(Constant.TASK_STATUS_COMPLETED);
            task.setPublishTime(LocalDateTime.now());
            taskProgressService.completeProgress("distribute:" + taskId, resultInfo);
            log.info("分发任务完成: taskId={}, result={}", taskId, resultInfo);
        } else {
            task.setStatus(Constant.TASK_STATUS_FAILED);
            taskProgressService.failProgress("distribute:" + taskId, "分发失败: " + resultInfo);
            log.warn("分发任务失败: taskId={}, result={}", taskId, resultInfo);
        }
        distributeTaskMapper.updateById(task);
    }

    /**
     * 获取分发统计数据
     */
    public Map<String, Object> getDistributeStats() {
        Map<String, Object> stats = new HashMap<>();
        // 按状态统计
        for (int status : Arrays.asList(0, 1, 2, 3)) {
            LambdaQueryWrapper<DistributeTask> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(DistributeTask::getStatus, status);
            long count = distributeTaskMapper.selectCount(wrapper);
            stats.put("status_" + status, count);
        }
        // 按平台统计（前15个平台）
        List<Map<String, Object>> platformStats = Arrays.stream(PlatformChannel.values())
                .limit(15)
                .map(platform -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("platform", platform.getCode());
                    item.put("platformName", platform.getName());
                    item.put("category", platform.getCategory());
                    LambdaQueryWrapper<DistributeTask> wrapper = new LambdaQueryWrapper<>();
                    wrapper.eq(DistributeTask::getTargetPlatform, platform.getCode());
                    item.put("count", distributeTaskMapper.selectCount(wrapper));
                    return item;
                }).collect(Collectors.toList());
        stats.put("byPlatform", platformStats);
        stats.put("totalPlatforms", PlatformChannel.getPlatformCount());
        return stats;
    }
}