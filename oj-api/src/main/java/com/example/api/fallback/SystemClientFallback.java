package com.example.api.fallback;

import com.example.api.client.SystemClient;
import com.example.api.dto.ProblemDTO;
import com.example.api.dto.ProblemListDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * SystemClient Feign 降级实现（oj-system 服务不可用时触发）
 */
@Component
public class SystemClientFallback implements SystemClient {

    private static final Logger log = LoggerFactory.getLogger(SystemClientFallback.class);

    @Override
    public ProblemDTO getProblemDetail(String problemId) {
        log.warn("SystemClient.getProblemDetail 降级, problemId={}", problemId);
        return null;
    }

    @Override
    public ProblemDTO getProblemForJudge(String problemId) {
        log.warn("SystemClient.getProblemForJudge 降级, problemId={}", problemId);
        return null;
    }

    @Override
    public void updateHotCount(String problemListId, Integer delta) {
        log.warn("SystemClient.updateHotCount 降级, problemListId={}, delta={}", problemListId, delta);
    }

    @Override
    public List<ProblemListDTO> getHotProblemLists(String type, Integer top) {
        log.warn("SystemClient.getHotProblemLists 降级, type={}, top={}", type, top);
        return Collections.emptyList();
    }
}
