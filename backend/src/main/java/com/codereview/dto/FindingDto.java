package com.codereview.dto;

import com.codereview.entity.AnalyzerType;
import com.codereview.entity.Severity;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindingDto {
    private String id;
    private AnalyzerType analyzer;
    private Severity severity;
    private String issue;
    private String explanation;
    private String suggestion;
    private String fileName;
    private int lineNumber;
}
