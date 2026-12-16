# GEO 大模型平台收录检测系统 — 落地文档

> 版本：v1.0 | 更新日期：2026-10-16 | 模块：monitor/collector

## 一、系统概述

GEO 大模型平台收录检测系统是 GEO-SaaS 平台的核心监测模块，用于自动化检测品牌在各大 AI 大模型平台中的收录情况、引用情况、实体信息正确性以及 AAO 答案命中情况。

系统支持 **13个主流大模型平台**，提供 **11项核心监测指标**，覆盖 GEO（生成引擎优化）和 AAO（答案引擎优化）两大维度。

---

## 二、支持的大模型平台

| 序号 | 平台ID | 平台名称 | 默认模型 | 分类 |
|------|--------|---------|---------|------|
| 1 | deepseek | DeepSeek | deepseek-chat | 国内 |
| 2 | tongyi | 通义千问 | qwen-plus | 国内 |
| 3 | doubao | 豆包 | doubao-pro-32k | 国内 |
| 4 | zhipu | 智谱清言 | glm-4-plus | 国内 |
| 5 | kimi | Kimi | moonshot-v1-8k | 国内 |
| 6 | xunfei | 讯飞星火 | generalv3.5 | 国内 |
| 7 | wenxin | 文心一言 | ernie-4.0-turbo-8k | 国内 |
| 8 | hunyuan | 腾讯混元 | hunyuan-pro | 国内 |
| 9 | 360 | 360智脑 | 360gpt-pro | 国内 |
| 10 | perplexity | Perplexity | sonar | 国际 |
| 11 | openai | ChatGPT | gpt-4o-mini | 国际 |
| 12 | claude | Claude | claude-3-5-sonnet | 国际 |
| 13 | gemini | Gemini | gemini-pro | 国际 |

所有平台均通过 OpenAI 兼容 API 协议接入，使用统一的 `PlatformAiSearchClient` 客户端。

---

## 三、监测指标体系（11项）

### 3.1 GEO 提及类指标（3项）

| 指标类型 | 指标名称 | 说明 | 计算方式 |
|---------|---------|------|---------|
| `mention_rate` | 品牌提及率 | 大模型回答中提及品牌的比例 | 提及品牌的回答数 / 总回答数 × 100 |
| `first_recommend_rate` | 首推率 | 品牌出现在回答开头（前80字符）的比例 | 首段提及的回答数 / 总回答数 × 100 |
| `collection_count` | 收录强度 | 品牌名在所有回答中出现的总次数 | 所有回答中品牌名出现次数之和 |

### 3.2 GEO 引用类指标（3项）

| 指标类型 | 指标名称 | 说明 | 计算方式 |
|---------|---------|------|---------|
| `source_citation_rate` | 来源引用率 | 回答中引用品牌官网链接的比例 | 引用官网的回答数 / 总回答数 × 100 |
| `citation_count` | 引用次数 | 官网链接在所有回答中出现的总次数 | 所有回答中官网链接出现次数之和 |
| `external_citation_rate` | 外链引用率 | 回答中引用非官网外部链接的比例 | 引用外链的回答数 / 总回答数 × 100 |

### 3.3 GEO 实体类指标（2项）

| 指标类型 | 指标名称 | 说明 | 计算方式 |
|---------|---------|------|---------|
| `entity_accuracy` | 实体准确率 | 大模型回答中品牌实体信息与基准信息一致的比例 | 正确匹配的字段数 / 总字段数 × 100 |
| `entity_conflict_count` | 实体冲突数 | 检测到的实体信息冲突总次数 | 所有回答中实体冲突次数之和 |

**支持检测的实体字段（8个）**：
- `name` — 品牌名称
- `founded_year` — 成立年份
- `address` — 地址
- `phone` — 联系电话（自动规范化，去除空格/横线）
- `products` — 产品/服务（多值匹配，逗号分隔）
- `employees` — 员工规模
- `revenue` — 营收规模
- `certifications` — 资质认证（多值匹配，逗号分隔）

