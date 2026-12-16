package com.geosaa.modules.distribute.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.geosaa.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分发平台账号配置实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("distribute_platform_account")
public class DistributePlatformAccount extends BaseEntity {

    /** 平台编码 */
    private String platformCode;

    /** 平台名称 */
    private String platformName;

    /** 账号名称 */
    private String accountName;

    /** API Key */
    private String apiKey;

    /** API Secret */
    private String apiSecret;

    /** 访问令牌 */
    private String accessToken;

    /** 刷新令牌 */
    private String refreshToken;

    /** API地址（自定义覆盖） */
    private String apiEndpoint;

    /** 状态：0-禁用 1-启用 */
    private Integer status;

    /** 备注 */
    private String remark;
}
