package com.example.common.core.constant;

/**
 * Redis Key 前缀模板
 */
public final class RedisKey {

    private RedisKey() {
        // 工具类禁止实例化
    }

    /** 题目详情缓存 */
    public static final String PROBLEM_DETAIL = "problem:detail:";

    /** 热门题单缓存 */
    public static final String PROBLEM_LIST_HOT = "problem:list:hot:";

    /** 题单进度缓存 */
    public static final String PROBLEM_LIST_PROGRESS = "problem-list:progress:";

    /** 题单完成去重标记（user:list -> 1） */
    public static final String PROBLEM_LIST_COMPLETED = "problem-list:completed:";

    /** 全站排行榜 */
    public static final String LEADERBOARD_ALL = "leaderboard:all";

    /** 周排行榜 */
    public static final String LEADERBOARD_WEEK = "leaderboard:week:";

    /** 月排行榜 */
    public static final String LEADERBOARD_MONTH = "leaderboard:month:";

    /** 题单排行榜 */
    public static final String LEADERBOARD_PROBLEM_LIST = "leaderboard:problem-list:";

    /** 搜索热词 */
    public static final String SEARCH_HOTWORD = "search:hotword";

    /** 防重提交限流 */
    public static final String RATE_LIMIT_SUBMIT = "rate-limit:submit:";

    /** 用户统计缓存 */
    public static final String USER_STATS = "user:stats:";

    /** JWT Session 版本（用于登出使旧 Token 失效） */
    public static final String JWT_SESSION_VERSION = "jwt:session:version:";

    /**
     * 构建题目详情 key
     */
    public static String problemDetailKey(Object problemId) {
        return PROBLEM_DETAIL + problemId;
    }

    /**
     * 构建热门题单 key
     */
    public static String problemListHotKey(Object type) {
        return PROBLEM_LIST_HOT + type;
    }

    /**
     * 构建防重提交 key
     */
    public static String rateLimitSubmitKey(Object userId) {
        return RATE_LIMIT_SUBMIT + userId;
    }

    /**
     * 构建用户统计 key
     */
    public static String userStatsKey(Object userId) {
        return USER_STATS + userId;
    }

    /**
     * 构建题单完成去重 key
     */
    public static String problemListCompletedKey(Object userId, Object listId) {
        return PROBLEM_LIST_COMPLETED + userId + ":" + listId;
    }

    /**
     * 构建 JWT Session 版本 key
     */
    public static String jwtSessionVersionKey(Object userId) {
        return JWT_SESSION_VERSION + userId;
    }
}
