package com.codereview.dto;

import com.codereview.entity.UploadType;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponseDto {
    private String id;
    private String projectId;
    private String projectName;
    private String language;
    private UploadType uploadType;
    private int fileCount;
    private String sourceCodePreview;
    private int reviewScore;
    private String summary;
    private ComplexityMetricsDto complexityMetrics;
    private String classDocumentation;
    private String methodDocumentation;
    private String readmeSummary;
    private String refactoredCode;
    private String unitTestSuggestions;
    private List<FindingDto> findings;
    private Map<String, Long> severityCounts;
    private Map<String, Long> analyzerCounts;
    private Instant createdAt;
}
