package com.codereview.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_findings")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewFinding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String reviewId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalyzerType analyzer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(nullable = false)
    private String issue;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(columnDefinition = "TEXT")
    private String suggestion;

    private String fileName;
    private int lineNumber;
}
