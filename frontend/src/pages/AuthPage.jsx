import React, { useEffect, useState } from 'react';
import { Code2, ShieldCheck, Sparkles, Cpu, ArrowRight, KeyRound, UserPlus, LogIn } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuth } from '../context/AuthContext';
import { authApi, warmUpBackend } from '../services/api';

export default function AuthPage() {
  const { login, register } = useAuth();
  const [mode, setMode] = useState('login'); // 'login' | 'register' | 'reset'
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [bio, setBio] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    warmUpBackend();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login(email, password);
        toast.success('Welcome back to AI Code Review Assistant');
      } else if (mode === 'register') {
        await register(name, email, password, bio);
        toast.success('Account created successfully');
      } else {
        await authApi.resetPassword({ email, newPassword: password });
        toast.success('Password updated! Please sign in.');
        setMode('login');
      }
    } catch (err) {
      const msg = err.response?.data?.message || err.response?.data?.error || 'Authentication failed';
      toast.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDemoLogin = async () => {
    setSubmitting(true);
    try {
      await login('demo@codereview.dev', 'password123');
      toast.success('Signed in with Demo Architect account');
    } catch (err) {
      toast.error('Demo login failed. Ensure backend server is running.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col lg:flex-row">
      {/* Left Hero Panel */}
      <div className="lg:w-1/2 p-8 lg:p-14 flex flex-col justify-between bg-gradient-to-br from-indigo-950 via-slate-950 to-slate-900 border-b lg:border-b-0 lg:border-r border-slate-800">
        <div>
          <div className="inline-flex items-center gap-2.5 px-3.5 py-1.5 rounded-full bg-indigo-500/15 border border-indigo-400/30 text-indigo-300 text-xs font-semibold tracking-wide mb-8">
            <Sparkles className="w-3.5 h-3.5" />
            STATIC ANALYSIS + AST + AI ENGINE
          </div>

          <div className="flex items-center gap-3 mb-5">
            <div className="w-12 h-12 rounded-2xl bg-indigo-600 flex items-center justify-center shadow-lg shadow-indigo-500/30">
              <Code2 className="w-7 h-7 text-white" />
            </div>
            <div>
              <h1 className="text-2xl lg:text-3xl font-extrabold tracking-tight text-white">
                AI Code Review Assistant
              </h1>
              <p className="text-sm text-slate-400">Automated Static Audit, Complexity Metrics & Refactoring</p>
            </div>
          </div>

          <p className="text-slate-300 text-base leading-relaxed max-w-xl mt-6">
            Paste code snippets or upload full Java/Python/JS projects and `.zip` archives. Combine
            Checkstyle, PMD, SpotBugs, and JavaParser AST analysis with AI-powered bug fixes,
            JUnit 5 test generation, Javadoc/Markdown documentation, and PDF exports.
          </p>

          <div className="grid sm:grid-cols-2 gap-4 mt-10">
            <div className="p-4 rounded-xl bg-slate-900/80 border border-slate-800">
              <ShieldCheck className="w-5 h-5 text-emerald-400 mb-2" />
              <h3 className="font-semibold text-sm text-white">Multi-Analyzer Pipeline</h3>
              <p className="text-xs text-slate-400 mt-1">
                Detects SQL injection, hardcoded secrets, NPE risks, style rules & complexity hotspots.
              </p>
            </div>
            <div className="p-4 rounded-xl bg-slate-900/80 border border-slate-800">
              <Cpu className="w-5 h-5 text-indigo-400 mb-2" />
              <h3 className="font-semibold text-sm text-white">Docs, Refactors & Tests</h3>
              <p className="text-xs text-slate-400 mt-1">
                Auto-generates refactored Java code, JUnit 5 suites, Javadoc, and downloadable PDF/MD/HTML reports.
              </p>
            </div>
          </div>
        </div>

        <div className="mt-10 pt-6 border-t border-slate-800/80 flex flex-wrap items-center justify-between gap-3 text-xs text-slate-400">
          <span>Spring Boot 3 + JavaParser AST + OpenPDF + React + Monaco</span>
          <span className="text-indigo-400 font-medium">Demo: demo@codereview.dev / password123</span>
        </div>
      </div>

      {/* Right Auth Card */}
      <div className="lg:w-1/2 flex items-center justify-center p-6 sm:p-12 bg-slate-950">
        <div className="w-full max-w-md bg-slate-900/90 border border-slate-800 rounded-2xl p-7 shadow-2xl">
          <div className="flex gap-1.5 p-1 bg-slate-950 rounded-xl border border-slate-800 mb-6">
            <button
              type="button"
              onClick={() => setMode('login')}
              className={`flex-1 py-2 text-xs font-semibold rounded-lg flex items-center justify-center gap-1.5 transition ${
                mode === 'login' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              <LogIn className="w-3.5 h-3.5" /> Sign In
            </button>
            <button
              type="button"
              onClick={() => setMode('register')}
              className={`flex-1 py-2 text-xs font-semibold rounded-lg flex items-center justify-center gap-1.5 transition ${
                mode === 'register' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              <UserPlus className="w-3.5 h-3.5" /> Register
            </button>
            <button
              type="button"
              onClick={() => setMode('reset')}
              className={`flex-1 py-2 text-xs font-semibold rounded-lg flex items-center justify-center gap-1.5 transition ${
                mode === 'reset' ? 'bg-indigo-600 text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              <KeyRound className="w-3.5 h-3.5" /> Reset
            </button>
          </div>

          <h2 className="text-xl font-bold text-white mb-1">
            {mode === 'login' && 'Sign in to workspace'}
            {mode === 'register' && 'Create developer account'}
            {mode === 'reset' && 'Reset account password'}
          </h2>
          <p className="text-xs text-slate-400 mb-6">
            {mode === 'login' && 'Access your code review history, complexity analytics, and exports.'}
            {mode === 'register' && 'Start reviewing repositories and generating clean documentation.'}
            {mode === 'reset' && 'Enter your registered email and choose a new password.'}
          </p>

          <form onSubmit={handleSubmit} className="space-y-4">
            {mode === 'register' && (
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1.5">Full Name</label>
                <input
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Md Asif Ali"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white focus:outline-none focus:border-indigo-500"
                />
              </div>
            )}

            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">Email Address</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="developer@company.com"
                className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white focus:outline-none focus:border-indigo-500"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1.5">
                {mode === 'reset' ? 'New Password (min 6 chars)' : 'Password'}
              </label>
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white focus:outline-none focus:border-indigo-500"
              />
            </div>

            {mode === 'register' && (
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1.5">Role / Bio (optional)</label>
                <input
                  type="text"
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                  placeholder="Java Backend Engineer"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-950 border border-slate-800 text-sm text-white focus:outline-none focus:border-indigo-500"
                />
              </div>
            )}

            <button
              type="submit"
              disabled={submitting}
              className="w-full py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white font-semibold text-sm flex items-center justify-center gap-2 transition shadow-lg shadow-indigo-600/25"
            >
              {submitting ? 'Please wait...' : mode === 'login' ? 'Sign In' : mode === 'register' ? 'Create Account' : 'Reset Password'}
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          {mode === 'login' && (
            <div className="mt-5 pt-5 border-t border-slate-800">
              <button
                type="button"
                onClick={handleDemoLogin}
                disabled={submitting}
                className="w-full py-2.5 px-4 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-200 font-medium text-xs flex items-center justify-center gap-2 transition border border-slate-700"
              >
                <Sparkles className="w-3.5 h-3.5 text-amber-400" />
                One-Click Demo Login (demo@codereview.dev)
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
