package com.geosaa.modules.distribute.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.geosaa.common.PageResult;
import com.geosaa.common.Result;
import com.geosaa.modules.common.TaskProgress;
import com.geosaa.modules.distribute.dto.DistributeRequest;
import com.geosaa.modules.distribute.entity.DistributePlatformAccount;
import com.geosaa.modules.distribute.entity.DistributeTask;
import com.geosaa.modules.distribute.service.DistributeService;
import com.geosaa.modules.distribute.service.PlatformAccountService;
import com.geosaa.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 分发控制器 - 分发任务管理、渠道管理、一键分发、平台账号管理
 */
@RestController
@RequestMapping("/api/v1/distribute")
@RequiredArgsConstructor
public class DistributeController {

    private final DistributeService distributeService;
    private final PlatformAccountService platformAccountService;

    /**
     * 分页查询分发任务列表
     */
    @GetMapping("/list")
    public PageResult<DistributeTask> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String targetPlatform,
            @RequestParam(required = false) Integer status) {
        Page<DistributeTask> page = distributeService.listTasks(pageNum, pageSize, targetPlatform, status);
        return PageResult.success(page);
    }

    /**
     * 根据ID获取分发任务详情
     */
    @GetMapping("/{id}")
    public Result<DistributeTask> getById(@PathVariable Long id) {
        DistributeTask task = distributeService.getTaskById(id);
        return Result.success(task);
    }

    /**
     * 创建分发任务（推送到 RabbitMQ 队列异步处理）
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<DistributeTask> create(@Valid @RequestBody DistributeRequest request) {
        DistributeTask task = distributeService.createTask(request, SecurityUtils.getCurrentUserId());
        return Result.success(task);
    }

    /**
     * 取消分发任务
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Void> cancel(@PathVariable Long id) {
        distributeService.cancelTask(id);
        return Result.success(null);
    }

    /**
     * 删除分发任务
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Void> delete(@PathVariable Long id) {
        distributeService.deleteTask(id);
        return Result.success(null);
    }

    /**
     * 获取渠道列表（模拟 151+ 渠道）
     */
    @GetMapping("/channels")
    public Result<Map<String, String>> getChannels() {
        Map<String, String> channels = distributeService.getChannelList();
        return Result.success("共" + distributeService.getChannelCount() + "个渠道", channels);
    }

    /**
     * 获取分发任务进度
     */
    @GetMapping("/{id}/progress")
    public Result<TaskProgress> getProgress(@PathVariable Long id) {
        TaskProgress progress = (TaskProgress) distributeService.getTaskProgress(id);
        if (progress == null) {
            return Result.error(404, "未找到进度信息");
        }
        return Result.success(progress);
    }

    /**
     * 分发结果回调接口。
     *
     * <p>注意：该接口会改写任务状态，属于写操作，因此同样要求 {@code distribute:all} 权限。
     * 若后续需要对接第三方渠道的无状态回调，应改为独立的签名校验（HMAC + 时间戳 + 幂等号），
     * 而不是放开为 permitAll。
     */
    @PostMapping("/callback/{id}")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Void> callback(@PathVariable Long id,
                                  @RequestParam boolean success,
                                  @RequestParam String resultInfo) {
        distributeService.handleCallback(id, success, resultInfo);
        return Result.success(null);
    }

    /**
     * 获取分发统计数据
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = distributeService.getDistributeStats();
        return Result.success(stats);
    }

    // ==================== 一键批量分发 ====================

    /**
     * 一键批量分发到多个平台
     */
    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Map<String, Object>> batchDistribute(@RequestBody Map<String, Object> request) {
        String title = (String) request.get("title");
        String content = (String) request.get("content");
        String tags = (String) request.get("tags");
        @SuppressWarnings("unchecked")
        List<String> platformCodes = (List<String>) request.get("platforms");
        LocalDateTime scheduledTime = null;
        if (request.get("scheduledTime") != null) {
            scheduledTime = LocalDateTime.parse(request.get("scheduledTime").toString());
        }
        Map<String, Object> result = distributeService.batchDistribute(
                title, content, tags, platformCodes, scheduledTime, SecurityUtils.getCurrentUserId());
        return Result.success(result);
    }

    /**
     * 预览内容在各平台的适配效果（不实际发布）
     */
    @PostMapping("/preview")
    public Result<Map<String, Map<String, String>>> previewAdapt(@RequestBody Map<String, Object> request) {
        String title = (String) request.get("title");
        String content = (String) request.get("content");
        String tags = (String) request.get("tags");
        @SuppressWarnings("unchecked")
        List<String> platformCodes = (List<String>) request.get("platforms");
        Map<String, Map<String, String>> result = distributeService.previewAdapt(title, content, tags, platformCodes);
        return Result.success(result);
    }

    /**
     * 根据批量ID获取所有分发任务
     */
    @GetMapping("/batch/{batchId}")
    public Result<List<DistributeTask>> getBatchTasks(@PathVariable String batchId) {
        List<DistributeTask> tasks = distributeService.getTasksByBatchId(batchId);
        return Result.success(tasks);
    }

    // ==================== 平台列表 ====================

    /**
     * 获取所有平台详细信息（含分类、API支持、描述等）
     */
    @GetMapping("/platforms")
    public Result<List<Map<String, Object>>> getPlatforms() {
        List<Map<String, Object>> platforms = distributeService.getPlatformDetailList();
        return Result.success(platforms);
    }

    // ==================== 平台账号管理 ====================

    /**
     * 获取所有平台账号配置
     */
    @GetMapping("/accounts")
    public Result<List<DistributePlatformAccount>> listAccounts() {
        return Result.success(platformAccountService.listAll());
    }

    /**
     * 获取已启用的平台账号
     */
    @GetMapping("/accounts/enabled")
    public Result<List<DistributePlatformAccount>> listEnabledAccounts() {
        return Result.success(platformAccountService.listEnabled());
    }

    /**
     * 新增或更新平台账号
     */
    @PostMapping("/accounts")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<DistributePlatformAccount> saveAccount(@RequestBody DistributePlatformAccount account) {
        return Result.success(platformAccountService.saveOrUpdate(account));
    }

    /**
     * 删除平台账号
     */
    @DeleteMapping("/accounts/{id}")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Void> deleteAccount(@PathVariable Long id) {
        platformAccountService.delete(id);
        return Result.success(null);
    }

    /**
     * 测试平台账号连通性
     */
    @PostMapping("/accounts/{id}/test")
    @PreAuthorize("hasAuthority('distribute:all')")
    public Result<Map<String, Object>> testAccount(@PathVariable Long id) {
        boolean connected = platformAccountService.testConnection(id);
        Map<String, Object> result = Map.of("connected", connected);
        return Result.success(result);
    }
}