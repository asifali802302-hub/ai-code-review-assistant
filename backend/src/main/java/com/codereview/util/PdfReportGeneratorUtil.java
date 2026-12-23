package com.codereview.util;

import com.codereview.entity.Review;
import com.codereview.entity.ReviewFinding;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

public class PdfReportGeneratorUtil {

    public static byte[] generatePdf(Review review, List<ReviewFinding> findings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 40, 40);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(30, 41, 59));
        Font h2Font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(79, 70, 229));
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(51, 65, 85));
        Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(15, 23, 42));

        doc.add(new Paragraph("AI Code Review Assistant - Audit Report", titleFont));
        doc.add(new Paragraph("Project: " + review.getProjectName() + "   |   Language: " + review.getLanguage().toUpperCase(), boldFont));
        doc.add(new Paragraph("Quality Score: " + review.getReviewScore() + " / 100   |   Generated: " + review.getCreatedAt(), bodyFont));
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("Executive Summary", h2Font));
        doc.add(new Paragraph(review.getSummary() != null ? review.getSummary() : "Automated review completed.", bodyFont));
        doc.add(Chunk.NEWLINE);

        // Complexity Metrics Table
        doc.add(new Paragraph("Complexity & Maintainability Metrics", h2Font));
        doc.add(new Paragraph(" ", bodyFont));
        PdfPTable metricsTable = new PdfPTable(3);
        metricsTable.setWidthPercentage(100);
        addCell(metricsTable, "Classes: " + review.getClassCount(), boldFont);
        addCell(metricsTable, "Methods: " + review.getMethodCount(), boldFont);
        addCell(metricsTable, "Cyclomatic Complexity: " + review.getCyclomaticComplexity(), boldFont);
        addCell(metricsTable, "Lines of Code: " + review.getLinesOfCode(), boldFont);
        addCell(metricsTable, "Avg Method Length: " + review.getAvgMethodLength(), boldFont);
        addCell(metricsTable, "Maintainability Index: " + review.getMaintainabilityIndex() + "%", boldFont);
        doc.add(metricsTable);
        doc.add(Chunk.NEWLINE);

        // Findings Table
        doc.add(new Paragraph("Static Analysis & AI Review Findings (" + findings.size() + ")", h2Font));
        doc.add(new Paragraph(" ", bodyFont));
        PdfPTable table = new PdfPTable(new float[]{1.4f, 1.3f, 2f, 4.3f});
        table.setWidthPercentage(100);
        addHeaderCell(table, "Analyzer", boldFont);
        addHeaderCell(table, "Severity", boldFont);
        addHeaderCell(table, "Location", boldFont);
        addHeaderCell(table, "Issue & Fix Suggestion", boldFont);

        for (ReviewFinding f : findings) {
            addCell(table, f.getAnalyzer().name(), bodyFont);
            addCell(table, f.getSeverity().name(), bodyFont);
            addCell(table, (f.getFileName() != null ? f.getFileName() : "Snippet") + ":" + f.getLineNumber(), bodyFont);
            addCell(table, f.getIssue() + "\nSuggestion: " + f.getSuggestion(), bodyFont);
        }
        doc.add(table);
        doc.add(Chunk.NEWLINE);

        if (review.getClassDocumentation() != null) {
            doc.add(new Paragraph("Auto-Generated Documentation", h2Font));
            doc.add(new Paragraph(review.getClassDocumentation(), bodyFont));
        }

        doc.close();
        return out.toByteArray();
    }

    private static void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(226, 232, 240));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private static void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        table.addCell(cell);
    }

    public static String generateMarkdown(Review review, List<ReviewFinding> findings) {
        StringBuilder sb = new StringBuilder();
        sb.append("# AI Code Review Report: ").append(review.getProjectName()).append("\n\n");
        sb.append("**Quality Score:** `").append(review.getReviewScore()).append(" / 100` | ");
        sb.append("**Language:** `").append(review.getLanguage().toUpperCase()).append("`\n\n");
        sb.append("## Executive Summary\n").append(review.getSummary()).append("\n\n");
        sb.append("## Complexity Metrics\n");
        sb.append("- **Classes:** ").append(review.getClassCount()).append("\n");
        sb.append("- **Methods:** ").append(review.getMethodCount()).append("\n");
        sb.append("- **Cyclomatic Complexity:** ").append(review.getCyclomaticComplexity()).append("\n");
        sb.append("- **Lines of Code:** ").append(review.getLinesOfCode()).append("\n");
        sb.append("- **Avg Method Length:** ").append(review.getAvgMethodLength()).append(" lines\n");
        sb.append("- **Maintainability Index:** ").append(review.getMaintainabilityIndex()).append("%\n\n");
        sb.append("## Findings (").append(findings.size()).append(")\n\n");
        for (ReviewFinding f : findings) {
            sb.append("- **[").append(f.getAnalyzer()).append(" | ").append(f.getSeverity()).append("]** `")
                    .append(f.getFileName()).append(":").append(f.getLineNumber()).append("` — ")
                    .append(f.getIssue()).append("\n  - *Suggestion:* ").append(f.getSuggestion()).append("\n");
        }
        sb.append("\n## Auto-Generated Documentation\n").append(review.getClassDocumentation()).append("\n\n");
        sb.append("## Refactored Code\n```").append(review.getLanguage()).append("\n")
                .append(review.getRefactoredCode()).append("\n```\n");
        return sb.toString();
    }

    public static String generateHtml(Review review, List<ReviewFinding> findings) {
        StringBuilder rows = new StringBuilder();
        for (ReviewFinding f : findings) {
            rows.append("<tr><td>").append(f.getAnalyzer()).append("</td><td>")
                    .append(f.getSeverity()).append("</td><td>")
                    .append(escapeHtml(f.getFileName())).append(":").append(f.getLineNumber()).append("</td><td><b>")
                    .append(escapeHtml(f.getIssue())).append("</b><br/><small>").append(escapeHtml(f.getSuggestion()))
                    .append("</small></td></tr>");
        }

        return """
                <!doctype html>
                <html><head><meta charset="utf-8"><title>Code Review: %s</title>
                <style>
                body{font-family:system-ui,sans-serif;max-width:960px;margin:40px auto;color:#0f172a;line-height:1.5}
                table{width:100%%;border-collapse:collapse;margin-top:16px}
                th,td{border:1px solid #cbd5e1;padding:10px;text-align:left;font-size:14px}
                th{background:#f1f5f9}
                .score{display:inline-block;padding:6px 14px;border-radius:999px;background:#4f46e5;color:#fff;font-weight:700}
                pre{background:#0f172a;color:#e2e8f0;padding:16px;border-radius:10px;overflow:auto}
                </style></head><body>
                <h1>AI Code Review Report: %s</h1>
                <p><span class="score">Score: %d / 100</span> &nbsp; Language: <b>%s</b></p>
                <h2>Summary</h2><p>%s</p>
                <h2>Findings (%d)</h2>
                <table><thead><tr><th>Analyzer</th><th>Severity</th><th>Location</th><th>Issue &amp; Suggestion</th></tr></thead><tbody>%s</tbody></table>
                <h2>Refactored Code</h2><pre>%s</pre>
                </body></html>
                """.formatted(
                escapeHtml(review.getProjectName()),
                escapeHtml(review.getProjectName()),
                review.getReviewScore(),
                escapeHtml(review.getLanguage().toUpperCase()),
                escapeHtml(review.getSummary()),
                findings.size(),
                rows.toString(),
                escapeHtml(review.getRefactoredCode())
        );
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
