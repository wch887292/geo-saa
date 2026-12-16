package com.geosaa.modules.distribute.service;

import com.geosaa.modules.distribute.channel.PlatformChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 内容适配服务。
 *
 * <p>根据不同平台的要求自动调整内容格式，包括：
 * <ul>
 *   <li>标题长度截断</li>
 *   <li>内容格式转换（Markdown/HTML/纯文本）</li>
 *   <li>标签/话题提取</li>
 *   <li>摘要生成</li>
 *   <li>平台特定格式要求</li>
 * </ul>
 */
@Slf4j
@Service
public class ContentAdapterService {

    /**
     * 为指定平台适配内容。
     *
     * @param platformCode 平台编码
     * @param title 原始标题
     * @param content 原始内容（Markdown格式）
     * @param tags 标签列表（逗号分隔）
     * @return 适配后的内容，包含 title、content、summary、tags 等字段
     */
    public Map<String, String> adaptContent(String platformCode, String title, String content, String tags) {
        PlatformChannel channel = PlatformChannel.getByCode(platformCode);
        Map<String, String> result = new HashMap<>();

        if (channel == null) {
            result.put("title", title);
            result.put("content", content);
            result.put("summary", generateSummary(content, 100));
            result.put("tags", tags);
            return result;
        }

        // 1. 标题适配
        String adaptedTitle = adaptTitle(title, channel.getTitleMaxLength());
        result.put("title", adaptedTitle);

        // 2. 内容适配
        String adaptedContent = adaptContent(content, channel);
        result.put("content", adaptedContent);

        // 3. 摘要生成
        result.put("summary", generateSummary(content, 150));

        // 4. 标签适配
        result.put("tags", adaptTags(tags, channel));

        // 5. 平台特定处理
        applyPlatformSpecific(result, channel);

        log.debug("内容适配完成 platform={}, 原标题长度={}, 适配后标题长度={}",
                platformCode, title != null ? title.length() : 0, adaptedTitle.length());

        return result;
    }

    /**
     * 标题长度适配。
     */
    private String adaptTitle(String title, int maxLength) {
        if (title == null || title.isEmpty()) return "";
        if (maxLength <= 0 || title.length() <= maxLength) return title;
        return title.substring(0, maxLength - 3) + "...";
    }

    /**
     * 内容格式适配。
     */
    private String adaptContent(String content, PlatformChannel channel) {
        if (content == null || content.isEmpty()) return "";

        String adapted = content;

        // 微博等短内容平台截断
        if ("weibo".equals(channel.getCode())) {
            if (adapted.length() > 2000) {
                adapted = adapted.substring(0, 1997) + "...";
            }
        }

        // 小红书：添加emoji和分段
        if ("xiaohongshu".equals(channel.getCode())) {
            adapted = addXiaohongshuStyle(adapted);
        }

        // 知乎：保留Markdown，添加参考资料区
        if ("zhihu".equals(channel.getCode())) {
            if (!adapted.contains("参考资料")) {
                adapted += "\n\n---\n**参考资料**\n- 本文由虹启智GEO系统自动分发";
            }
        }

        return adapted;
    }

    /**
     * 小红书风格适配：添加emoji和分段。
     */
    private String addXiaohongshuStyle(String content) {
        // 简单的小红书风格处理：段落间加空行，标题加emoji
        String[] lines = content.split("\n");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            if (line.startsWith("#")) {
                sb.append("✨ ").append(line.replace("#", "")).append("\n\n");
            } else if (!line.trim().isEmpty()) {
                sb.append(line).append("\n\n");
            }
        }
        return sb.toString().trim();
    }

    /**
     * 生成内容摘要。
     */
    public String generateSummary(String content, int maxLength) {
        if (content == null || content.isEmpty()) return "";
        // 去除Markdown标记
        String plain = content.replaceAll("[#*`>\\-]", "")
                .replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1")
                .replaceAll("\\s+", " ")
                .trim();
        if (plain.length() <= maxLength) return plain;
        return plain.substring(0, maxLength - 3) + "...";
    }

    /**
     * 标签适配。
     */
    private String adaptTags(String tags, PlatformChannel channel) {
        if (tags == null || tags.isEmpty()) return "";

        String[] tagArray = tags.split("[,，、]");
        StringBuilder sb = new StringBuilder();

        for (String tag : tagArray) {
            String trimmed = tag.trim();
            if (trimmed.isEmpty()) continue;

            switch (channel.getCode()) {
                case "weibo":
                    sb.append("#").append(trimmed).append("# ");
                    break;
                case "xiaohongshu":
                    sb.append("#").append(trimmed).append(" ");
                    break;
                case "zhihu":
                    sb.append(trimmed).append("、");
                    break;
                default:
                    sb.append(trimmed).append(",");
            }
        }

        String result = sb.toString().trim();
        // 移除末尾的分隔符
        if (result.endsWith("、") || result.endsWith(",")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    /**
     * 平台特定处理。
     */
    private void applyPlatformSpecific(Map<String, String> result, PlatformChannel channel) {
        switch (channel.getCode()) {
            case "weixin":
                // 微信公众号：添加原文链接占位
                result.put("footer", "\n\n阅读原文了解更多");
                break;
            case "baijia":
                // 百家号：添加关键词
                result.put("keywords", result.get("tags"));
                break;
            case "toutiao":
                // 头条：添加封面图提示
                result.put("coverTip", "建议上传3张封面图");
                break;
            default:
                break;
        }
    }

    /**
     * 批量为多个平台适配内容。
     */
    public Map<String, Map<String, String>> batchAdapt(String title, String content, String tags,
                                                       java.util.List<String> platformCodes) {
        Map<String, Map<String, String>> result = new HashMap<>();
        for (String code : platformCodes) {
            result.put(code, adaptContent(code, title, content, tags));
        }
        return result;
    }
}
