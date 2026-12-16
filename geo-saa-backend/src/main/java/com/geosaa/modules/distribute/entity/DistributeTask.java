package com.geosaa.modules.distribute.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.geosaa.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("distribute_task")
public class DistributeTask extends BaseEntity {

    private String taskName;

    /** 批量任务ID（一键多平台分发） */
    private String batchId;

    private Long contentId;

    private String targetPlatform;

    private String targetAccount;

    private String distributeConfig;

    private Integer status;

    private LocalDateTime scheduledTime;

    private LocalDateTime publishTime;

    private String resultInfo;

    /** 发布成功后的内容链接 */
    private String publishUrl;

    /** 平台API响应原始数据 */
    private String platformResponse;

    /** 重试次数 */
    private Integer retryCount;

    /** 错误信息 */
    private String errorMessage;

    private Long createdBy;
}