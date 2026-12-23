import React, { useEffect, useState } from 'react';
import { History, Search, Trash2, ChevronRight, RefreshCw } from 'lucide-react';
import toast from 'react-hot-toast';
import Navbar from '../components/Navbar';
import SubmitCodePanel from '../components/SubmitCodePanel';
import ReviewReportView from '../components/ReviewReportView';
import ProfileModal from '../components/ProfileModal';
import { reviewApi } from '../services/api';

export default function DashboardPage({ darkMode, onToggleTheme }) {
  const [reviews, setReviews] = useState([]);
  const [selectedReview, setSelectedReview] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [loadingList, setLoadingList] = useState(true);
  const [profileOpen, setProfileOpen] = useState(false);

  const loadReviews = async (q = '') => {
    setLoadingList(true);
    try {
      const data = await reviewApi.list(q);
      setReviews(data);
      if (data.length > 0 && (!selectedReview || !data.some((r) => r.id === selectedReview.id))) {
        setSelectedReview(data[0]);
      } else if (data.length === 0) {
        setSelectedReview(null);
      }
    } catch {
      toast.error('Unable to load review history');
    } finally {
      setLoadingList(false);
    }
  };

  useEffect(() => {
    loadReviews();
  }, []);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    loadReviews(searchQuery);
  };

  const handleReviewCreated = (newReview) => {
    setReviews((prev) => [newReview, ...prev]);
    setSelectedReview(newReview);
  };

  const handleDelete = async (e, id) => {
    e.stopPropagation();
    try {
      await reviewApi.remove(id);
      const updated = reviews.filter((r) => r.id !== id);
      setReviews(updated);
      if (selectedReview?.id === id) {
        setSelectedReview(updated[0] || null);
      }
      toast.success('Review deleted');
    } catch {
      toast.error('Failed to delete review');
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100">
      <Navbar
        darkMode={darkMode}
        onToggleTheme={onToggleTheme}
        onOpenProfile={() => setProfileOpen(true)}
      />

      <main className="max-w-7xl mx-auto px-4 sm:px-6 py-6 grid lg:grid-cols-12 gap-6">
        {/* Left Sidebar: Review History */}
        <aside className="lg:col-span-4 xl:col-span-3 space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 shadow-sm">
            <div className="flex items-center justify-between mb-3">
              <div className="flex items-center gap-2">
                <History className="w-4 h-4 text-indigo-500" />
                <h2 className="text-sm font-bold text-slate-900 dark:text-white">Review History</h2>
              </div>
              <button
                type="button"
                onClick={() => loadReviews(searchQuery)}
                title="Refresh"
                className="p-1.5 rounded-lg text-slate-400 hover:text-indigo-500 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <RefreshCw className={`w-3.5 h-3.5 ${loadingList ? 'animate-spin' : ''}`} />
              </button>
            </div>

            <form onSubmit={handleSearchSubmit} className="relative mb-3">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search project or summary..."
                className="w-full pl-8 pr-3 py-2 rounded-xl bg-slate-50 dark:bg-slate-950 border border-slate-200 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-500"
              />
            </form>

            <div className="space-y-2 max-h-[540px] overflow-y-auto pr-1">
              {loadingList && reviews.length === 0 ? (
                <p className="text-xs text-slate-400 text-center py-6">Loading reviews...</p>
              ) : reviews.length === 0 ? (
                <p className="text-xs text-slate-400 text-center py-6">
                  No reviews yet. Run your first analysis on the right!
                </p>
              ) : (
                reviews.map((rev) => {
                  const active = selectedReview?.id === rev.id;
                  return (
                    <div
                      key={rev.id}
                      onClick={() => setSelectedReview(rev)}
                      className={`cursor-pointer p-3 rounded-xl border transition flex items-center justify-between gap-2 ${
                        active
                          ? 'bg-indigo-600/10 border-indigo-500/60'
                          : 'bg-slate-50 dark:bg-slate-950/60 border-slate-200 dark:border-slate-800 hover:border-indigo-400/50'
                      }`}
                    >
                      <div className="min-w-0">
                        <p className="text-xs font-bold text-slate-900 dark:text-white truncate">
                          {rev.projectName}
                        </p>
                        <div className="flex items-center gap-2 mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                          <span className="uppercase font-semibold text-indigo-500">{rev.language}</span>
                          <span>·</span>
                          <span>Score {rev.reviewScore}</span>
                          <span>·</span>
                          <span>{rev.findings?.length ?? 0} issues</span>
                        </div>
                      </div>

                      <div className="flex items-center gap-1 flex-shrink-0">
                        <button
                          type="button"
                          onClick={(e) => handleDelete(e, rev.id)}
                          title="Delete review"
                          className="p-1.5 rounded-lg text-slate-400 hover:text-rose-500 hover:bg-rose-500/10 transition"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                        <ChevronRight className="w-3.5 h-3.5 text-slate-400" />
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </aside>

        {/* Main Workspace: Submit Panel + Selected Report */}
        <section className="lg:col-span-8 xl:col-span-9 space-y-6">
          <SubmitCodePanel darkMode={darkMode} onReviewCreated={handleReviewCreated} />
          <ReviewReportView review={selectedReview} />
        </section>
      </main>

      <ProfileModal open={profileOpen} onClose={() => setProfileOpen(false)} />
    </div>
  );
}
