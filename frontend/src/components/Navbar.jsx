import React from 'react';
import { Code2, LogOut, Moon, Sun, UserCog, BookOpen } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function Navbar({ darkMode, onToggleTheme, onOpenProfile }) {
  const { user, logout } = useAuth();
  const apiUrl = import.meta.env.VITE_API_URL || 'http://localhost:8080';

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 dark:border-slate-800 bg-white/85 dark:bg-slate-900/90 backdrop-blur">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-xl bg-indigo-600 flex items-center justify-center shadow-md shadow-indigo-500/25">
            <Code2 className="w-5 h-5 text-white" />
          </div>
          <div>
            <h1 className="text-base font-bold text-slate-900 dark:text-white leading-tight">
              AI Code Review Assistant
            </h1>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              AST Complexity · Checkstyle · PMD · SpotBugs · AI Docs
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 sm:gap-3">
          <a
            href={`${apiUrl}/swagger-ui.html`}
            target="_blank"
            rel="noreferrer"
            className="hidden md:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
          >
            <BookOpen className="w-3.5 h-3.5 text-indigo-500" />
            Swagger API
          </a>

          <button
            type="button"
            onClick={onToggleTheme}
            title={darkMode ? 'Switch to Light Theme' : 'Switch to Dark Theme'}
            className="p-2 rounded-lg text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition"
          >
            {darkMode ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-indigo-600" />}
          </button>

          <button
            type="button"
            onClick={onOpenProfile}
            className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 hover:bg-slate-200 dark:hover:bg-slate-700 text-xs font-medium text-slate-800 dark:text-slate-200 transition"
          >
            <UserCog className="w-3.5 h-3.5 text-indigo-500" />
            <span className="max-w-[120px] truncate">{user?.name || 'Profile'}</span>
          </button>

          <button
            type="button"
            onClick={logout}
            title="Sign out"
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/50 transition"
          >
            <LogOut className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">Logout</span>
          </button>
        </div>
      </div>
    </header>
  );
}