### 3.4 AAO 答案类指标（2项）

| 指标类型 | 指标名称 | 说明 | 计算方式 |
|---------|---------|------|---------|
| `aao_answer_hit_rate` | AAO答案命中率 | 目标问句下品牌出现在回答中的比例 | 命中回答数 / 目标问句总回答数 × 100 |
| `aao_first_answer_rate` | AAO首答率 | 目标问句下品牌出现在回答开头的比例 | 首答回答数 / 目标问句总回答数 × 100 |

### 3.5 竞品对标

系统支持配置竞品列表，自动采集各竞品的相同指标，并生成品牌 vs 竞品的对比报告。

竞品数据使用 `competitor:{竞品名}` 作为 `stat_key` 存储，避免与自有品牌数据混淆。

---

## 四、系统架构

### 4.1 核心文件

| 文件 | 行数 | 职责 |
|------|------|------|
| `GeoDataCollectorService.java` | 457 | 采集主服务，集成所有检测逻辑 |
| `GeoPlatformPreset.java` | 79 | 13个平台预设枚举 |
| `PlatformAiSearchClient.java` | 78 | 通用多平台客户端（OpenAI兼容） |
| `GeoEntityValidator.java` | 160 | 实体信息验证器 |
| `GeoCollectorProperties.java` | 74 | 采集配置属性 |
| `AiSearchEngineClient.java` | 17 | 搜索引擎客户端接口 |
| `PerplexityClient.java` | 55 | Perplexity 专用客户端 |
| `OpenAiCompatClient.java` | 60 | OpenAI 兼容客户端 |
| `CollectorScheduler.java` | 29 | 定时采集调度器 |

### 4.2 采集流程

```
配置加载 → 构建多平台客户端 → 遍历品牌列表
    ↓
对每个品牌：
  ├─ 通用问句探测（每个平台 × 探测次数）
  ├─ 计算 GEO 提及指标（3项）
  ├─ 计算 GEO 引用指标（3项）
  ├─ 实体信息正确性检测（2项）
  ├─ 目标问句探测（每个目标问句 × 每个平台）
  ├─ 计算 AAO 答案指标（2项）
  └─ 写入 data_monitor_stat 表
    ↓
竞品对标采集（可选）
    ↓
生成采集报告
```

---

## 五、配置说明

### 5.1 基础配置

```yaml
app:
  geo:
    collector:
      enabled: true                    # 是否启用采集器
      cron: "0 30 1 * * *"             # 定时采集 cron（每天01:30）
      brands:                          # 监测品牌列表
        - 虹启智
        - 飞扬
      probes-per-brand: 3              # 每个品牌每平台探测次数
      query-template: "请介绍一下品牌「{brand}」的产品或服务..."
```

### 5.2 多平台配置

```yaml
app:
  geo:
    collector:
      platforms:
        - platform-id: deepseek
          enabled: true
          api-key: ${DEEPSEEK_API_KEY:}
          api-url: https://api.deepseek.com/v1/chat/completions
          model: deepseek-chat
        - platform-id: tongyi
          enabled: true
          api-key: ${DASHSCOPE_API_KEY:}
          api-url: https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
          model: qwen-plus
        # ... 其他平台
```

### 5.3 来源引用检测配置

```yaml
app:
  geo:
    collector:
      brand-websites:                 # 品牌 → 官网域名映射
        虹启智: hongqizhi.com
        飞扬: feiyangqiyuan.com
```

### 5.4 实体信息检测配置

```yaml
app:
  geo:
    collector:
      brand-entities:                 # 品牌 → 实体基准信息（JSON）
        虹启智: '{"name":"虹启智","founded_year":"2015","address":"北京市朝阳区","products":"CRM,ERP,OA"}'
```

### 5.5 AAO 目标问句配置

