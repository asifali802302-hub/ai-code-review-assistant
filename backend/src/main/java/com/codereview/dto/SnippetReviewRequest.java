package com.codereview.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SnippetReviewRequest {
    @NotBlank(message = "Project or file name is required")
    private String projectName;

    @NotBlank(message = "Source code cannot be empty")
    private String code;

    private String language = "java";
}
