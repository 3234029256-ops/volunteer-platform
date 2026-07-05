package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.volunteer.config.LoginUser;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Activity;
import com.example.volunteer.entity.User;
import com.example.volunteer.mapper.ActivityMapper;
import com.example.volunteer.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 智能助手服务
 * 提供三大 AI 对话场景和个性化活动推荐：
 * 1. registerChat      - 智能注册引导对话（逐步收集用户信息）
 * 2. activityPolish    - 活动文案润色（生成3种风格的标题/简介/要求）
 * 3. activityGuideChat - 活动策划向导（根据活动名称自动补全草稿）
 * 4. recommendActivities - 基于技能匹配的个性化活动推荐
 *
 * 所有 AI 功能均有本地规则兜底（AI 不可用时自动降级），AI Key 不进入前端。
 */
@Service
public class AiService {
    private final ActivityMapper activityMapper;
    private final UserMapper userMapper;
    private final ActivityService activityService;
    private final AiSkillMatchService aiSkillMatchService;
    private final DeepSeekClient deepSeekClient;

    /**
     * 构造函数，注入活动、用户 Mapper 和三个 Service。
     */
    public AiService(ActivityMapper activityMapper, UserMapper userMapper, ActivityService activityService, AiSkillMatchService aiSkillMatchService, DeepSeekClient deepSeekClient) {
        this.activityMapper = activityMapper;
        this.userMapper = userMapper;
        this.activityService = activityService;
        this.aiSkillMatchService = aiSkillMatchService;
        this.deepSeekClient = deepSeekClient;
    }

    // ========================================================================
    // 场景一：智能注册引导对话
    // ========================================================================

    /**
     * AI 智能注册引导对话。按顺序引导用户填写：姓名→手机号→学院→专业→学号→技能特长。
     * 每轮对话推进一个字段，全部完成后生成信息汇总。密码不传给 AI。
     *
     * @param body 包含 draftProfile（当前草稿）、step（当前步骤）、userMessage（用户输入）
     * @return Map 包含 assistantMessage、nextStep、draftProfile、completed、missingFields
     */
    public Map<String, Object> registerChat(Map<String, Object> body) {
        Map<String, Object> draft = map(body.get("draftProfile"));
        String step = str(body.get("step"));
        String userMessage = str(body.get("userMessage"));
        String field = normalizeRegisterField(step);
        if (StringUtils.hasText(field) && !"password".equals(field)) draft.put(field, sanitizeFieldValue(field, userMessage));

        List<String> order = Arrays.asList("real_name", "phone", "college", "major", "username", "skill_tags");
        String next = order.stream().filter(k -> !StringUtils.hasText(str(draft.get(k)))).findFirst().orElse("completed");
        boolean completed = "completed".equals(next);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("assistantMessage", completed ? summaryMessage(draft) : nextQuestion(next, draft));
        res.put("nextStep", next);
        res.put("draftProfile", draft);
        res.put("completed", completed);
        res.put("missingFields", order.stream().filter(k -> !StringUtils.hasText(str(draft.get(k)))).collect(Collectors.toList()));
        return enhanceRegisterChatWithAi(res, draft, next, completed);
    }

    // ========================================================================
    // 场景二：活动文案润色
    // ========================================================================

