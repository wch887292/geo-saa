package com.geosaa.modules.monitor.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.geosaa.common.PageResult;
import com.geosaa.common.Result;
import com.geosaa.modules.monitor.collector.GeoDataCollectorService;
import com.geosaa.modules.monitor.collector.GeoPlatformPreset;
import com.geosaa.modules.monitor.entity.DataMonitorStat;
import com.geosaa.modules.monitor.service.MonitorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 数据监测控制器 - 核心指标、趋势数据、竞品对比、GEO 采集
 */
@RestController
@RequestMapping("/api/v1/monitor")
@RequiredArgsConstructor
public class MonitorController {

    private final MonitorService monitorService;
    private final GeoDataCollectorService geoDataCollectorService;

    /**
     * 分页查询统计数据
     */
    @GetMapping("/list")
    public PageResult<DataMonitorStat> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String statType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        Page<DataMonitorStat> page = monitorService.listStats(pageNum, pageSize, statType, startDate, endDate);
        return PageResult.success(page);
    }

    /**
     * 按日期获取统计数据
     */
    @GetMapping("/date/{date}")
    public Result<List<DataMonitorStat>> getByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String statType) {
        List<DataMonitorStat> list = monitorService.getStatsByDate(date, statType);
        return Result.success(list);
    }

    /**
     * 添加统计数据
     */
    @PostMapping("/add")
    @PreAuthorize("hasAuthority('monitor:all')")
    public Result<Void> add(@Valid @RequestBody DataMonitorStat stat) {
        monitorService.addStat(stat);
        return Result.success(null);
    }

    /**
     * 获取核心指标（AI 提及率、首推占比、收录量）- 带 Redis 缓存
     */
    @GetMapping("/core-metrics")
    public Result<Map<String, Object>> getCoreMetrics(@RequestParam(required = false) String brandName) {
        Map<String, Object> metrics = monitorService.getCoreMetrics(brandName);
        return Result.success(metrics);
    }

    /**
     * 获取趋势数据（按日/周/月聚合）- 带 Redis 缓存
     */
    @GetMapping("/trend")
    public Result<Map<String, Object>> getTrend(
            @RequestParam(defaultValue = "mention_rate") String statType,
            @RequestParam(defaultValue = "day") String period,
            @RequestParam(defaultValue = "30") int days) {
        Map<String, Object> trend = monitorService.getTrendData(statType, period, days);
        return Result.success(trend);
    }

    /**
     * 获取竞品对比数据 - 带 Redis 缓存
     * @deprecated 请使用 /competitor-comparison 接口，本接口保留用于向后兼容
     */
    @Deprecated
    @GetMapping("/competitor")
    public Result<List<Map<String, Object>>> getCompetitor(@RequestParam(required = false) String brandName) {
        // 转发到新的增强版竞品对比接口
        return Result.success(geoDataCollectorService.getCompetitorComparison(brandName));
    }

    /**
     * 手动触发 GEO 真实数据采集（G-01）。
     * 未启用采集器或未配置品牌/引擎时返回 skipped 说明，不写库。
     */
    @PostMapping("/collect")
    @PreAuthorize("hasAuthority('monitor:all')")
    public Result<Map<String, Object>> collect() {
        return Result.success(geoDataCollectorService.collectAll());
    }

    /**
     * 获取所有支持的大模型平台列表（用于前端配置选择）。
     */
    @GetMapping("/platforms/all")
    public Result<List<Map<String, String>>> getAllPlatforms() {
        List<Map<String, String>> platforms = new java.util.ArrayList<>();
        for (GeoPlatformPreset p : GeoPlatformPreset.getAllPlatforms()) {
            Map<String, String> info = new java.util.LinkedHashMap<>();
            info.put("platformId", p.getPlatformId());
            info.put("platformName", p.getPlatformName());
            info.put("defaultApiUrl", p.getDefaultApiUrl());
            info.put("defaultModel", p.getDefaultModel());
            info.put("description", p.getDescription());
            platforms.add(info);
        }
        return Result.success(platforms);
    }

    /**
     * 获取当前已启用的采集平台列表。
     */
    @GetMapping("/platforms/enabled")
    public Result<List<Map<String, String>>> getEnabledPlatforms() {
        return Result.success(geoDataCollectorService.getEnabledPlatforms());
    }

    /**
     * 手动触发竞品对标采集。
     */
    @PostMapping("/collect/competitors")
    @PreAuthorize("hasAuthority('monitor:all')")
    public Result<Map<String, Object>> collectCompetitors() {
        return Result.success(geoDataCollectorService.collectCompetitors());
    }

    /**
     * 获取品牌 vs 竞品对比数据。
     */
    @GetMapping("/competitor-comparison")
    public Result<List<Map<String, Object>>> getCompetitorComparison(
            @RequestParam(required = false) String brandName) {
        return Result.success(geoDataCollectorService.getCompetitorComparison(brandName));
    }
}