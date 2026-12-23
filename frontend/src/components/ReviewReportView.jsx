import React, { useState } from 'react';
import {
  Chart as ChartJS,
  ArcElement,
  BarElement,
  CategoryScale,
  LinearScale,
  Tooltip,
  Legend,
} from 'chart.js';
import { Doughnut, Bar } from 'react-chartjs-2';
import {
  Download,
  FileText,
  FileCode,
  FlaskConical,
  AlertTriangle,
  CheckCircle2,
  Copy,
  Layers,
  Activity,
  GitBranch,
  Code,
} from 'lucide-react';
import toast from 'react-hot-toast';
import { reviewApi } from '../services/api';

ChartJS.register(ArcElement, BarElement, CategoryScale, LinearScale, Tooltip, Legend);

const SEVERITY_BADGES = {
  CRITICAL: 'bg-rose-500/15 text-rose-500 border-rose-500/30',
  HIGH: 'bg-orange-500/15 text-orange-500 border-orange-500/30',
  MEDIUM: 'bg-amber-500/15 text-amber-500 border-amber-500/30',
  LOW: 'bg-sky-500/15 text-sky-500 border-sky-500/30',
  INFO: 'bg-slate-500/15 text-slate-400 border-slate-500/30',
};

export default function ReviewReportView({ review }) {
  const [activeTab, setActiveTab] = useState('findings'); // 'findings' | 'refactor' | 'tests' | 'docs'
  const [severityFilter, setSeverityFilter] = useState('ALL');
  const [exporting, setExporting] = useState('');

  if (!review) {
    return (
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-12 text-center">
        <FileCode className="w-12 h-12 text-indigo-500 mx-auto mb-3 opacity-80" />
        <h3 className="text-lg font-bold text-slate-900 dark:text-white">No Review Selected</h3>
        <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
          Submit a snippet or select a past analysis from your Review History to inspect detailed findings and metrics.
        </p>
      </div>
    );
  }

  const metrics = review.complexityMetrics || {};
  const findings = review.findings || [];
  const filteredFindings =
    severityFilter === 'ALL'
      ? findings
      : findings.filter((f) => f.severity === severityFilter);

  const scoreColor =
    review.reviewScore >= 80
      ? 'text-emerald-500'
      : review.reviewScore >= 60
      ? 'text-amber-500'
      : 'text-rose-500';

  const severityCounts = review.severityCounts || {};
  const analyzerCounts = review.analyzerCounts || {};

  const scoreChartData = {
    labels: ['Quality Score', 'Remaining'],
    datasets: [
      {
        data: [review.reviewScore, Math.max(0, 100 - review.reviewScore)],
        backgroundColor: [
          review.reviewScore >= 80 ? '#10b981' : review.reviewScore >= 60 ? '#f59e0b' : '#f43f5e',
          'rgba(148, 163, 184, 0.18)',
        ],
        borderWidth: 0,
      },
    ],
  };

  const severityChartData = {
    labels: ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO'],
    datasets: [
      {
        label: 'Issues',
        data: [
          severityCounts.CRITICAL || 0,
          severityCounts.HIGH || 0,
          severityCounts.MEDIUM || 0,
          severityCounts.LOW || 0,
          severityCounts.INFO || 0,
        ],
        backgroundColor: ['#f43f5e', '#f97316', '#f59e0b', '#0ea5e9', '#64748b'],
        borderRadius: 6,
      },
    ],
  };

  const analyzerChartData = {
    labels: Object.keys(analyzerCounts).length > 0 ? Object.keys(analyzerCounts) : ['AST'],
    datasets: [
      {
        label: 'Findings by Tool',
        data: Object.keys(analyzerCounts).length > 0 ? Object.values(analyzerCounts) : [0],
        backgroundColor: '#6366f1',
        borderRadius: 6,
      },
    ],
  };

  const handleExport = async (format) => {
    setExporting(format);
    try {
      await reviewApi.exportReport(review.id, format);
      toast.success(`Exported ${format.toUpperCase()} report`);
    } catch {
      toast.error(`Failed to export ${format.toUpperCase()} report`);
    } finally {
      setExporting('');
    }
  };

  const copyText = (text, label) => {
    navigator.clipboard.writeText(text || '');
    toast.success(`Copied ${label} to clipboard`);
  };

  return (
    <div className="space-y-6">
      {/* Summary & Export Header */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <div className="flex flex-wrap items-center gap-2 mb-1.5">
              <span className="px-2.5 py-0.5 rounded-full text-[11px] font-bold uppercase bg-indigo-500/15 text-indigo-600 dark:text-indigo-300 border border-indigo-500/30">
                {review.language}
              </span>
              <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                {review.uploadType} · {review.fileCount} file(s)
              </span>
            </div>
            <h2 className="text-xl font-extrabold text-slate-900 dark:text-white">
              {review.projectName}
            </h2>
            <p className="text-sm text-slate-600 dark:text-slate-300 mt-1.5 max-w-3xl leading-relaxed">
              {review.summary}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {['pdf', 'markdown', 'html'].map((fmt) => (
              <button
                key={fmt}
                type="button"
                disabled={Boolean(exporting)}
                onClick={() => handleExport(fmt)}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-indigo-600 hover:text-white text-slate-700 dark:text-slate-200 text-xs font-semibold transition"
              >
                <Download className="w-3.5 h-3.5" />
                {exporting === fmt ? 'Exporting...' : fmt.toUpperCase()}
              </button>
            ))}
          </div>
        </div>

        {/* Analytics Charts Row */}
        <div className="grid md:grid-cols-3 gap-5 mt-6 pt-6 border-t border-slate-200 dark:border-slate-800">
          <div className="flex items-center gap-4 bg-slate-50 dark:bg-slate-950/70 p-4 rounded-xl border border-slate-200/70 dark:border-slate-800">
            <div className="w-24 h-24 relative flex-shrink-0">
              <Doughnut
                data={scoreChartData}
                options={{
                  cutout: '72%',
                  plugins: { legend: { display: false }, tooltip: { enabled: true } },
                }}
              />
              <div className="absolute inset-0 flex items-center justify-center">
                <span className={`text-lg font-extrabold ${scoreColor}`}>{review.reviewScore}</span>
              </div>
            </div>
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                Overall Quality Score
              </p>
              <p className={`text-2xl font-extrabold mt-0.5 ${scoreColor}`}>
                {review.reviewScore} / 100
              </p>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                {findings.length} total findings detected
              </p>
            </div>
          </div>

          <div className="bg-slate-50 dark:bg-slate-950/70 p-4 rounded-xl border border-slate-200/70 dark:border-slate-800">
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2">
              Severity Distribution
            </p>
            <div className="h-28">
              <Bar
                data={severityChartData}
                options={{
                  responsive: true,
                  maintainAspectRatio: false,
                  plugins: { legend: { display: false } },
                  scales: {
                    y: { beginAtZero: true, ticks: { precision: 0, font: { size: 10 } } },
                    x: { ticks: { font: { size: 9 } } },
                  },
                }}
              />
            </div>
          </div>

          <div className="bg-slate-50 dark:bg-slate-950/70 p-4 rounded-xl border border-slate-200/70 dark:border-slate-800">
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2">
              Analyzer Breakdown
            </p>
            <div className="h-28">
              <Bar
                data={analyzerChartData}
                options={{
                  responsive: true,
                  maintainAspectRatio: false,
                  plugins: { legend: { display: false } },
                  scales: {
                    y: { beginAtZero: true, ticks: { precision: 0, font: { size: 10 } } },
                    x: { ticks: { font: { size: 9 } } },
                  },
                }}
              />
            </div>
          </div>
        </div>

        {/* Complexity Metric Cards */}
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3 mt-5">
          {[
            { label: 'Classes', val: metrics.classCount ?? 0, icon: Layers },
            { label: 'Methods', val: metrics.methodCount ?? 0, icon: Code },
            { label: 'Cyclomatic', val: metrics.cyclomaticComplexity ?? 1, icon: GitBranch },
            { label: 'Lines of Code', val: metrics.linesOfCode ?? 0, icon: FileText },
            { label: 'Avg Method LOC', val: metrics.avgMethodLength ?? 0, icon: Activity },
            { label: 'Maintainability', val: `${metrics.maintainabilityIndex ?? 0}%`, icon: CheckCircle2 },
          ].map((m) => (
            <div
              key={m.label}
              className="p-3 rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200/70 dark:border-slate-800"
            >
              <div className="flex items-center justify-between text-slate-400 mb-1">
                <span className="text-[11px] font-medium">{m.label}</span>
                <m.icon className="w-3.5 h-3.5 text-indigo-500" />
              </div>
              <p className="text-base font-bold text-slate-900 dark:text-white">{m.val}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Detailed Tabs */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
        <div className="px-5 pt-3 border-b border-slate-200 dark:border-slate-800 flex flex-wrap gap-2">
          {[
            { id: 'findings', label: `Findings (${findings.length})`, icon: AlertTriangle },
            { id: 'refactor', label: 'Refactored Code', icon: FileCode },
            { id: 'tests', label: 'JUnit 5 Tests', icon: FlaskConical },
            { id: 'docs', label: 'Auto Documentation', icon: FileText },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => setActiveTab(t.id)}
              className={`inline-flex items-center gap-1.5 px-4 py-2.5 text-xs font-semibold border-b-2 transition ${
                activeTab === t.id
                  ? 'border-indigo-500 text-indigo-600 dark:text-indigo-400'
                  : 'border-transparent text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              <t.icon className="w-3.5 h-3.5" />
              {t.label}
            </button>
          ))}
        </div>

        <div className="p-5">
          {activeTab === 'findings' && (
            <div>
              <div className="flex flex-wrap items-center gap-2 mb-4">
                {['ALL', 'CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO'].map((sev) => (
                  <button
                    key={sev}
                    type="button"
                    onClick={() => setSeverityFilter(sev)}
                    className={`px-3 py-1 rounded-lg text-xs font-semibold transition ${
                      severityFilter === sev
                        ? 'bg-indigo-600 text-white'
                        : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                    }`}
                  >
                    {sev}
                  </button>
                ))}
              </div>

              {filteredFindings.length === 0 ? (
                <div className="p-8 text-center text-sm text-slate-500 dark:text-slate-400">
                  No findings matching `{severityFilter}` filter.
                </div>
              ) : (
                <div className="space-y-3">
                  {filteredFindings.map((f, idx) => (
                    <div
                      key={f.id || idx}
                      className="p-4 rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200 dark:border-slate-800"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2 mb-2">
                        <div className="flex items-center gap-2">
                          <span
                            className={`px-2 py-0.5 rounded-md text-[10px] font-bold border ${
                              SEVERITY_BADGES[f.severity] || SEVERITY_BADGES.INFO
                            }`}
                          >
                            {f.severity}
                          </span>
                          <span className="px-2 py-0.5 rounded-md text-[10px] font-semibold bg-indigo-500/10 text-indigo-500">
                            {f.analyzer}
                          </span>
                          <span className="text-xs font-mono text-slate-500 dark:text-slate-400">
                            {f.fileName}:{f.lineNumber}
                          </span>
                        </div>
                      </div>
                      <h4 className="text-sm font-bold text-slate-900 dark:text-white">{f.issue}</h4>
                      {f.explanation && (
                        <p className="text-xs text-slate-600 dark:text-slate-400 mt-1">{f.explanation}</p>
                      )}
                      {f.suggestion && (
                        <div className="mt-2.5 p-2.5 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-xs text-emerald-700 dark:text-emerald-300">
                          <span className="font-semibold">Fix Suggestion:</span> {f.suggestion}
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {activeTab === 'refactor' && (
            <div>
              <div className="flex items-center justify-between mb-3">
                <h4 className="text-sm font-bold text-slate-900 dark:text-white">
                  AI-Recommended Refactored Code
                </h4>
                <button
                  type="button"
                  onClick={() => copyText(review.refactoredCode, 'refactored code')}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold hover:bg-indigo-600 hover:text-white transition"
                >
                  <Copy className="w-3.5 h-3.5" /> Copy Code
                </button>
              </div>
              <pre className="p-4 rounded-xl bg-slate-950 text-slate-100 text-xs overflow-x-auto border border-slate-800 leading-relaxed">
                <code>{review.refactoredCode || '// No refactoring output generated.'}</code>
              </pre>
            </div>
          )}

          {activeTab === 'tests' && (
            <div>
              <div className="flex items-center justify-between mb-3">
                <h4 className="text-sm font-bold text-slate-900 dark:text-white">
                  Suggested JUnit 5 Unit Test Suite
                </h4>
                <button
                  type="button"
                  onClick={() => copyText(review.unitTestSuggestions, 'unit tests')}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold hover:bg-indigo-600 hover:text-white transition"
                >
                  <Copy className="w-3.5 h-3.5" /> Copy Tests
                </button>
              </div>
              <pre className="p-4 rounded-xl bg-slate-950 text-slate-100 text-xs overflow-x-auto border border-slate-800 leading-relaxed">
                <code>{review.unitTestSuggestions || '// No unit test suggestions generated.'}</code>
              </pre>
            </div>
          )}

          {activeTab === 'docs' && (
            <div className="space-y-4">
              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-indigo-500 mb-1.5">
                  Class & Architecture Documentation
                </h4>
                <div className="p-4 rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200 dark:border-slate-800 text-sm text-slate-700 dark:text-slate-300 whitespace-pre-wrap">
                  {review.classDocumentation}
                </div>
              </div>
              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-indigo-500 mb-1.5">
                  Method Documentation
                </h4>
                <div className="p-4 rounded-xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200 dark:border-slate-800 text-sm text-slate-700 dark:text-slate-300 whitespace-pre-wrap">
                  {review.methodDocumentation}
                </div>
              </div>
              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-indigo-500 mb-1.5">
                  Generated README Summary
                </h4>
                <pre className="p-4 rounded-xl bg-slate-950 text-slate-100 text-xs overflow-x-auto border border-slate-800 whitespace-pre-wrap">
                  {review.readmeSummary}
                </pre>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