    /**
     * AI 活动文案润色。根据活动名称和目标字段，生成 3 种风格版本：
     * 温暖治愈系、热血行动派、简洁正式版。
     *
     * 支持目标字段：title（标题）、description（简介）、requirement（要求）、skill_required（技能标签）。
     * 优先使用 DeepSeek 生成，失败则使用内置模板兜底。
     *
     * @param body 包含 activityDraft、activityName、applyTarget、taskType
     * @return Map 包含 versions、suggestions、reason
     */
    public Map<String, Object> activityPolish(Map<String, Object> body) {
        Map<String, Object> draft = map(body.get("activityDraft"));
        String activityName = str(body.get("activityName"));
        if (!StringUtils.hasText(activityName)) activityName = str(draft.get("title"));

        Map<String, Object> res = new LinkedHashMap<>();
        if (!StringUtils.hasText(activityName)) {
            res.put("versions", Collections.emptyList());
            res.put("suggestions", Collections.emptyList());
            res.put("reason", "请先输入活动名称以使用 AI。 ");
            return res;
        }

        String applyTarget = str(body.get("applyTarget"));
        if (!StringUtils.hasText(applyTarget)) applyTarget = "description";
        String taskType = str(body.get("taskType"));

        String location = str(draft.get("location"));
        String cleanName = activityName.replace("活动", "").trim();
        if (!StringUtils.hasText(cleanName)) cleanName = activityName;

        List<Map<String, Object>> versions = new ArrayList<>();
        if ("title".equals(applyTarget)) {
            versions.add(version("热血行动派", buildTitle(cleanName, "反诈同行"), promptHighlight(taskType, activityName), "title"));
            versions.add(version("温暖治愈系", buildTitle(cleanName, "守护平安"), promptHighlight(taskType, activityName), "title"));
            versions.add(version("简洁正式版", cleanName + "志愿宣传活动", promptHighlight(taskType, activityName), "title"));
        } else if ("skill_required".equals(applyTarget)) {
            String skills = skillsByTitle(activityName);
            versions.add(version("技能标签", skills, promptHighlight(taskType, activityName), "skill_required"));
        } else {
            versions.add(version("温暖治愈系", "description".equals(applyTarget) ? descriptionWarm(activityName, location) : requirementWarm(activityName), promptHighlight(taskType, activityName), applyTarget));
            versions.add(version("热血行动派", "description".equals(applyTarget) ? descriptionAction(activityName, location) : requirementAction(activityName), promptHighlight(taskType, activityName), applyTarget));
            versions.add(version("简洁正式版", "description".equals(applyTarget) ? descriptionFormal(activityName) : requirementFormal(), promptHighlight(taskType, activityName), applyTarget));
        }

        res.put("versions", versions);
        res.put("suggestions", Arrays.asList("本次任务：" + taskDescription(applyTarget), "生成依据：当前活动标题“" + activityName + "”"));
        res.put("reason", "已优先请求 DeepSeek 生成内容；如果模型不可用，则自动使用本地规则兜底。AI Key 不进入前端。 ");
        return enhanceActivityPolishWithAi(res, body, activityName, applyTarget, taskType);
    }

    // ========================================================================
    // 场景三：活动策划向导
    // ========================================================================

    /**
     * AI 活动策划向导。根据活动名称自动补全：简介、要求、所需技能。
     * 返回助手消息 + 更新的草稿 + 缺失字段列表。
     *
     * @param body 包含 activityDraft（当前草稿）、userMessage（用户补充描述）
     * @return Map 包含 assistantMessage、updatedDraft、missingFields、completed
     */
    public Map<String, Object> activityGuideChat(Map<String, Object> body) {
        Map<String, Object> draft = map(body.get("activityDraft"));
        String title = str(draft.get("title"));
        Map<String, Object> res = new LinkedHashMap<>();
        if (!StringUtils.hasText(title)) {
            res.put("assistantMessage", "请先输入活动名称，AI 活动策划助手才能给出建议。 ");
            res.put("updatedDraft", draft);
            res.put("missingFields", missingActivityFields(draft));
            res.put("completed", false);
            return res;
        }

        String msg = str(body.get("userMessage"));
        String source = StringUtils.hasText(msg) ? title + "。" + msg : title;
        if (!StringUtils.hasText(str(draft.get("description")))) draft.put("description", warmCopy(title, str(draft.get("location"))));
        if (!StringUtils.hasText(str(draft.get("requirement")))) draft.put("requirement", "责任心强，能够按时到岗；活动前请关注负责人通知并做好个人防护。 ");
        if (!StringUtils.hasText(str(draft.get("skill_required")))) draft.put("skill_required", extractSkills(source + " " + str(draft.get("description"))));

        res.put("assistantMessage", "我已根据活动名称补充活动策划草稿。接下来建议继续确认：活动地点、招募人数、志愿者任务、所需技能和安全提醒。 ");
        res.put("updatedDraft", draft);
        res.put("missingFields", missingActivityFields(draft));
        res.put("completed", missingActivityFields(draft).isEmpty());
        return enhanceActivityGuideWithAi(res, draft, msg);
    }

    // ========================================================================
    // 场景四：个性化活动推荐
    // ========================================================================

