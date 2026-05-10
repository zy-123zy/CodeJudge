package com.example.system.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.result.R;
import com.example.system.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 排行榜 Controller
 */
@Tag(name = "排行榜", description = "全站 / 周期 / 题单排行榜与个人排名")
@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    @Autowired
    private LeaderboardService leaderboardService;

    /**
     * 全站排行榜 Top100（公开）
     */
    @Operation(summary = "全站排行榜 Top100")
    @GetMapping
    public R<List<Map<String, Object>>> getAllLeaderboard() {
        List<Map<String, Object>> list = leaderboardService.getAllLeaderboard();
        return R.ok(list);
    }

    /**
     * 周期排行榜：week / month（公开）
     */
    @Operation(summary = "周期排行榜（周榜 / 月榜）")
    @GetMapping("/{type}")
    public R<List<Map<String, Object>>> getPeriodLeaderboard(@PathVariable String type) {
        if (!"week".equals(type) && !"month".equals(type)) {
            return R.fail(400, "排行榜类型无效，仅支持 week / month");
        }
        List<Map<String, Object>> list = leaderboardService.getPeriodLeaderboard(type);
        return R.ok(list);
    }

    /**
     * 个人排名（需 JWT 鉴权）
     */
    @Operation(summary = "个人排名与击败百分比")
    @GetMapping("/self")
    public R<Map<String, Object>> getSelfRank(
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String userId) {
        if (userId == null || userId.isEmpty()) {
            return R.fail(401, "请先登录");
        }
        Map<String, Object> rank = leaderboardService.getSelfRank(userId);
        return R.ok(rank);
    }

    /**
     * 题单排行榜（公开）
     */
    @Operation(summary = "题单排行榜")
    @GetMapping("/problem-list/{id}")
    public R<List<Map<String, Object>>> getProblemListLeaderboard(@PathVariable String id) {
        List<Map<String, Object>> list = leaderboardService.getProblemListLeaderboard(id);
        return R.ok(list);
    }
}
