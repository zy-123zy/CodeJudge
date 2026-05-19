package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提交信息 DTO（跨服务 Feign 传输）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionDTO {

    private String id;
    private String problemId;
    private String problemTitle;
    private String userId;
    private String language;
    private String code;
    private String status;
    private Integer timeUsed;
    private Integer memoryUsed;
}