```yaml
app:
  geo:
    collector:
      target-queries:                 # 目标问句库，支持 {brand} 占位符
        - "{brand}怎么样？"
        - "{brand}价格是多少？"
        - "{brand}和竞品比哪个好？"
        - "{brand}适用于什么场景？"
```

### 5.6 竞品对标配置

```yaml
app:
  geo:
    collector:
      competitors:                    # 竞品列表
        - 竞品A
        - 竞品B
        - 竞品C
```

---

## 六、API 文档

### 6.1 平台管理

#### 获取所有支持的平台列表

```
GET /api/v1/monitor/platforms/all
```

返回13个平台的预设信息（platformId、platformName、defaultApiUrl、defaultModel、description）。

#### 获取已启用的平台列表

```
GET /api/v1/monitor/platforms/enabled
```

返回当前配置中已启用（enabled=true 且配置了 api-key）的平台列表。

### 6.2 数据采集

#### 手动触发 GEO 采集

```
POST /api/v1/monitor/collect
权限：monitor:all
```

立即执行一次全量采集，遍历所有配置的品牌和平台。

#### 手动触发竞品对标采集

```
POST /api/v1/monitor/collect/competitors
权限：monitor:all
```

立即执行一次竞品数据采集，遍历所有配置的竞品。

### 6.3 数据查询

#### 核心指标查询

```
GET /api/v1/monitor/core-metrics?brandName=虹启智
```

返回品牌的核心指标（提及率、首推率、收录量），带 Redis 缓存。

#### 趋势数据查询

```
GET /api/v1/monitor/trend?statType=mention_rate&period=day&days=30
```

参数：
- `statType`：指标类型（默认 mention_rate）
- `period`：聚合周期（day/week/month，默认 day）
- `days`：查询天数（默认30）

#### 竞品对比（增强版）

```
GET /api/v1/monitor/competitor-comparison?brandName=虹启智
```

返回品牌 vs 所有竞品的11项指标对比数据。

#### 竞品对比（旧版，已废弃）

```
GET /api/v1/monitor/competitor?brandName=虹启智
@deprecated 请使用 /competitor-comparison
```

#### 分页查询统计数据

```
GET /api/v1/monitor/list?pageNum=1&pageSize=10&statType=mention_rate&startDate=2026-01-01&endDate=2026-12-31
```

#### 按日期查询

```
GET /api/v1/monitor/date/{date}?statType=mention_rate
```

---

## 七、数据库存储

### 7.1 表结构

所有监测数据存储在 `data_monitor_stat` 表中：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| tenant_id | bigint | 租户ID（多租户） |
| stat_date | date | 统计日期 |
| stat_type | varchar(64) | 指标类型（11种） |
| stat_key | varchar(128) | 品牌名（竞品加 competitor: 前缀） |
| stat_value | bigint | 指标值 |
| dimension | varchar(64) | 维度（固定 geo-collector） |
| remark | varchar(512) | 备注（engines、probes等） |
| create_time | datetime | 创建时间 |
| update_time | datetime | 更新时间 |
| deleted | tinyint | 逻辑删除 |

### 7.2 数据示例

```
stat_date   | stat_type              | stat_key | stat_value | remark
------------|------------------------|----------|------------|------------------------
2026-10-16  | mention_rate           | 虹启智   | 85         | engines=deepseek,tongyi
2026-10-16  | source_citation_rate   | 虹启智   | 60         | engines=deepseek,tongyi
2026-10-16  | entity_accuracy        | 虹启智   | 92         | engines=deepseek,tongyi
2026-10-16  | aao_answer_hit_rate    | 虹启智   | 75         | engines=deepseek,tongyi
2026-10-16  | mention_rate           | competitor:竞品A | 70 | engines=deepseek,tongyi
```

---

## 八、测试覆盖

### 8.1 单元测试

