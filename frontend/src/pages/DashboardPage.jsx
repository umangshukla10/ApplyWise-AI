import { useEffect, useState, useCallback } from "react";
import { Link } from "react-router-dom";
import { getDashboardStats } from "../api/dashboard";

const STATUS_CONFIG = {
  APPLIED: { label: "Applied", color: "bg-blue-100 text-blue-800 border-blue-200" },
  SHORTLISTED: { label: "Shortlisted", color: "bg-purple-100 text-purple-800 border-purple-200" },
  INTERVIEW: { label: "Interview", color: "bg-amber-100 text-amber-800 border-amber-200" },
  OFFERED: { label: "Offered", color: "bg-emerald-100 text-emerald-800 border-emerald-200" },
  REJECTED: { label: "Rejected", color: "bg-rose-100 text-rose-800 border-rose-200" },
  WITHDRAWN: { label: "Withdrawn", color: "bg-slate-100 text-slate-700 border-slate-200" },
};

export default function DashboardPage() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadStats = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const response = await getDashboardStats();
      const data = response.data?.data || response.data;
      setStats(data);
    } catch (err) {
      console.error("Failed to load dashboard metrics:", err);
      setError(
        err.response?.data?.message ||
          "Failed to load dashboard metrics. Please check your backend connection."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadStats();
  }, [loadStats]);

  return (
    <div className="min-h-screen bg-slate-50/50 p-6 lg:p-8">
      <div className="max-w-7xl mx-auto space-y-8">
        {/* Welcome Header */}
        <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div>
            <div className="flex items-center gap-2 mb-1">
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-blue-100 text-blue-800">
                Candidate Control Center
              </span>
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800">
                Real-Time Analytics
              </span>
            </div>
            <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">
              ApplyWise AI Dashboard
            </h1>
            <p className="text-slate-600 text-sm mt-1">
              Holistic career progress tracking across applications, resumes, interviews, and AI study prep.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/applications"
              className="px-4 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-xs shadow-sm hover:shadow-md transition-all flex items-center gap-1.5"
            >
              <span>+</span>
              <span>New Application</span>
            </Link>
            <Link
              to="/interviews"
              className="px-4 py-2.5 rounded-xl bg-white border border-slate-200 text-slate-700 hover:bg-slate-50 font-semibold text-xs shadow-xs transition-all flex items-center gap-1.5"
            >
              <span>📅</span>
              <span>Schedule Round</span>
            </Link>
          </div>
        </div>

        {/* Error State */}
        {error && (
          <div className="bg-rose-50 border border-rose-200 text-rose-800 text-sm p-4 rounded-2xl flex items-center justify-between">
            <span>⚠️ {error}</span>
            <button
              onClick={loadStats}
              className="text-xs bg-rose-100 hover:bg-rose-200 text-rose-900 px-3 py-1.5 rounded-lg font-semibold transition"
            >
              Retry
            </button>
          </div>
        )}

        {/* Loading State */}
        {loading && (
          <div className="py-24 text-center text-slate-500 text-sm space-y-3">
            <div className="inline-block animate-spin rounded-full h-8 w-8 border-4 border-blue-600 border-t-transparent" />
            <p>Aggregating real-time career analytics...</p>
          </div>
        )}

        {!loading && stats && (
          <>
            {/* Top KPI Cards */}
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
              {/* Total Applications */}
              <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-xs hover:border-blue-200 transition-all">
                <p className="text-xs font-bold text-slate-500 uppercase tracking-wider">
                  Total Applications
                </p>
                <p className="text-3xl font-black text-slate-900 mt-2">
                  {stats.totalApplications}
                </p>
                <p className="text-[11px] text-slate-500 mt-1">Across all target companies</p>
              </div>

              {/* Interview Conversion Rate */}
              <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-xs hover:border-amber-200 transition-all">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-bold text-amber-700 uppercase tracking-wider">
                    Interview Rate
                  </p>
                  <span className="text-sm">🎯</span>
                </div>
                <p className="text-3xl font-black text-amber-600 mt-2">
                  {stats.interviewRate}%
                </p>
                <p className="text-[11px] text-slate-500 mt-1">
                  Reached interview or offer stage
                </p>
              </div>

              {/* Offer Conversion Rate */}
              <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-xs hover:border-emerald-200 transition-all">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-bold text-emerald-700 uppercase tracking-wider">
                    Offer Rate
                  </p>
                  <span className="text-sm">🏆</span>
                </div>
                <p className="text-3xl font-black text-emerald-600 mt-2">
                  {stats.offerRate}%
                </p>
                <p className="text-[11px] text-slate-500 mt-1">Applications resulting in offers</p>
              </div>

              {/* Active Resume */}
              <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-xs hover:border-indigo-200 transition-all">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-bold text-indigo-700 uppercase tracking-wider">
                    Active Resume
                  </p>
                  <span className="text-sm">📄</span>
                </div>
                {stats.activeResumeFileName ? (
                  <>
                    <p className="text-base font-bold text-slate-900 mt-2 truncate" title={stats.activeResumeFileName}>
                      {stats.activeResumeFileName}
                    </p>
                    <p className="text-[11px] text-indigo-600 font-semibold mt-1">
                      Version {stats.activeResumeVersion} (Active)
                    </p>
                  </>
                ) : (
                  <>
                    <p className="text-sm font-semibold text-slate-400 mt-2">No active resume</p>
                    <Link to="/resumes" className="text-[11px] text-blue-600 hover:underline mt-1 block">
                      Upload Resume →
                    </Link>
                  </>
                )}
              </div>

              {/* Interview Prep Mastery */}
              <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-xs hover:border-purple-200 transition-all">
                <div className="flex items-center justify-between">
                  <p className="text-xs font-bold text-purple-700 uppercase tracking-wider">
                    Study Mastery
                  </p>
                  <span className="text-sm">📚</span>
                </div>
                <p className="text-3xl font-black text-purple-600 mt-2">
                  {stats.questionMasteryPercentage}%
                </p>
                <p className="text-[11px] text-slate-500 mt-1">
                  {stats.masteredQuestionsCount} of {stats.totalSavedQuestions} questions mastered
                </p>
              </div>
            </div>

            {/* Pipeline Breakdown */}
            <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-xs space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-slate-900">Application Pipeline Status</h2>
                  <p className="text-xs text-slate-500">Live breakdown across each stage of your job search</p>
                </div>
                <Link to="/applications" className="text-xs font-semibold text-blue-600 hover:underline">
                  Manage Applications →
                </Link>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
                {Object.entries(STATUS_CONFIG).map(([key, config]) => {
                  const count = stats.applicationsByStatus?.[key] || 0;
                  const pct =
                    stats.totalApplications > 0
                      ? Math.round((count / stats.totalApplications) * 100)
                      : 0;

                  return (
                    <div
                      key={key}
                      className="p-3.5 rounded-xl border border-slate-100 bg-slate-50/50 flex flex-col justify-between"
                    >
                      <div className="flex items-center justify-between">
                        <span className={`text-[10px] font-bold px-2 py-0.5 rounded-md border ${config.color}`}>
                          {config.label}
                        </span>
                        <span className="text-xs text-slate-400 font-semibold">{pct}%</span>
                      </div>
                      <p className="text-2xl font-black text-slate-900 mt-3">{count}</p>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Middle Grid: Upcoming Interviews & Quick Actions */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
              {/* Upcoming Interviews Widget (7 cols) */}
              <div className="lg:col-span-7 bg-white border border-slate-200 rounded-2xl p-6 shadow-xs flex flex-col justify-between space-y-4">
                <div>
                  <div className="flex items-center justify-between mb-4">
                    <div className="flex items-center gap-2">
                      <span className="text-lg">📅</span>
                      <div>
                        <h2 className="text-base font-bold text-slate-900">Upcoming Interviews</h2>
                        <p className="text-xs text-slate-500">Next scheduled rounds requiring preparation</p>
                      </div>
                    </div>
                    <Link to="/interviews" className="text-xs font-semibold text-blue-600 hover:underline">
                      View All ({stats.upcomingInterviewsCount}) →
                    </Link>
                  </div>

                  {stats.upcomingInterviews && stats.upcomingInterviews.length > 0 ? (
                    <div className="space-y-3">
                      {stats.upcomingInterviews.map((item) => {
                        const dateFormatted = new Date(item.interviewDate).toLocaleString(undefined, {
                          weekday: "short",
                          month: "short",
                          day: "numeric",
                          hour: "2-digit",
                          minute: "2-digit",
                        });

                        return (
                          <div
                            key={item.id}
                            className="p-3.5 rounded-xl border border-slate-100 bg-slate-50/60 hover:bg-slate-50 flex items-center justify-between gap-4 transition-all"
                          >
                            <div className="space-y-1 flex-1">
                              <div className="flex items-center gap-2">
                                <span className="text-xs font-bold text-slate-900">
                                  {item.companyName}
                                </span>
                                <span className="text-[10px] font-semibold px-2 py-0.5 rounded-md bg-indigo-50 text-indigo-700">
                                  {item.interviewType}
                                </span>
                              </div>
                              <p className="text-xs text-slate-600">{item.jobRole}</p>
                              <p className="text-[11px] text-slate-500 flex items-center gap-1">
                                <span>🕒</span>
                                <span>{dateFormatted}</span>
                              </p>
                            </div>

                            <div className="flex items-center gap-2 shrink-0">
                              <Link
                                to={
                                  item.applicationId
                                    ? `/interview-prep?applicationId=${item.applicationId}`
                                    : `/interview-prep`
                                }
                                className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white transition-all shadow-xs"
                              >
                                Practice Questions
                              </Link>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  ) : (
                    <div className="py-10 text-center border border-dashed border-slate-200 rounded-xl text-slate-500 text-xs space-y-2">
                      <p className="text-2xl">🎉</p>
                      <p className="font-semibold text-slate-700">No Upcoming Interviews Scheduled</p>
                      <p className="text-slate-400">Keep applying and practicing with ApplyWise AI!</p>
                      <Link
                        to="/interviews"
                        className="inline-block px-3 py-1.5 rounded-lg bg-blue-600 text-white font-semibold text-xs mt-2"
                      >
                        + Schedule an Interview
                      </Link>
                    </div>
                  )}
                </div>
              </div>

              {/* Quick Actions & AI Shortcuts (5 cols) */}
              <div className="lg:col-span-5 bg-white border border-slate-200 rounded-2xl p-6 shadow-xs flex flex-col justify-between space-y-4">
                <div>
                  <h2 className="text-base font-bold text-slate-900 mb-1 flex items-center gap-2">
                    <span>⚡</span> Smart Tools & Shortcuts
                  </h2>
                  <p className="text-xs text-slate-500 mb-4">
                    Quick navigation to AI assistant features
                  </p>

                  <div className="space-y-3">
                    <Link
                      to="/ai-advisor"
                      className="p-3 rounded-xl border border-indigo-100 bg-indigo-50/40 hover:bg-indigo-50 transition-all flex items-center justify-between group"
                    >
                      <div className="flex items-center gap-3">
                        <span className="text-xl">🤖</span>
                        <div>
                          <p className="text-xs font-bold text-slate-900 group-hover:text-indigo-600 transition-colors">
                            AI Resume Matcher
                          </p>
                          <p className="text-[11px] text-slate-500">
                            Calculate match scores and keyword suggestions
                          </p>
                        </div>
                      </div>
                      <span className="text-xs text-indigo-600 font-bold">→</span>
                    </Link>

                    <Link
                      to="/interview-prep"
                      className="p-3 rounded-xl border border-emerald-100 bg-emerald-50/40 hover:bg-emerald-50 transition-all flex items-center justify-between group"
                    >
                      <div className="flex items-center gap-3">
                        <span className="text-xl">🎯</span>
                        <div>
                          <p className="text-xs font-bold text-slate-900 group-hover:text-emerald-600 transition-colors">
                            AI Interview Preparation
                          </p>
                          <p className="text-[11px] text-slate-500">
                            Generate role questions & track concept mastery
                          </p>
                        </div>
                      </div>
                      <span className="text-xs text-emerald-600 font-bold">→</span>
                    </Link>

                    <Link
                      to="/resumes"
                      className="p-3 rounded-xl border border-blue-100 bg-blue-50/40 hover:bg-blue-50 transition-all flex items-center justify-between group"
                    >
                      <div className="flex items-center gap-3">
                        <span className="text-xl">📄</span>
                        <div>
                          <p className="text-xs font-bold text-slate-900 group-hover:text-blue-600 transition-colors">
                            Resume Version Manager
                          </p>
                          <p className="text-[11px] text-slate-500">
                            Upload, inspect text and manage versions
                          </p>
                        </div>
                      </div>
                      <span className="text-xs text-blue-600 font-bold">→</span>
                    </Link>

                    <Link
                      to="/applications"
                      className="p-3 rounded-xl border border-slate-200 bg-slate-50/60 hover:bg-slate-100 transition-all flex items-center justify-between group"
                    >
                      <div className="flex items-center gap-3">
                        <span className="text-xl">📋</span>
                        <div>
                          <p className="text-xs font-bold text-slate-900 group-hover:text-blue-600 transition-colors">
                            Job Applications Table
                          </p>
                          <p className="text-[11px] text-slate-500">
                            Search, filter, paginate and update statuses
                          </p>
                        </div>
                      </div>
                      <span className="text-xs text-slate-600 font-bold">→</span>
                    </Link>
                  </div>
                </div>
              </div>
            </div>

            {/* Recent Applications Activity */}
            {stats.recentApplications && stats.recentApplications.length > 0 && (
              <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-xs space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <h2 className="text-base font-bold text-slate-900">Recent Applications Activity</h2>
                    <p className="text-xs text-slate-500">Latest submissions and pipeline updates</p>
                  </div>
                  <Link to="/applications" className="text-xs font-semibold text-blue-600 hover:underline">
                    View Full List →
                  </Link>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-slate-200 text-slate-500 font-bold uppercase tracking-wider">
                        <th className="py-2.5 px-3">Company</th>
                        <th className="py-2.5 px-3">Job Role</th>
                        <th className="py-2.5 px-3">Location / Type</th>
                        <th className="py-2.5 px-3">Status</th>
                        <th className="py-2.5 px-3">Date Applied</th>
                        <th className="py-2.5 px-3 text-right">Action</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {stats.recentApplications.map((app) => {
                        const statusConfig =
                          STATUS_CONFIG[app.status?.toUpperCase()] || STATUS_CONFIG.APPLIED;

                        return (
                          <tr key={app.id} className="hover:bg-slate-50/50 transition-colors">
                            <td className="py-3 px-3 font-bold text-slate-900">
                              {app.companyName}
                            </td>
                            <td className="py-3 px-3 text-slate-700">{app.jobRole}</td>
                            <td className="py-3 px-3 text-slate-500">
                              {app.location || "Remote"} {app.jobType ? `• ${app.jobType}` : ""}
                            </td>
                            <td className="py-3 px-3">
                              <span
                                className={`px-2 py-0.5 rounded-md text-[10px] font-bold border ${statusConfig.color}`}
                              >
                                {app.status}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-slate-500">
                              {app.applicationDate || "Recently"}
                            </td>
                            <td className="py-3 px-3 text-right">
                              <Link
                                to={`/ai-advisor?applicationId=${app.id}`}
                                className="px-2.5 py-1 rounded-lg bg-indigo-50 text-indigo-700 hover:bg-indigo-100 font-semibold transition-all inline-flex items-center gap-1"
                              >
                                <span>⚡</span>
                                <span>Match</span>
                              </Link>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
