package com.codereview.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "projects")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String projectName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UploadType uploadType;

    @Column(nullable = false)
    @Builder.Default
    private String language = "java";

    @Builder.Default
    private int fileCount = 1;

    @Column(columnDefinition = "TEXT")
    private String sourceCodePreview;

    @Builder.Default
    private Instant createdAt = Instant.now();
}
