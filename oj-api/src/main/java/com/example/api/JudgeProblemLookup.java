package com.example.api;

import com.example.api.dto.ProblemDTO;

public interface JudgeProblemLookup {
    ProblemDTO getProblemForJudge(String problemId);
}
