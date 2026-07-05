package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.entity.ActivityType;
import com.example.volunteer.mapper.ActivityTypeMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI 技能匹配服务
 * 根据学生的技能特长标签，智能匹配最适合的活动分类。
 * 优先使用 DeepSeek AI 进行语义匹配，AI 不可用时降级为基于关键词的本地规则匹配。
 */
@Service
public class AiSkillMatchService {
    private final ActivityTypeMapper activityTypeMapper;
    private final DeepSeekClient deepSeekClient;

    /**
     * 构造函数，注入活动分类 Mapper 和 AI 客户端。
     * @param activityTypeMapper 活动分类数据访问层
     * @param deepSeekClient     DeepSeek AI 客户端
     */
    public AiSkillMatchService(ActivityTypeMapper activityTypeMapper, DeepSeekClient deepSeekClient) {
        this.activityTypeMapper = activityTypeMapper;
        this.deepSeekClient = deepSeekClient;
    }

    /**
     * 根据学生技能标签匹配推荐的活动分类 ID 列表。
     * 先尝试 AI 语义匹配，失败则使用本地关键词规则匹配。
     * @param skillTags 学生技能标签（如"沟通、摄影、急救"）
     * @return 逗号分隔的分类 ID 字符串，如 "1,3,5"
     */
    public String matchRecommendedTypeIds(String skillTags) {
        List<ActivityType> types = activityTypeMapper.selectList(new LambdaQueryWrapper<ActivityType>().orderByAsc(ActivityType::getId));
        if (types == null || types.isEmpty() || !StringUtils.hasText(skillTags)) return "";

        Set<Long> matchedIds = inferMatchedTypeIdsByAi(skillTags, types).orElseGet(() -> inferMatchedTypeIds(skillTags, types));
        return matchedIds.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 构建 AI 匹配提示词，包含学生技能和所有可选活动分类。
     * @param skillTags 学生技能标签
     * @param types     所有活动分类列表
     * @return AI 提示词文本
     */
    private String buildPrompt(String skillTags, List<ActivityType> types) {
        String typeText = types.stream()
                .map(type -> type.getId() + ":" + type.getTypeName())
                .collect(Collectors.joining("；"));
        return "这些技能特长与已经存在的活动分类中哪些相匹配且符合？用户技能特长：" + skillTags + "。已存在活动分类：" + typeText + "。请只返回匹配分类ID。";
    }

    /**
     * 调用 DeepSeek AI 进行技能-分类智能匹配。
     * @param skillTags 学生技能标签
     * @param types     所有活动分类列表
     * @return 匹配的分类 ID 集合，AI 不可用时返回 Optional.empty()
     */
    private Optional<Set<Long>> inferMatchedTypeIdsByAi(String skillTags, List<ActivityType> types) {
        String system = "你是高校志愿活动分类匹配助手。根据用户技能，从给定活动分类中选择最匹配的分类ID。只返回JSON：{\"ids\":[1,2]}，不要输出其他内容。";
        Optional<java.util.Map<String, Object>> ai = deepSeekClient.chatJsonObject(system, buildPrompt(skillTags, types));
        if (!ai.isPresent()) return Optional.empty();
        Object ids = ai.get().get("ids");
        if (!(ids instanceof List)) return Optional.empty();
        Set<Long> result = new LinkedHashSet<>();
        for (Object id : (List<?>) ids) {
            try {
                result.add(Long.parseLong(String.valueOf(id)));
            } catch (Exception ignored) {
            }
        }
        return result.isEmpty() ? Optional.empty() : Optional.of(result);
    }

    /**
     * 本地关键词规则匹配（AI 不可用时的兜底方案）。
     * 将技能标签与各分类的内置关键词集合进行匹配。
     * @param skillTags 学生技能标签
     * @param types     所有活动分类列表
     * @return 匹配的分类 ID 集合
     */
    private Set<Long> inferMatchedTypeIds(String skillTags, List<ActivityType> types) {
        String text = normalize(skillTags);
        Set<Long> ids = new LinkedHashSet<>();
        for (ActivityType type : types) {
            String typeName = type.getTypeName();
            if (matchesType(text, typeName)) ids.add(type.getId());
        }
        if (ids.isEmpty() && containsAny(text, "沟通", "表达", "讲解", "宣传", "组织", "协调", "秩序", "引导", "服务", "责任心", "团队")) {
            addByName(ids, types, "校园服务", "社区服务");
        }
        return ids;
    }

    /**
     * 判断标准化后的技能文本是否匹配指定分类名称。
     * 每种分类有预定义的关键词集合，技能包含任一关键词即视为匹配。
     * @param text     标准化后的技能文本
     * @param typeName 分类名称
     * @return 是否匹配
     */
    private boolean matchesType(String text, String typeName) {
        if (!StringUtils.hasText(typeName)) return false;
        if (typeName.contains("校园")) return containsAny(text, "校园", "迎新", "路线", "引导", "搬运", "电脑", "办公", "组织", "协调");
        if (typeName.contains("社区")) return containsAny(text, "社区", "沟通", "表达", "讲解", "宣传", "秩序", "引导", "反诈", "服务", "普通话");
        if (typeName.contains("环保")) return containsAny(text, "环保", "垃圾", "分类", "海洋", "植物", "生态", "户外", "记录", "水质", "低碳");
        if (typeName.contains("支教") || typeName.contains("助学")) return containsAny(text, "教学", "支教", "辅导", "家教", "阅读", "科学", "实验", "耐心", "英语", "数学", "语文", "python");
        if (typeName.contains("赛事")) return containsAny(text, "赛事", "体育", "马拉松", "检录", "补给", "计时", "急救", "医疗", "体能");
        if (typeName.contains("老人") || typeName.contains("养老")) return containsAny(text, "老人", "敬老", "陪伴", "耐心", "文艺", "唱歌", "朗诵", "手机", "护理");
        if (typeName.contains("文化")) return containsAny(text, "文化", "历史", "讲解", "写作", "摄影", "设计", "博物馆", "表达", "朗诵", "新媒体");
        if (typeName.contains("应急") || typeName.contains("救援")) return containsAny(text, "应急", "急救", "救援", "医疗", "安全", "消防", "护理", "救护");
        return containsAny(text, normalize(typeName));
    }

    /**
     * 按分类名称将匹配的分类 ID 加入结果集合。
     * @param ids   结果 ID 集合
     * @param types 所有分类列表
     * @param names 要匹配的分类名称
     */
    private void addByName(Set<Long> ids, List<ActivityType> types, String... names) {
        Set<String> targets = new LinkedHashSet<>(Arrays.asList(names));
        types.stream()
                .filter(type -> targets.contains(type.getTypeName()))
                .map(ActivityType::getId)
                .forEach(ids::add);
    }

    /**
     * 判断文本是否包含任意一个关键词。
     * @param text     待检查文本
     * @param keywords 关键词数组
     * @return 包含任一关键词返回 true
     */
    private boolean containsAny(String text, String... keywords) {
        return Arrays.stream(keywords).map(this::normalize).anyMatch(text::contains);
    }

    /**
     * 文本标准化：转小写、统一标点符号、去除首尾空格。
     * @param text 原始文本
     * @return 标准化后的文本
     */
    private String normalize(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).replace("，", "、").replace(",", "、").trim();
    }
}
