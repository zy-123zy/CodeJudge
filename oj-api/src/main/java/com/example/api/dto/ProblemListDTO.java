package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题单信息 DTO（跨服务 Feign 传输）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProblemListDTO {

    private String id;
    private String name;
    private String type;
    private Integer completeCount;
    private String coverUrl;
}
