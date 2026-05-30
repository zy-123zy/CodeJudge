package com.example.judge.service;

import com.example.api.dto.SubmissionDTO;
import com.example.common.core.constant.Constants;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.JudgeSubmissionMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SubmissionQueryService {
    private final JudgeSubmissionMapper submissionMapper;

    public SubmissionQueryService(JudgeSubmissionMapper submissionMapper) {
        this.submissionMapper = submissionMapper;
    }

    public List<SubmissionDTO> listUserSubmissions(String userId, String status, Integer pageNum, Integer pageSize) {
        int safePageNum = Math.max(pageNum == null ? 1 : pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize == null ? Constants.DEFAULT_PAGE_SIZE : pageSize, 1),
                Constants.MAX_PAGE_SIZE);
        int offset = (safePageNum - 1) * safePageSize;
        List<Submission> submissions = submissionMapper.selectByUserIdPaged(userId, status, offset, safePageSize);
        return submissions.stream().map(s -> SubmissionDTO.builder()
                .id(s.getId())
                .problemId(s.getProblemId())
                .userId(s.getUserId())
                .language(s.getLanguage())
                .status(s.getStatus())
                .timeUsed(s.getTimeUsed())
                .memoryUsed(s.getMemoryUsed())
                .build()).collect(Collectors.toList());
    }

    public long countUserSubmissions(String userId, String status) {
        return submissionMapper.countByUserIdFiltered(userId, status);
    }
}
