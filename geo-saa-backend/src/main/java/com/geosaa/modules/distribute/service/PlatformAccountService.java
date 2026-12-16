package com.geosaa.modules.distribute.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.geosaa.modules.distribute.entity.DistributePlatformAccount;
import com.geosaa.modules.distribute.mapper.DistributePlatformAccountMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分发平台账号管理服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformAccountService {

    private final DistributePlatformAccountMapper accountMapper;

    /**
     * 获取所有平台账号配置。
     */
    public List<DistributePlatformAccount> listAll() {
        return accountMapper.selectList(null);
    }

    /**
     * 获取已启用的平台账号。
     */
    public List<DistributePlatformAccount> listEnabled() {
        LambdaQueryWrapper<DistributePlatformAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DistributePlatformAccount::getStatus, 1);
        return accountMapper.selectList(wrapper);
    }

    /**
     * 根据平台编码获取账号配置。
     */
    public DistributePlatformAccount getByPlatformCode(String platformCode) {
        LambdaQueryWrapper<DistributePlatformAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DistributePlatformAccount::getPlatformCode, platformCode)
                .eq(DistributePlatformAccount::getStatus, 1)
                .last("LIMIT 1");
        return accountMapper.selectOne(wrapper);
    }

    /**
     * 新增或更新平台账号。
     */
    public DistributePlatformAccount saveOrUpdate(DistributePlatformAccount account) {
        if (account.getId() == null) {
            accountMapper.insert(account);
            log.info("新增平台账号: platform={}, account={}", account.getPlatformCode(), account.getAccountName());
        } else {
            accountMapper.updateById(account);
            log.info("更新平台账号: id={}, platform={}", account.getId(), account.getPlatformCode());
        }
        return account;
    }

    /**
     * 删除平台账号。
     */
    public void delete(Long id) {
        accountMapper.deleteById(id);
        log.info("删除平台账号: id={}", id);
    }

    /**
     * 测试平台账号连通性（模拟）。
     */
    public boolean testConnection(Long id) {
        DistributePlatformAccount account = accountMapper.selectById(id);
        if (account == null) return false;
        // 实际实现中应调用平台API测试连通性
        log.info("测试平台账号连通性: platform={}, account={}", account.getPlatformCode(), account.getAccountName());
        return account.getAccessToken() != null || account.getApiKey() != null;
    }

    /**
     * 获取已配置账号的平台数量。
     */
    public long countEnabled() {
        LambdaQueryWrapper<DistributePlatformAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DistributePlatformAccount::getStatus, 1);
        return accountMapper.selectCount(wrapper);
    }
}
