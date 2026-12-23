import React, { useState, useRef } from 'react';
import Editor from '@monaco-editor/react';
import { Play, UploadCloud, FileCode2, Sparkles, X, FolderArchive } from 'lucide-react';
import toast from 'react-hot-toast';
import { reviewApi } from '../services/api';

const SAMPLE_BUGGY_JAVA = `import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class InvoiceProcessor {
    private static final String STRIPE_SECRET = "sk_live_hardcoded_secret_key_991";

    public String getInvoiceTotal(String invoiceId) {
        String total = null;
        try {
            Connection conn = DriverManager.getConnection("jdbc:postgresql://localhost/billing", "sa", "pass");
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT total FROM invoices WHERE id = '" + invoiceId + "'");
            if (rs.next()) {
                total = rs.getString("total");
            }
            System.out.println("Loaded invoice total: " + total);
        } catch (Exception e) {
        }
        return total.trim();
    }
}
`;

export default function SubmitCodePanel({ darkMode, onReviewCreated }) {
  const [tab, setTab] = useState('snippet'); // 'snippet' | 'upload'
  const [projectName, setProjectName] = useState('UserAuthController');
  const [language, setLanguage] = useState('java');
  const [code, setCode] = useState(SAMPLE_BUGGY_JAVA);
  const [selectedFiles, setSelectedFiles] = useState([]);
  const [dragging, setDragging] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);
  const fileInputRef = useRef(null);

  const handleLoadSample = () => {
    setTab('snippet');
    setProjectName('InvoiceProcessor');
    setLanguage('java');
    setCode(SAMPLE_BUGGY_JAVA);
    toast.success('Loaded sample Java service with security & AST issues');
  };

  const handleRunSnippetReview = async (e) => {
    e.preventDefault();
    if (!code.trim()) {
      toast.error('Please enter source code to review');
      return;
    }
    setAnalyzing(true);
    try {
      const review = await reviewApi.submitSnippet({ projectName, language, code });
      toast.success(`Review complete! Quality score: ${review.reviewScore}/100`);
      onReviewCreated(review);
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to analyze snippet');
    } finally {
      setAnalyzing(false);
    }
  };

  const handleFilesAdded = (fileList) => {
    const arr = Array.from(fileList || []);
    if (arr.length === 0) return;
    setSelectedFiles((prev) => [...prev, ...arr]);
    if (!projectName || projectName === 'UserAuthController') {
      setProjectName(arr[0].name.replace(/\.(java|py|js|ts|zip)$/i, ''));
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragging(false);
    handleFilesAdded(e.dataTransfer.files);
  };

  const handleUploadReview = async (e) => {
    e.preventDefault();
    if (selectedFiles.length === 0) {
      toast.error('Please attach one or more source files or a .zip project archive');
      return;
    }
    setAnalyzing(true);
    try {
      const review = await reviewApi.uploadFiles(projectName, selectedFiles);
      toast.success(`Analyzed ${review.fileCount} file(s)! Score: ${review.reviewScore}/100`);
      setSelectedFiles([]);
      onReviewCreated(review);
    } catch (err) {
      toast.error(err.response?.data?.message || 'File upload analysis failed');
    } finally {
      setAnalyzing(false);
    }
  };

  return (
    <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl shadow-sm overflow-hidden">
      <div className="px-5 py-4 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setTab('snippet')}
            className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold flex items-center gap-1.5 transition ${
              tab === 'snippet'
                ? 'bg-indigo-600 text-white shadow-sm'
                : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
            }`}
          >
            <FileCode2 className="w-3.5 h-3.5" /> Monaco Code Editor
          </button>
          <button
            type="button"
            onClick={() => setTab('upload')}
            className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold flex items-center gap-1.5 transition ${
              tab === 'upload'
                ? 'bg-indigo-600 text-white shadow-sm'
                : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
            }`}
          >
            <FolderArchive className="w-3.5 h-3.5" /> Upload Files / ZIP
          </button>
        </div>

        <button
          type="button"
          onClick={handleLoadSample}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500/15 hover:bg-amber-500/25 text-amber-700 dark:text-amber-300 text-xs font-semibold border border-amber-500/30 transition"
        >
          <Sparkles className="w-3.5 h-3.5" />
          Load Sample Buggy Java Code
        </button>
      </div>

      <div className="p-5">
        <div className="grid sm:grid-cols-2 gap-3 mb-4">
          <div>
            <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-1">
              Project / Class Name
            </label>
            <input
              type="text"
              value={projectName}
              onChange={(e) => setProjectName(e.target.value)}
              placeholder="e.g. OrderPaymentService"
              className="w-full px-3.5 py-2 rounded-xl bg-slate-50 dark:bg-slate-950 border border-slate-200 dark:border-slate-800 text-sm text-slate-900 dark:text-white focus:outline-none focus:border-indigo-500"
            />
          </div>

          {tab === 'snippet' && (
            <div>
              <label className="block text-xs font-medium text-slate-600 dark:text-slate-400 mb-1">
                Language
              </label>
              <select
                value={language}
                onChange={(e) => setLanguage(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 dark:bg-slate-950 border border-slate-200 dark:border-slate-800 text-sm text-slate-900 dark:text-white focus:outline-none focus:border-indigo-500"
              >
                <option value="java">Java (Full JavaParser AST + Static Suite)</option>
                <option value="python">Python</option>
                <option value="javascript">JavaScript</option>
                <option value="typescript">TypeScript</option>
              </select>
            </div>
          )}
        </div>

        {tab === 'snippet' ? (
          <form onSubmit={handleRunSnippetReview}>
            <div className="rounded-xl overflow-hidden border border-slate-200 dark:border-slate-800">
              <Editor
                height="340px"
                language={language}
                theme={darkMode ? 'vs-dark' : 'light'}
                value={code}
                onChange={(val) => setCode(val ?? '')}
                options={{
                  minimap: { enabled: false },
                  fontSize: 13,
                  lineNumbers: 'on',
                  scrollBeyondLastLine: false,
                  automaticLayout: true,
                  tabSize: 4,
                }}
              />
            </div>

            <div className="mt-4 flex items-center justify-between gap-3">
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Runs Stage 2 static analyzers (Checkstyle, PMD, SpotBugs, AST) + Stage 3 AI suggestions & docs.
              </p>
              <button
                type="submit"
                disabled={analyzing}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 text-white text-sm font-semibold shadow-md shadow-indigo-600/25 transition"
              >
                <Play className="w-4 h-4" />
                {analyzing ? 'Analyzing Code...' : 'Analyze Code'}
              </button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleUploadReview}>
            <div
              onDragOver={(e) => {
                e.preventDefault();
                setDragging(true);
              }}
              onDragLeave={() => setDragging(false)}
              onDrop={handleDrop}
              onClick={() => fileInputRef.current?.click()}
              className={`cursor-pointer rounded-2xl border-2 border-dashed p-10 text-center transition ${
                dragging
                  ? 'border-indigo-500 bg-indigo-500/10'
                  : 'border-slate-300 dark:border-slate-700 hover:border-indigo-400 bg-slate-50 dark:bg-slate-950/60'
              }`}
            >
              <input
                ref={fileInputRef}
                type="file"
                multiple
                accept=".java,.py,.js,.ts,.zip"
                className="hidden"
                onChange={(e) => handleFilesAdded(e.target.files)}
              />
              <UploadCloud className="w-10 h-10 mx-auto text-indigo-500 mb-3" />
              <p className="text-sm font-semibold text-slate-800 dark:text-slate-200">
                Drag & drop `.java`, `.py`, `.js`, `.ts` files or a `.zip` project archive
              </p>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                Automatically skips binaries, `node_modules/`, `target/`, and `build/` folders.
              </p>
            </div>

            {selectedFiles.length > 0 && (
              <div className="mt-4 space-y-2">
                {selectedFiles.map((f, idx) => (
                  <div
                    key={`${f.name}-${idx}`}
                    className="flex items-center justify-between px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs"
                  >
                    <span className="font-medium text-slate-800 dark:text-slate-200 truncate">
                      {f.name} ({Math.max(1, Math.round(f.size / 1024))} KB)
                    </span>
                    <button
                      type="button"
                      onClick={() => setSelectedFiles((prev) => prev.filter((_, i) => i !== idx))}
                      className="text-slate-400 hover:text-rose-500"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}

            <div className="mt-4 flex justify-end">
              <button
                type="submit"
                disabled={analyzing || selectedFiles.length === 0}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white text-sm font-semibold shadow-md shadow-indigo-600/25 transition"
              >
                <Play className="w-4 h-4" />
                {analyzing ? 'Extracting & Analyzing...' : 'Analyze Uploaded Project'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
