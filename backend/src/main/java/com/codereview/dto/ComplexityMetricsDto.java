package com.codereview.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplexityMetricsDto {
    private int classCount;
    private int methodCount;
    private int cyclomaticComplexity;
    private int linesOfCode;
    private double avgMethodLength;
    private double maintainabilityIndex;
}
