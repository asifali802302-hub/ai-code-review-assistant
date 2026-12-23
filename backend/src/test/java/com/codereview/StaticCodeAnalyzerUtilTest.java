package com.codereview;

import com.codereview.entity.*;
import com.codereview.util.PdfReportGeneratorUtil;
import com.codereview.util.StaticCodeAnalyzerUtil;
import com.codereview.util.StaticCodeAnalyzerUtil.StaticAnalysisResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StaticCodeAnalyzerUtilTest {

    @Test
    void detectsSecuritySqlInjectionAndEmptyCatchAndComputesAstMetrics() {
        String sampleCode = """
                import java.sql.Statement;
                public class DemoService {
                    private static final String API_KEY = "sk_live_test_secret_value";

                    public String getUser(Statement stmt, String id) {
                        try {
                            stmt.executeQuery("SELECT * FROM users WHERE id = '" + id + "'");
                            System.out.println("Query executed");
                        } catch (Exception e) {
                        }
                        return id != null ? id.trim() : "";
                    }
                }
                """;

        StaticAnalysisResult result = StaticCodeAnalyzerUtil.analyze(
                Map.of("DemoService.java", sampleCode), "java");

        assertNotNull(result.metrics());
        assertEquals(1, result.metrics().getClassCount());
        assertEquals(1, result.metrics().getMethodCount());
        assertTrue(result.metrics().getCyclomaticComplexity() >= 2);
        assertFalse(result.findings().isEmpty(), "Expected findings for SQL injection, secret, empty catch, or System.out");

        boolean hasCriticalOrHigh = result.findings().stream()
                .anyMatch(f -> f.getSeverity() == Severity.CRITICAL || f.getSeverity() == Severity.HIGH);
        assertTrue(hasCriticalOrHigh, "Expected at least one CRITICAL or HIGH finding");
    }

    @Test
    void generatesValidNonEmptyPdfReportBytes() {
        Review review = Review.builder()
                .id("rev-test-1")
                .projectId("proj-1")
                .userId("user-1")
                .projectName("DemoService")
                .language("java")
                .uploadType(UploadType.SNIPPET)
                .reviewScore(72)
                .summary("Sample executive summary.")
                .classCount(1)
                .methodCount(2)
                .cyclomaticComplexity(4)
                .linesOfCode(28)
                .avgMethodLength(10.0)
                .maintainabilityIndex(78.5)
                .classDocumentation("DemoService handles order lookups.")
                .createdAt(Instant.now())
                .build();

        ReviewFinding finding = ReviewFinding.builder()
                .id("f-1")
                .reviewId("rev-test-1")
                .analyzer(AnalyzerType.SPOTBUGS)
                .severity(Severity.CRITICAL)
                .fileName("DemoService.java")
                .lineNumber(7)
                .issue("Possible SQL injection in query concatenation.")
                .explanation("Concatenating user input directly into SQL strings allows arbitrary SQL injection.")
                .suggestion("Use PreparedStatement with bound parameters.")
                .build();

        byte[] pdf = PdfReportGeneratorUtil.generatePdf(review, List.of(finding));
        assertNotNull(pdf);
        assertTrue(pdf.length > 500, "Generated PDF should be non-trivial size");
        assertEquals('%', (char) pdf[0]);
        assertEquals('P', (char) pdf[1]);
        assertEquals('D', (char) pdf[2]);
        assertEquals('F', (char) pdf[3]);
    }
}