    /**
     * 基于学生技能标签的个性化活动推荐。
     * 流程：获取用户技能 → AI 匹配推荐分类 → 缓存结果 → 查推荐分类下的有效活动 →
     * 按匹配度评分排序 → AI 生成推荐理由 → 返回前 8 条。
     *
     * @return 推荐活动列表，每项含 matchScore、reason、matchedSkills、typeMatched
     */
    public List<Map<String, Object>> recommendActivities() {
        LoginUser login = UserContext.require();
        User user = userMapper.selectById(login.getId());
        if (user == null) return Collections.emptyList();

        String recommendedTypeText = str(user.getAiRecommendedTypeIds());
        if (!StringUtils.hasText(recommendedTypeText) && StringUtils.hasText(user.getSkillTags())) {
            recommendedTypeText = aiSkillMatchService.matchRecommendedTypeIds(user.getSkillTags());
            user.setAiRecommendedTypeIds(recommendedTypeText);
            userMapper.updateById(user);
        }
        Set<Long> typeIds = splitLongIds(recommendedTypeText);
        if (typeIds.isEmpty()) return Collections.emptyList();

        List<Activity> activities = activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getDeleted, 0)
                .ne(Activity::getStatus, "已结束")
                .in(Activity::getTypeId, typeIds));
        Set<String> skills = splitKeywords(user.getSkillTags());
        return activities.stream().map(a -> scoreActivity(a, skills, typeIds))
                .sorted((a, b) -> Integer.compare(((Number) b.get("matchScore")).intValue(), ((Number) a.get("matchScore")).intValue()))
                .limit(8)
                .collect(Collectors.toList());
    }

    // ========================================================================
    // AI 增强方法（调用 DeepSeek 优化本地生成结果）
    // ========================================================================

    /**
     * 调用 AI 增强注册引导的助手回复，失败则保留本地生成的默认回复。
     */
    private Map<String, Object> enhanceRegisterChatWithAi(Map<String, Object> fallback, Map<String, Object> draft, String next, boolean completed) {
        String system = "你是高校志愿者服务平台注册助手。根据注册草稿和下一步字段，生成一句友好、简洁、适合中文界面的助手回复。不要询问密码，不要编造资料。只返回JSON：{\"assistantMessage\":\"...\"}";
        String user = "注册草稿：" + draft + "；下一步字段：" + next + "；是否已完成：" + completed + "；当前默认回复：" + fallback.get("assistantMessage");
        Optional<Map<String, Object>> ai = deepSeekClient.chatJsonObject(system, user);
        if (ai.isPresent() && StringUtils.hasText(str(ai.get().get("assistantMessage")))) {
            fallback.put("assistantMessage", str(ai.get().get("assistantMessage")));
            fallback.put("aiProvider", "deepseek");
        } else {
            fallback.put("aiProvider", "fallback");
        }
        return fallback;
    }

    /**
     * 调用 AI 增强活动文案润色结果，失败则保留本地模板生成的版本。
     * AI 约束：不编造时间、地点、人数、主办单位、证书或奖励。
     */
    private Map<String, Object> enhanceActivityPolishWithAi(Map<String, Object> fallback, Map<String, Object> body, String activityName, String applyTarget, String taskType) {
        String system = "你是高校志愿者服务平台的活动文案助手。请根据任务生成内容，不编造时间、地点、人数、主办单位、证书或奖励。只返回JSON对象，字段包含versions、suggestions、reason。versions中每项必须包含styleName、content、highlights、applyTarget，且applyTarget必须原样使用用户给出的回填字段英文值。";
        String user = "当前活动名称：" + activityName + "；当前任务：" + taskType + "；回填字段：" + applyTarget + "；活动草稿：" + map(body.get("activityDraft"));
        Optional<Map<String, Object>> ai = deepSeekClient.chatJsonObject(system, user);
        if (ai.isPresent()) {
            Object versions = ai.get().get("versions");
            if (versions instanceof List && !((List<?>) versions).isEmpty()) {
                fallback.put("versions", versions);
                Object suggestions = ai.get().get("suggestions");
                if (suggestions instanceof List) fallback.put("suggestions", suggestions);
                fallback.put("reason", StringUtils.hasText(str(ai.get().get("reason"))) ? str(ai.get().get("reason")) : "内容由 DeepSeek 生成，请人工确认后使用。");
                fallback.put("aiProvider", "deepseek");
                return fallback;
            }
        }
        fallback.put("aiProvider", "fallback");
        return fallback;
    }

    /**
     * 调用 AI 增强活动策划草稿，合并 AI 返回的字段到草稿中。
     */
    private Map<String, Object> enhanceActivityGuideWithAi(Map<String, Object> fallback, Map<String, Object> draft, String userMessage) {
        String system = "你是高校志愿者服务平台的活动策划助手。根据活动草稿和用户补充，完善活动简介、活动要求、所需技能，并给出一句助手回复。不要编造时间、地点、证书、奖励。只返回JSON：{\"assistantMessage\":\"...\",\"updatedDraft\":{...}}";
        String user = "活动草稿：" + draft + "；用户补充：" + userMessage;
        Optional<Map<String, Object>> ai = deepSeekClient.chatJsonObject(system, user);
        if (ai.isPresent()) {
            Map<String, Object> updated = map(ai.get().get("updatedDraft"));
            if (!updated.isEmpty()) {
                updated.forEach((k, v) -> {
                    if (v != null && StringUtils.hasText(String.valueOf(v))) draft.put(k, v);
                });
                fallback.put("updatedDraft", draft);
                fallback.put("missingFields", missingActivityFields(draft));
                fallback.put("completed", missingActivityFields(draft).isEmpty());
            }
            if (StringUtils.hasText(str(ai.get().get("assistantMessage")))) fallback.put("assistantMessage", str(ai.get().get("assistantMessage")));
            fallback.put("aiProvider", "deepseek");
        } else {
            fallback.put("aiProvider", "fallback");
        }
        return fallback;
    }

    /**
     * 调用 AI 生成个性化推荐理由（50字以内），失败则使用规则生成的默认理由。
     */
    private Map<String, Object> enhanceRecommendationReasonWithAi(Map<String, Object> fallback, Activity activity, Set<String> skills, List<String> matched) {
        String system = "你是高校志愿活动推荐助手。根据学生技能和活动信息，生成一句真实、简洁的推荐理由，50字以内。不要编造学生能力或活动事实。只返回JSON：{\"reason\":\"...\"}";
        String user = "学生技能：" + skills + "；命中技能：" + matched + "；活动标题：" + str(activity.getTitle()) + "；活动简介：" + str(activity.getDescription()) + "；活动要求：" + str(activity.getRequirement()) + "；所需技能：" + str(activity.getSkillRequired());
        Optional<Map<String, Object>> ai = deepSeekClient.chatJsonObject(system, user);
        if (ai.isPresent() && StringUtils.hasText(str(ai.get().get("reason")))) {
            fallback.put("reason", str(ai.get().get("reason")));
            fallback.put("aiProvider", "deepseek");
        } else {
            fallback.put("aiProvider", "fallback");
        }
        return fallback;
    }

    // ========================================================================
    // 活动评分与推荐
    // ========================================================================

    /**
     * 对活动进行匹配度评分。
     * 评分规则：基础 72 分 + 匹配技能数×8 + 报名中状态额外+8，上限 98 分。
     * 分类匹配也纳入评分（通过 typeMatched 标记）。
     */
    private Map<String, Object> scoreActivity(Activity a, Set<String> skills, Set<Long> recommendedTypeIds) {
        String haystack = String.join(" ", str(a.getTitle()), str(a.getDescription()), str(a.getRequirement()), str(a.getSkillRequired()));
        List<String> matched = skills.stream().filter(s -> haystack.contains(s)).collect(Collectors.toList());
        boolean typeMatched = a.getTypeId() != null && recommendedTypeIds.contains(a.getTypeId());
        int score = Math.min(98, 72 + matched.size() * 8 + ("报名中".equals(a.getStatus()) ? 8 : 0));
        Map<String, Object> m = activityService.activityVo(a);
        m.put("activityId", a.getId());
        m.put("matchScore", score);
        m.put("reason", matched.isEmpty()
                ? "AI 判断你的技能特长与该活动分类匹配，适合优先了解。"
                : "你的技能“" + String.join("、", matched) + "”与该活动任务及分类匹配。 ");
        m.put("matchedSkills", matched);
        m.put("typeMatched", typeMatched);
        return enhanceRecommendationReasonWithAi(m, a, skills, matched);
    }

    // ========================================================================
    // 注册引导辅助方法
    // ========================================================================

    /** 生成注册下一步的引导问题 */
    private String nextQuestion(String next, Map<String, Object> draft) {
        String name = str(draft.get("real_name"));
        switch (next) {
            case "phone": return "好的，" + (StringUtils.hasText(name) ? name : "同学") + "。这个名字会出现在志愿服务记录中。接下来请填写手机号。";
            case "college": return "手机号已记录，将用于活动通知。接下来请告诉我你的学院。";
            case "major": return "收到。你的专业或班级是什么？";
            case "username": return "了解啦。再告诉我你的学号，它将作为登录账号。";
            case "password": return "已记录学号。请设置账号密码，密码只用于注册提交，不会发送给 AI 分析。";
            case "skill_tags": return "最后一个必填项：你的技能特长是什么？比如 Python、摄影、急救证、沟通表达。";
            default: return "先告诉我你的姓名吧。";
        }
    }

    /** 生成注册信息汇总（密码不显示） */
    private String summaryMessage(Map<String, Object> draft) {
        return "太棒了！我已整理好你的注册信息：\n- 姓名：" + str(draft.get("real_name")) + "\n- 手机：" + maskPhone(str(draft.get("phone"))) + "\n- 学院：" + str(draft.get("college")) + "\n- 专业 / 班级：" + str(draft.get("major")) + "\n- 学号：" + str(draft.get("username")) + "\n- 技能：" + str(draft.get("skill_tags")) + "\n确认无误后点击提交注册。";
    }

    /** 标准化注册步骤字段名 */
    private String normalizeRegisterField(String step) {
        if ("name".equals(step)) return "real_name";
        if ("studentNo".equals(step)) return "username";
        if ("skillTags".equals(step)) return "skill_tags";
        return step;
    }

    /** 清洗用户输入的字段值（技能字段去除"我会""也会"等前缀） */
    private String sanitizeFieldValue(String field, String value) {
        if ("skill_tags".equals(field)) return value.replace("我会", "").replace("也会", "、").replace("，", "、").trim();
        return value.trim();
    }

    // ========================================================================
    // 活动文案本地模板方法
    // ========================================================================

    /** 生成 AI 提示说明 */
    private String promptHighlight(String taskType, String activityName) {
        return "已向 AI 提出：" + (StringUtils.hasText(taskType) ? taskType : "根据当前活动标题生成内容") + "，当前活动标题为“" + activityName + "”";
    }

    /** 任务描述文本 */
    private String taskDescription(String field) {
        switch (field) {
            case "title": return "为当前活动名称进行活动名称润色";
            case "description": return "根据当前活动标题生成活动简介";
            case "requirement": return "根据当前活动标题生成活动要求";
            case "skill_required": return "根据当前活动标题生成所需技能";
            default: return "根据当前活动标题生成对应内容";
        }
    }

    /** 字段中文标签 */
    private String fieldLabel(String field) {
        switch (field) {
            case "title": return "活动名称";
            case "description": return "活动简介";
            case "requirement": return "活动要求";
            case "skill_required": return "所需技能";
            default: return field;
        }
    }

    /** 检查活动草稿缺失的必填字段 */
    private List<String> missingActivityFields(Map<String, Object> draft) {
        return Arrays.asList("title", "location", "description", "requirement", "skill_required").stream()
                .filter(k -> !StringUtils.hasText(str(draft.get(k))))
                .collect(Collectors.toList());
    }

    /** 构建文案版本 VO */
    private Map<String, Object> version(String styleName, String content, String highlights, String applyTarget) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("styleName", styleName);
        m.put("content", content);
        m.put("highlights", highlights);
        m.put("applyTarget", applyTarget);
        return m;
    }

    /** 构建活动标题 */
    private String buildTitle(String value, String suffix) {
        String base = value.replace("活动", "").trim();
        return "“" + base + "”" + suffix + "志愿活动";
    }

    // ---- 温暖治愈系模板 ----
    private String warmCopy(String value, String location) {
        return "在" + (StringUtils.hasText(location) ? location : "活动现场") + "，我们将一起开展“" + value + "”。这不仅是一次服务，更是一次看见需求、回应期待、传递温暖的行动。欢迎有热情、有责任心的同学加入，用认真和善意点亮身边的小小改变。";
    }

    private String descriptionWarm(String title, String location) {
        return "本活动以“" + title + "”为主题，在" + (StringUtils.hasText(location) ? location : "活动现场") + "开展宣传讲解、案例提醒和互动答疑，帮助服务对象提升风险识别与自我保护意识。欢迎有热情、有责任心的同学加入，用耐心讲解传递安全与温暖。";
    }

    private String requirementWarm(String title) {
        return "参与“" + title + "”的志愿者需责任心强，具备良好的沟通表达能力，能够耐心讲解活动内容，按时到岗并服从现场安排。";
    }

    // ---- 热血行动派模板 ----
    private String descriptionAction(String title, String location) {
        return "围绕“" + title + "”，志愿者将在" + (StringUtils.hasText(location) ? location : "指定地点") + "开展现场引导、宣传发放、案例讲解和互动提醒等服务，用清晰有力的行动帮助更多人增强防范意识。";
    }

    private String requirementAction(String title) {
        return "要求志愿者积极主动、守时守纪，能配合负责人完成“" + title + "”相关的现场引导、宣传讲解、秩序维护和服务支持等任务。";
    }

    // ---- 简洁正式版模板 ----
    private String descriptionFormal(String title) {
        return "本活动围绕“" + title + "”开展，主要内容包括现场宣传、知识讲解、资料发放、秩序协助和服务支持等志愿服务。";
    }

    private String requirementFormal() {
        return "报名同学需按时参加活动，服从负责人安排，具备基本沟通能力和团队协作意识，活动期间注意自身安全并遵守现场纪律。";
    }

    /** 根据活动标题关键词推断所需技能标签 */
    private String skillsByTitle(String title) {
        if (title.contains("反诈") || title.contains("诈骗")) return "沟通、讲解、宣传、秩序维护、责任心";
        if (title.contains("环保") || title.contains("垃圾") || title.contains("河")) return "环保、组织、沟通、团队协作、责任心";
        if (title.contains("摄影") || title.contains("宣传")) return "摄影、宣传、写作、设计、沟通";
        if (title.contains("支教") || title.contains("课堂")) return "教学、沟通、组织、耐心、责任心";
        return "沟通、责任心、团队协作、组织协调";
    }

    /** 根据消息内容推断活动标题 */
    private String inferTitle(String msg) {
        if (msg.contains("环保") || msg.contains("垃圾") || msg.contains("河")) return "环保清洁志愿行动";
        if (msg.contains("老人") || msg.contains("敬老")) return "敬老陪伴志愿服务";
        if (msg.contains("支教") || msg.contains("课堂")) return "公益支教志愿课堂";
        return "校园公益志愿服务";
    }

    /** 从文本中提取技能关键词 */
    private String extractSkills(String text) {
        List<String> candidates = Arrays.asList("摄影", "视频剪辑", "剪辑", "Python", "急救", "沟通", "讲解", "环保", "写作", "设计", "组织", "教学", "文艺", "数据整理", "宣传");
        List<String> matched = candidates.stream().filter(text::contains).distinct().collect(Collectors.toList());
        if (matched.isEmpty()) matched = Arrays.asList("沟通", "责任心", "团队协作");
        return String.join("、", matched);
    }

    // ========================================================================
    // 通用工具方法
    // ========================================================================

    /** 手机号脱敏：138****5678 */
    private String maskPhone(String phone) {
        return phone != null && phone.length() == 11 ? phone.substring(0, 3) + "****" + phone.substring(7) : phone;
    }

    /** 安全类型转换为 Map */
    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        if (value instanceof Map) return new LinkedHashMap<>((Map<String, Object>) value);
        return new LinkedHashMap<>();
    }

    /** 按分隔符拆分技能关键词 */
    private Set<String> splitKeywords(String text) {
        if (!StringUtils.hasText(text)) return new LinkedHashSet<>();
        return Arrays.stream(text.split("[、,，\\s/]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 按分隔符拆分分类 ID */
    private Set<Long> splitLongIds(String text) {
        if (!StringUtils.hasText(text)) return new LinkedHashSet<>();
        return Arrays.stream(text.split("[,，、\\s/]+"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(v -> {
                    try {
                        return Long.parseLong(v);
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 安全转换为字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
}
