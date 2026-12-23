package com.codereview.controller;

import com.codereview.dto.ReviewResponseDto;
import com.codereview.dto.SnippetReviewRequest;
import com.codereview.security.UserDetailsImpl;
import com.codereview.service.CodeReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Tag(name = "Code Reviews", description = "Submit code snippets/projects, view review history, and export PDF/Markdown/HTML reports")
public class ReviewController {

    private final CodeReviewService codeReviewService;

    @PostMapping("/snippet")
    @Operation(summary = "Analyze a pasted Java code snippet")
    public ResponseEntity<ReviewResponseDto> reviewSnippet(
            @Valid @RequestBody SnippetReviewRequest request,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        return ResponseEntity.ok(codeReviewService.reviewSnippet(request, principal));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Analyze uploaded .java files or a .zip project archive")
    public ResponseEntity<ReviewResponseDto> reviewUpload(
            @RequestParam(value = "projectName", required = false, defaultValue = "Uploaded Project") String projectName,
            @RequestPart("files") MultipartFile[] files,
            @AuthenticationPrincipal UserDetailsImpl principal) throws IOException {
        return ResponseEntity.ok(codeReviewService.reviewUploadedFiles(projectName, files, principal));
    }

    @GetMapping
    @Operation(summary = "List all code reviews for the authenticated user, with optional search query")
    public ResponseEntity<List<ReviewResponseDto>> listReviews(
            @RequestParam(value = "q", required = false) String query,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        return ResponseEntity.ok(codeReviewService.listReviews(principal, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get full review detail by review ID")
    public ResponseEntity<ReviewResponseDto> getReview(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        return ResponseEntity.ok(codeReviewService.getReviewById(id, principal));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a review by ID")
    public ResponseEntity<Map<String, String>> deleteReview(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        codeReviewService.deleteReview(id, principal);
        return ResponseEntity.ok(Map.of("message", "Review deleted successfully"));
    }

    @GetMapping("/{id}/export/pdf")
    @Operation(summary = "Export review report as PDF")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        byte[] pdfBytes = codeReviewService.exportPdf(id, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"code-review-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/{id}/export/markdown")
    @Operation(summary = "Export review report as Markdown (.md)")
    public ResponseEntity<byte[]> exportMarkdown(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        String md = codeReviewService.exportMarkdown(id, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"code-review-" + id + ".md\"")
                .contentType(new MediaType("text", "markdown", StandardCharsets.UTF_8))
                .body(md.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/{id}/export/html")
    @Operation(summary = "Export review report as HTML (.html)")
    public ResponseEntity<byte[]> exportHtml(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetailsImpl principal) {
        String html = codeReviewService.exportHtml(id, principal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"code-review-" + id + ".html\"")
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(html.getBytes(StandardCharsets.UTF_8));
    }
}