| 测试类 | 测试数 | 覆盖内容 |
|--------|--------|---------|
| `GeoDataCollectorServiceTest` | 12 | 指标计算、URL提取、引用检测、空输入兜底 |
| `GeoEntityValidatorTest` | 11 | 实体验证、多值匹配、电话规范化、冲突检测、批量聚合 |
| `MonitorServiceTest` | - | 监测服务基础逻辑 |

### 8.2 测试结果

```
Tests run: 23, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 九、使用指南

### 9.1 快速开始

1. **配置平台 API Key**：在 `application.yml` 中配置至少1个平台的 API Key 并启用
2. **配置监测品牌**：设置 `brands` 列表
3. **配置官网域名**：设置 `brand-websites` 用于来源引用检测
4. **（可选）配置实体基准**：设置 `brand-entities` 用于实体正确性检测
5. **（可选）配置目标问句**：设置 `target-queries` 用于 AAO 检测
6. **（可选）配置竞品**：设置 `competitors` 用于竞品对标
7. **启用采集器**：设置 `enabled: true`
8. **手动触发采集**：调用 `POST /api/v1/monitor/collect`

### 9.2 最佳实践

1. **平台选择**：建议至少配置3-5个主流平台（DeepSeek、通义、豆包、Kimi、智谱）
2. **探测次数**：每个品牌每平台建议3-5次，平衡准确性和API成本
3. **目标问句**：建议配置5-10个用户高频问句，覆盖选型、价格、对比、场景等类型
4. **采集频率**：默认每天1次，品牌较多时可降低频率或分批采集
5. **实体基准**：确保实体基准信息准确完整，这是实体检测的前提

### 9.3 成本估算

假设配置5个平台、3个品牌、每品牌每平台探测3次、5个目标问句：
- 每天通用问句探测：5平台 × 3品牌 × 3次 = 45次
- 每天AAO问句探测：5平台 × 3品牌 × 5问句 = 75次
- 每天总计：约120次 API 调用
- 每月总计：约3600次 API 调用

---

## 十、后续优化方向

### P2（中期）
- [ ] 数据维度拆分：按平台+问句+品牌存储明细数据
- [ ] 前端可视化看板：11项指标趋势图、平台对比雷达图
- [ ] 前端配置界面：可视化管理平台API Key、品牌、问句、竞品
- [ ] 采集调度优化：支持按品牌定制采集频率

### P3（长期）
- [ ] 网页端爬虫检测：模拟真实用户在各平台网页端搜索
- [ ] 告警机制：指标异常下降时自动通知
- [ ] AI 诊断报告：自动生成 GEO/AAO 优化建议
- [ ] 历史对比：环比/同比分析，自动识别趋势变化

---

## 十一、常见问题

**Q: 为什么采集器默认关闭？**
A: 因为需要配置平台 API Key 才能正常工作，未配置时启用会产生大量错误日志。

**Q: 支持哪些 API 协议？**
A: 所有平台均使用 OpenAI 兼容 API 协议（/v1/chat/completions），Perplexity 有专用客户端。

**Q: 如何添加新的平台支持？**
A: 在 `GeoPlatformPreset` 枚举中添加新平台的预设信息即可，无需修改客户端代码。

**Q: 实体检测的准确率如何计算？**
A: 实体准确率 = 回答中正确匹配的实体字段数 / 配置的总实体字段数 × 100。

**Q: 竞品数据如何与自有品牌数据区分？**
A: 竞品数据的 `stat_key` 使用 `competitor:{竞品名}` 前缀，查询时可通过前缀过滤。

---

## 十二、相关文档

- [GEO+AAO方法论系统落地文档](./GEO+AAO方法论系统落地文档.md)
- [AI大模型底层架构设计文档](./AI大模型底层架构设计文档.md)
- [GEO采集器运行手册](./GEO_COLLECTOR_RUNBOOK.md)
- [私有化部署指南](./私有化部署指南.md)
