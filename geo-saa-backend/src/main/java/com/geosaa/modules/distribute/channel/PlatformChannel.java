package com.geosaa.modules.distribute.channel;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 内容分发平台渠道枚举。
 *
 * <p>定义系统支持的所有内容分发平台，包含平台编码、名称、分类、
 * 内容格式要求、API支持状态等信息。
 */
@Getter
public enum PlatformChannel {

    // ========== 图文平台 ==========
    WEIXIN("weixin", "微信公众号", "图文", true, 64, "支持图文、排版、定时发布", "https://api.weixin.qq.com"),
    BAIJIA("baijia", "百家号", "图文", true, 30, "百度旗下内容平台，权重高", "https://baijiahao.baidu.com"),
    TOUTIAO("toutiao", "今日头条", "图文", true, 30, "字节跳动旗下，推荐算法强", "https://mp.toutiao.com"),
    SOHU("sohu", "搜狐号", "图文", true, 0, "搜狐自媒体平台", "https://mp.sohu.com"),
    NETEASE("netease", "网易号", "图文", true, 0, "网易自媒体平台", "https://mp.163.com"),
    DAYU("dayu", "大鱼号", "图文", true, 0, "阿里大文娱旗下", "https://mp.dayu.com"),
    QQ("qq", "企鹅号", "图文", true, 0, "腾讯内容开放平台", "https://om.qq.com"),
    ZHIHU("zhihu", "知乎", "图文", true, 0, "知识问答社区，适合深度内容", "https://www.zhihu.com"),
    JIANSHU("jianshu", "简书", "图文", false, 0, "创作社区", "https://www.jianshu.com"),
    CSDN("csdn", "CSDN", "图文", true, 0, "技术博客平台", "https://blog.csdn.net"),
    JUEJIN("juejin", "掘金", "图文", false, 0, "技术社区", "https://juejin.cn"),
    SEGMENTFAULT("segmentfault", "SegmentFault", "图文", false, 0, "技术问答社区", "https://segmentfault.com"),
    CTO51("51cto", "51CTO", "图文", false, 0, "IT技术社区", "https://blog.51cto.com"),
    OSCHINA("oschina", "开源中国", "图文", false, 0, "开源技术社区", "https://my.oschina.net"),
    DOUBAN("douban", "豆瓣", "图文", false, 0, "文化生活社区", "https://www.douban.com"),

    // ========== 短视频平台 ==========
    DOUYIN("douyin", "抖音", "短视频", true, 0, "字节跳动旗下短视频平台", "https://open.douyin.com"),
    BILIBILI("bilibili", "B站", "视频", true, 0, "年轻人文化社区，支持图文和视频", "https://member.bilibili.com"),
    KUAISHOU("kuaishou", "快手", "短视频", true, 0, "短视频平台", "https://open.kuaishou.com"),
    XIGUA("xigua", "西瓜视频", "视频", true, 0, "字节跳动旗下中视频平台", "https://studio.ixigua.com"),

    // ========== 社交平台 ==========
    WEIBO("weibo", "微博", "社交", true, 140, "社交媒体，短内容为主", "https://api.weibo.com"),
    XIAOHONGSHU("xiaohongshu", "小红书", "图文", true, 20, "种草社区，图文+短视频", "https://www.xiaohongshu.com"),

    // ========== 其他平台 ==========
    QUTOUTIAO("qutoutiao", "趣头条", "图文", false, 0, "内容资讯平台", "https://mp.qutoutiao.net"),
    YIDIANTONG("yidian", "一点资讯", "图文", false, 0, "内容分发平台", "https://mp.yidianzixun.com"),
    GUANCHA("guancha", "观察者网", "图文", false, 0, "时政新闻平台", "https://www.guancha.cn"),
    THEPAPER("thepaper", "澎湃号", "图文", false, 0, "澎湃新闻自媒体", "https://www.thepaper.cn"),
    SINA("sina", "新浪看点", "图文", false, 0, "新浪自媒体平台", "https://mp.sina.com.cn"),
    PEOPLE("people", "人民号", "图文", false, 0, "人民日报客户端", "https://rmh.pdnews.cn"),
    TENCENT_NEWS("tencent_news", "腾讯新闻", "图文", false, 0, "腾讯新闻自媒体", "https://news.qq.com");

    private final String code;
    private final String name;
    private final String category;
    private final boolean apiSupported;
    private final int titleMaxLength;
    private final String description;
    private final String apiEndpoint;

    PlatformChannel(String code, String name, String category, boolean apiSupported,
                    int titleMaxLength, String description, String apiEndpoint) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.apiSupported = apiSupported;
        this.titleMaxLength = titleMaxLength;
        this.description = description;
        this.apiEndpoint = apiEndpoint;
    }

    /**
     * 根据编码获取平台。
     */
    public static PlatformChannel getByCode(String code) {
        if (code == null) return null;
        for (PlatformChannel p : values()) {
            if (p.code.equalsIgnoreCase(code)) return p;
        }
        return null;
    }

    /**
     * 获取所有支持API的平台。
     */
    public static List<PlatformChannel> getApiSupportedPlatforms() {
        return Arrays.stream(values())
                .filter(p -> p.apiSupported)
                .collect(Collectors.toList());
    }

    /**
     * 按分类获取平台。
     */
    public static List<PlatformChannel> getByCategory(String category) {
        return Arrays.stream(values())
                .filter(p -> p.category.equals(category))
                .collect(Collectors.toList());
    }

    /**
     * 获取所有平台的简要信息列表。
     */
    public static List<java.util.Map<String, Object>> getAllPlatformInfo() {
        return Arrays.stream(values()).map(p -> {
            java.util.Map<String, Object> info = new java.util.LinkedHashMap<>();
            info.put("code", p.getCode());
            info.put("name", p.getName());
            info.put("category", p.getCategory());
            info.put("apiSupported", p.isApiSupported());
            info.put("titleMaxLength", p.getTitleMaxLength());
            info.put("description", p.getDescription());
            return info;
        }).collect(Collectors.toList());
    }

    /**
     * 获取平台总数。
     */
    public static int getPlatformCount() {
        return values().length;
    }
}
