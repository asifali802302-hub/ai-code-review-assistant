package com.codereview.service;

import com.codereview.dto.*;
import com.codereview.entity.*;
import com.codereview.repository.ProjectRepository;
import com.codereview.repository.ReviewFindingRepository;
import com.codereview.repository.ReviewRepository;
import com.codereview.security.UserDetailsImpl;
import com.codereview.service.AiReviewEngineService.AiReviewOutput;
import com.codereview.util.PdfReportGeneratorUtil;
import com.codereview.util.StaticCodeAnalyzerUtil;
import com.codereview.util.StaticCodeAnalyzerUtil.StaticAnalysisResult;
import com.codereview.util.ZipFileExtractorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CodeReviewService {

    private final ProjectRepository projectRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewFindingRepository findingRepository;
    private final AiReviewEngineService aiReviewEngineService;

    @Transactional
    public ReviewResponseDto reviewSnippet(SnippetReviewRequest req, UserDetailsImpl user) {
        String lang = req.getLanguage() != null && !req.getLanguage().isBlank() ? req.getLanguage().toLowerCase() : "java";
        String ext = switch (lang) {
            case "python" -> ".py";
            case "javascript" -> ".js";
            case "typescript" -> ".ts";
            default -> ".java";
        };
        String fileName = req.getProjectName().contains(".") ? req.getProjectName() : req.getProjectName().replaceAll("\\s+", "") + ext;
        Map<String, String> files = Map.of(fileName, req.getCode());

        return executeFullReviewPipeline(user.getId(), req.getProjectName(), UploadType.SNIPPET, lang, files);
    }

    @Transactional
    public ReviewResponseDto reviewUploadedFiles(String projectName, MultipartFile[] files, UserDetailsImpl user) throws IOException {
        Map<String, String> extracted = ZipFileExtractorUtil.extractSourceFiles(files);
        if (extracted.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No supported source files (.java, .py, .js, .ts) found in upload.");
        }

        boolean isZip = files != null && Arrays.stream(files).anyMatch(f ->
                f.getOriginalFilename() != null && f.getOriginalFilename().toLowerCase().endsWith(".zip"));
        UploadType uploadType = isZip ? UploadType.ZIP : UploadType.FILE;

        String firstFile = extracted.keySet().iterator().next();
        String lang = ZipFileExtractorUtil.detectLanguage(firstFile);
        String resolvedName = (projectName != null && !projectName.isBlank()) ? projectName.trim() : firstFile;

        return executeFullReviewPipeline(user.getId(), resolvedName, uploadType, lang, extracted);
    }

    private ReviewResponseDto executeFullReviewPipeline(
            String userId,
            String projectName,
            UploadType uploadType,
            String language,
            Map<String, String> files
    ) {
        String preview = files.values().stream().findFirst().orElse("");
        if (preview.length() > 4000) preview = preview.substring(0, 4000);

        Project project = projectRepository.save(Project.builder()
                .userId(userId)
                .projectName(projectName)
                .uploadType(uploadType)
                .language(language)
                .fileCount(files.size())
                .sourceCodePreview(preview)
                .build());

        // Stage 2: Static Analysis & AST Complexity
        StaticAnalysisResult staticResult = StaticCodeAnalyzerUtil.analyze(files, language);

        // Stage 3: AI Review & Docs Generation
        AiReviewOutput aiOutput = aiReviewEngineService.generateReview(projectName, files, language, staticResult);

        ComplexityMetricsDto metrics = staticResult.metrics();
        Review review = reviewRepository.save(Review.builder()
                .projectId(project.getId())
                .userId(userId)
                .projectName(projectName)
                .language(language)
                .uploadType(uploadType)
                .reviewScore(aiOutput.reviewScore())
                .summary(aiOutput.summary())
                .classCount(metrics.getClassCount())
                .methodCount(metrics.getMethodCount())
                .cyclomaticComplexity(metrics.getCyclomaticComplexity())
                .linesOfCode(metrics.getLinesOfCode())
                .avgMethodLength(metrics.getAvgMethodLength())
                .maintainabilityIndex(metrics.getMaintainabilityIndex())
                .classDocumentation(aiOutput.classDocumentation())
                .methodDocumentation(aiOutput.methodDocumentation())
                .readmeSummary(aiOutput.readmeSummary())
                .refactoredCode(aiOutput.refactoredCode())
                .unitTestSuggestions(aiOutput.unitTestSuggestions())
                .build());

        List<FindingDto> combined = new ArrayList<>();
        combined.addAll(staticResult.findings());
        combined.addAll(aiOutput.aiFindings());

        List<ReviewFinding> savedFindings = combined.stream()
                .map(dto -> findingRepository.save(ReviewFinding.builder()
                        .reviewId(review.getId())
                        .analyzer(dto.getAnalyzer())
                        .severity(dto.getSeverity())
                        .issue(dto.getIssue())
                        .explanation(dto.getExplanation())
                        .suggestion(dto.getSuggestion())
                        .fileName(dto.getFileName())
                        .lineNumber(dto.getLineNumber())
                        .build()))
                .toList();

        return toReviewResponse(review, project, savedFindings);
    }

    public List<ReviewResponseDto> listReviews(UserDetailsImpl user, String searchQuery) {
        List<Review> reviews = reviewRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        return reviews.stream()
                .filter(r -> searchQuery == null || searchQuery.isBlank()
                        || r.getProjectName().toLowerCase().contains(searchQuery.toLowerCase())
                        || r.getLanguage().toLowerCase().contains(searchQuery.toLowerCase()))
                .map(r -> {
                    Project proj = projectRepository.findById(r.getProjectId()).orElse(null);
                    List<ReviewFinding> findings = findingRepository.findByReviewIdOrderByLineNumberAsc(r.getId());
                    return toReviewResponse(r, proj, findings);
                })
                .toList();
    }

    public ReviewResponseDto getReviewById(String reviewId, UserDetailsImpl user) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review report not found"));
        if (!review.getUserId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to inspect this review");
        }
        Project proj = projectRepository.findById(review.getProjectId()).orElse(null);
        List<ReviewFinding> findings = findingRepository.findByReviewIdOrderByLineNumberAsc(review.getId());
        return toReviewResponse(review, proj, findings);
    }

    @Transactional
    public void deleteReview(String reviewId, UserDetailsImpl user) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        if (!review.getUserId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to delete this review");
        }
        findingRepository.deleteByReviewId(reviewId);
        reviewRepository.delete(review);
    }

    public byte[] exportPdf(String reviewId, UserDetailsImpl user) {
        Review review = getAuthorizedReview(reviewId, user);
        List<ReviewFinding> findings = findingRepository.findByReviewIdOrderByLineNumberAsc(reviewId);
        return PdfReportGeneratorUtil.generatePdf(review, findings);
    }

    public String exportMarkdown(String reviewId, UserDetailsImpl user) {
        Review review = getAuthorizedReview(reviewId, user);
        List<ReviewFinding> findings = findingRepository.findByReviewIdOrderByLineNumberAsc(reviewId);
        return PdfReportGeneratorUtil.generateMarkdown(review, findings);
    }

    public String exportHtml(String reviewId, UserDetailsImpl user) {
        Review review = getAuthorizedReview(reviewId, user);
        List<ReviewFinding> findings = findingRepository.findByReviewIdOrderByLineNumberAsc(reviewId);
        return PdfReportGeneratorUtil.generateHtml(review, findings);
    }

    private Review getAuthorizedReview(String reviewId, UserDetailsImpl user) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        if (!review.getUserId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized");
        }
        return review;
    }

    public static ReviewResponseDto toReviewResponse(Review r, Project p, List<ReviewFinding> findings) {
        Map<String, Long> severityCounts = new LinkedHashMap<>();
        for (Severity s : Severity.values()) severityCounts.put(s.name(), 0L);
        Map<String, Long> analyzerCounts = new LinkedHashMap<>();
        for (AnalyzerType a : AnalyzerType.values()) analyzerCounts.put(a.name(), 0L);

        List<FindingDto> findingDtos = findings.stream().map(f -> {
            severityCounts.merge(f.getSeverity().name(), 1L, Long::sum);
            analyzerCounts.merge(f.getAnalyzer().name(), 1L, Long::sum);
            return FindingDto.builder()
                    .id(f.getId())
                    .analyzer(f.getAnalyzer())
                    .severity(f.getSeverity())
                    .issue(f.getIssue())
                    .explanation(f.getExplanation())
                    .suggestion(f.getSuggestion())
                    .fileName(f.getFileName())
                    .lineNumber(f.getLineNumber())
                    .build();
        }).toList();

        return ReviewResponseDto.builder()
                .id(r.getId())
                .projectId(r.getProjectId())
                .projectName(r.getProjectName())
                .language(r.getLanguage())
                .uploadType(r.getUploadType())
                .fileCount(p != null ? p.getFileCount() : 1)
                .sourceCodePreview(p != null ? p.getSourceCodePreview() : "")
                .reviewScore(r.getReviewScore())
                .summary(r.getSummary())
                .complexityMetrics(ComplexityMetricsDto.builder()
                        .classCount(r.getClassCount())
                        .methodCount(r.getMethodCount())
                        .cyclomaticComplexity(r.getCyclomaticComplexity())
                        .linesOfCode(r.getLinesOfCode())
                        .avgMethodLength(r.getAvgMethodLength())
                        .maintainabilityIndex(r.getMaintainabilityIndex())
                        .build())
                .classDocumentation(r.getClassDocumentation())
                .methodDocumentation(r.getMethodDocumentation())
                .readmeSummary(r.getReadmeSummary())
                .refactoredCode(r.getRefactoredCode())
                .unitTestSuggestions(r.getUnitTestSuggestions())
                .findings(findingDtos)
                .severityCounts(severityCounts)
                .analyzerCounts(analyzerCounts)
                .createdAt(r.getCreatedAt())
                .build();
    }
}
