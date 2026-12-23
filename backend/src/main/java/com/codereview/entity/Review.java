package com.codereview.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "reviews")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String projectId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String projectName;

    @Column(nullable = false)
    private String language;

    @Enumerated(EnumType.STRING)
    private UploadType uploadType;

    @Column(nullable = false)
    private int reviewScore;

    @Column(columnDefinition = "TEXT")
    private String summary;

    // Complexity Metrics
    private int classCount;
    private int methodCount;
    private int cyclomaticComplexity;
    private int linesOfCode;
    private double avgMethodLength;
    private double maintainabilityIndex;

    // Generated Documentation & AI Refactoring
    @Column(columnDefinition = "TEXT")
    private String classDocumentation;

    @Column(columnDefinition = "TEXT")
    private String methodDocumentation;

    @Column(columnDefinition = "TEXT")
    private String readmeSummary;

    @Column(columnDefinition = "TEXT")
    private String refactoredCode;

    @Column(columnDefinition = "TEXT")
    private String unitTestSuggestions;

    @Builder.Default
    private Instant createdAt = Instant.now();
}
