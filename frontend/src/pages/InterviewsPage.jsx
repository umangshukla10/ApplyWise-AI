import { useState, useEffect, useCallback } from "react";
import { Link } from "react-router-dom";
import {
  getInterviews,
  createInterview,
  updateInterview,
  updateInterviewStatus,
  deleteInterview,
} from "../api/interviews";
import { getApplications } from "../api/applications";

const INTERVIEW_TYPES = [
  { value: "TECHNICAL", label: "Technical Round" },
  { value: "SYSTEM_DESIGN", label: "System Design" },
  { value: "BEHAVIORAL", label: "Behavioral / Leadership" },
  { value: "HR_SCREENING", label: "HR Screening" },
  { value: "ONLINE_ASSESSMENT", label: "Online Assessment" },
  { value: "FINAL_ROUND", label: "Final / Partner Round" },
];

export default function InterviewsPage() {
  // Tab: 'upcoming' | 'past' | 'all'
  const [tab, setTab] = useState("upcoming");

  const [interviews, setInterviews] = useState([]);
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Modals
  const [showScheduleModal, setShowScheduleModal] = useState(false);
  const [showFeedbackModal, setShowFeedbackModal] = useState(false);
  const [editingInterview, setEditingInterview] = useState(null);
  const [selectedForFeedback, setSelectedForFeedback] = useState(null);

  // Schedule Form State
  const [formData, setFormData] = useState({
    applicationId: "",
    companyName: "",
    jobRole: "",
    interviewType: "TECHNICAL",
    interviewDate: "",
    location: "",
    interviewerNames: "",
    notes: "",
  });

  // Feedback Form State
  const [feedbackData, setFeedbackData] = useState({
    status: "COMPLETED",
    rating: 5,
    feedback: "",
  });

  // Load interviews
  const loadInterviews = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = {};
      if (tab === "upcoming") params.upcoming = true;
      if (tab === "past") params.upcoming = false;

      const res = await getInterviews(params);
      const data = res.data?.data || res.data;
      setInterviews(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error(err);
      setError("Failed to load interviews.");
    } finally {
      setLoading(false);
    }
  }, [tab]);

  useEffect(() => {
    loadInterviews();
  }, [loadInterviews]);

  // Load applications for selection dropdown
  useEffect(() => {
    getApplications()
      .then((res) => {
        const data = res.data?.data || res.data;
        const list = Array.isArray(data) ? data : data?.content || [];
        setApplications(list);
      })
      .catch((err) => console.error("Error loading applications:", err));
  }, []);

  // Handle application dropdown change in form
  const handleAppSelect = (appId) => {
    if (!appId) {
      setFormData((prev) => ({ ...prev, applicationId: "" }));
      return;
    }
    const selected = applications.find((a) => a.id === Number(appId));
    if (selected) {
      setFormData((prev) => ({
        ...prev,
        applicationId: selected.id,
        companyName: selected.companyName || "",
        jobRole: selected.jobRole || "",
      }));
    }
  };

  // Open Schedule Modal (Create or Edit)
  const openScheduleModal = (interview = null) => {
    if (interview) {
      setEditingInterview(interview);
      setFormData({
        applicationId: interview.applicationId || "",
        companyName: interview.companyName || "",
        jobRole: interview.jobRole || "",
        interviewType: interview.interviewType || "TECHNICAL",
        interviewDate: interview.interviewDate ? interview.interviewDate.substring(0, 16) : "",
        location: interview.location || "",
        interviewerNames: interview.interviewerNames || "",
        notes: interview.notes || "",
      });
    } else {
      setEditingInterview(null);
      // Default to 2 days from now at 10:00 AM
      const d = new Date();
      d.setDate(d.getDate() + 2);
      d.setHours(10, 0, 0, 0);
      const defaultIso = d.toISOString().substring(0, 16);

      setFormData({
        applicationId: "",
        companyName: "",
        jobRole: "",
        interviewType: "TECHNICAL",
        interviewDate: defaultIso,
        location: "",
        interviewerNames: "",
        notes: "",
      });
    }
    setShowScheduleModal(true);
  };

  // Submit Schedule Form
  const handleScheduleSubmit = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        applicationId: formData.applicationId ? Number(formData.applicationId) : null,
        companyName: formData.companyName.trim(),
        jobRole: formData.jobRole.trim(),
        interviewType: formData.interviewType,
        interviewDate: formData.interviewDate,
        location: formData.location.trim() || null,
        interviewerNames: formData.interviewerNames.trim() || null,
        notes: formData.notes.trim() || null,
      };

      if (editingInterview) {
        await updateInterview(editingInterview.id, payload);
      } else {
        await createInterview(payload);
      }

      setShowScheduleModal(false);
      loadInterviews();
    } catch (err) {
      alert("Failed to save interview: " + (err.response?.data?.message || err.message));
    }
  };

  // Open Feedback Modal
  const openFeedbackModal = (interview) => {
    setSelectedForFeedback(interview);
    setFeedbackData({
      status: interview.status === "SCHEDULED" ? "COMPLETED" : interview.status,
      rating: interview.rating || 5,
      feedback: interview.feedback || "",
    });
    setShowFeedbackModal(true);
  };

  // Submit Feedback Form
  const handleFeedbackSubmit = async (e) => {
    e.preventDefault();
    if (!selectedForFeedback) return;
    try {
      await updateInterviewStatus(selectedForFeedback.id, feedbackData);
      setShowFeedbackModal(false);
      loadInterviews();
    } catch (err) {
      alert("Failed to record feedback: " + (err.response?.data?.message || err.message));
    }
  };

  // Delete Interview
  const handleDelete = async (id) => {
    if (!window.confirm("Are you sure you want to delete this interview record?")) return;
    try {
      await deleteInterview(id);
      loadInterviews();
    } catch (err) {
      alert("Failed to delete interview: " + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4 mb-8">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-800">
              Multi-Round Tracking
            </span>
            <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800">
              Feature E
            </span>
          </div>
          <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">
            Interview Management
          </h1>
          <p className="text-slate-600 mt-1 max-w-2xl text-sm">
            Track upcoming rounds, meeting links, post-interview performance reflections, and prepare questions seamlessly.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={() => openScheduleModal()}
            className="px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-semibold text-sm shadow-md hover:shadow-lg transition-all flex items-center gap-2"
          >
            <span>📅</span>
            <span>Schedule Interview</span>
          </button>
        </div>
      </div>

      {/* Tabs Bar */}
      <div className="flex items-center justify-between border-b border-slate-200 mb-6">
        <div className="flex gap-4">
          <button
            onClick={() => setTab("upcoming")}
            className={`pb-3 text-sm font-semibold border-b-2 transition-all ${
              tab === "upcoming"
                ? "border-indigo-600 text-indigo-600"
                : "border-transparent text-slate-500 hover:text-slate-900"
            }`}
          >
            Upcoming Rounds
          </button>
          <button
            onClick={() => setTab("past")}
            className={`pb-3 text-sm font-semibold border-b-2 transition-all ${
              tab === "past"
                ? "border-indigo-600 text-indigo-600"
                : "border-transparent text-slate-500 hover:text-slate-900"
            }`}
          >
            Past & Completed
          </button>
          <button
            onClick={() => setTab("all")}
            className={`pb-3 text-sm font-semibold border-b-2 transition-all ${
              tab === "all"
                ? "border-indigo-600 text-indigo-600"
                : "border-transparent text-slate-500 hover:text-slate-900"
            }`}
          >
            All Interviews
          </button>
        </div>

        <span className="text-xs text-slate-500 hidden sm:inline">
          {interviews.length} interview{interviews.length === 1 ? "" : "s"} listed
        </span>
      </div>

      {/* Error Banner */}
      {error && (
        <div className="p-4 mb-6 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-sm">
          ⚠️ {error}
        </div>
      )}

      {/* Loading */}
      {loading && (
        <div className="py-16 text-center text-slate-500 text-sm">
          Loading interviews...
        </div>
      )}

      {/* Empty State */}
      {!loading && interviews.length === 0 && (
        <div className="bg-white rounded-2xl border border-slate-200 border-dashed p-12 text-center text-slate-500">
          <div className="text-4xl mb-3">📅</div>
          <h3 className="text-base font-bold text-slate-800 mb-1">
            No Interviews Found
          </h3>
          <p className="text-xs text-slate-500 max-w-sm mx-auto mb-4">
            {tab === "upcoming"
              ? "You have no upcoming interview rounds scheduled right now."
              : "No interview records in this view."}
          </p>
          <button
            onClick={() => openScheduleModal()}
            className="px-4 py-2 rounded-xl bg-indigo-600 text-white font-semibold text-xs shadow-sm hover:bg-indigo-700 transition-all"
          >
            + Schedule an Interview Round
          </button>
        </div>
      )}

      {/* Interview Cards Grid */}
      {!loading && interviews.length > 0 && (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {interviews.map((item) => {
            const formattedDate = new Date(item.interviewDate).toLocaleString(undefined, {
              weekday: "short",
              month: "short",
              day: "numeric",
              year: "numeric",
              hour: "2-digit",
              minute: "2-digit",
            });

            const isFuture = new Date(item.interviewDate) > new Date();

            return (
              <div
                key={item.id}
                className="bg-white rounded-2xl border border-slate-200 shadow-sm hover:shadow-md transition-all flex flex-col justify-between overflow-hidden"
              >
                <div className="p-5 space-y-4">
                  {/* Top Badges */}
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className={`text-xs font-semibold px-2.5 py-0.5 rounded-full border ${
                        item.status === "COMPLETED"
                          ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                          : item.status === "CANCELLED"
                          ? "bg-rose-50 text-rose-700 border-rose-200"
                          : item.status === "RESCHEDULED"
                          ? "bg-amber-50 text-amber-700 border-amber-200"
                          : "bg-blue-50 text-blue-700 border-blue-200"
                      }`}
                    >
                      {item.status}
                    </span>

                    <span className="text-xs font-semibold px-2 py-0.5 rounded-md bg-indigo-50 text-indigo-700">
                      {item.interviewType}
                    </span>
                  </div>

                  {/* Company & Role */}
                  <div>
                    <h3 className="text-lg font-bold text-slate-900">{item.companyName}</h3>
                    <p className="text-xs font-medium text-slate-600">{item.jobRole}</p>
                  </div>

                  {/* Date & Time */}
                  <div className="bg-slate-50 rounded-xl p-3 border border-slate-100 flex items-center gap-2.5 text-xs text-slate-700">
                    <span className="text-base">🕒</span>
                    <div>
                      <span className="font-semibold block">{formattedDate}</span>
                      {isFuture && (
                        <span className="text-[10px] text-indigo-600 font-bold uppercase tracking-wider">
                          Upcoming Round
                        </span>
                      )}
                    </div>
                  </div>

                  {/* Location / Meeting link */}
                  {item.location && (
                    <div className="text-xs text-slate-600">
                      <span className="font-semibold text-slate-800">Location / Link: </span>
                      {item.location.startsWith("http") ? (
                        <a
                          href={item.location}
                          target="_blank"
                          rel="noreferrer"
                          className="text-indigo-600 hover:underline break-all"
                        >
                          {item.location}
                        </a>
                      ) : (
                        <span>{item.location}</span>
                      )}
                    </div>
                  )}

                  {/* Interviewer Names */}
                  {item.interviewerNames && (
                    <div className="text-xs text-slate-600">
                      <span className="font-semibold text-slate-800">Interviewers: </span>
                      <span>{item.interviewerNames}</span>
                    </div>
                  )}

                  {/* Prep Notes */}
                  {item.notes && (
                    <div className="bg-amber-50/60 p-2.5 rounded-xl border border-amber-200/60 text-xs text-amber-900">
                      <span className="font-bold block mb-0.5">📌 Prep Notes:</span>
                      <p className="line-clamp-2 text-amber-800">{item.notes}</p>
                    </div>
                  )}

                  {/* Post-Interview Reflections */}
                  {item.feedback && (
                    <div className="bg-emerald-50/60 p-2.5 rounded-xl border border-emerald-200/60 text-xs text-emerald-900">
                      <div className="flex items-center justify-between mb-0.5">
                        <span className="font-bold">💬 Post-Interview Reflection:</span>
                        {item.rating && (
                          <span className="font-bold text-amber-500">
                            {"★".repeat(item.rating)}
                            {"☆".repeat(5 - item.rating)}
                          </span>
                        )}
                      </div>
                      <p className="line-clamp-2 text-emerald-800">{item.feedback}</p>
                    </div>
                  )}
                </div>

                {/* Footer Actions */}
                <div className="px-5 py-3.5 bg-slate-50 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5">
                    {/* Practice Questions shortcut */}
                    <Link
                      to={
                        item.applicationId
                          ? `/interview-prep?applicationId=${item.applicationId}`
                          : `/interview-prep`
                      }
                      className="px-2.5 py-1 rounded-lg text-xs font-semibold bg-white border border-slate-200 text-indigo-600 hover:bg-indigo-50 transition-all flex items-center gap-1"
                      title="Practice targeted questions for this interview"
                    >
                      <span>🎯</span>
                      <span>Prep</span>
                    </Link>

                    {/* Feedback / Complete */}
                    <button
                      onClick={() => openFeedbackModal(item)}
                      className="px-2.5 py-1 rounded-lg text-xs font-semibold bg-white border border-slate-200 text-slate-700 hover:bg-slate-100 transition-all"
                    >
                      {item.status === "COMPLETED" ? "Edit Feedback" : "Mark Done"}
                    </button>
                  </div>

                  <div className="flex items-center gap-1">
                    <button
                      onClick={() => openScheduleModal(item)}
                      className="p-1.5 text-slate-400 hover:text-slate-600 rounded-lg hover:bg-slate-200 transition-all"
                      title="Edit interview details"
                    >
                      ✏️
                    </button>
                    <button
                      onClick={() => handleDelete(item.id)}
                      className="p-1.5 text-rose-400 hover:text-rose-600 rounded-lg hover:bg-rose-50 transition-all"
                      title="Delete interview"
                    >
                      🗑️
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* ================= SCHEDULE / EDIT MODAL ================= */}
      {showScheduleModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b pb-3">
              <h3 className="text-lg font-bold text-slate-900">
                {editingInterview ? "Edit Interview Round" : "Schedule Interview Round"}
              </h3>
              <button
                onClick={() => setShowScheduleModal(false)}
                className="text-slate-400 hover:text-slate-600 text-xl font-bold"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleScheduleSubmit} className="space-y-4 text-xs">
              {/* Optional Job Application Dropdown */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Link to Job Application (Optional)
                </label>
                <select
                  value={formData.applicationId}
                  onChange={(e) => handleAppSelect(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 p-2.5 bg-white text-slate-800 focus:ring-2 focus:ring-indigo-500"
                >
                  <option value="">-- No linked application --</option>
                  {applications.map((app) => (
                    <option key={app.id} value={app.id}>
                      {app.companyName} – {app.jobRole} ({app.status})
                    </option>
                  ))}
                </select>
              </div>

              {/* Company Name & Role */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Company Name *
                  </label>
                  <input
                    type="text"
                    required
                    value={formData.companyName}
                    onChange={(e) => setFormData({ ...formData, companyName: e.target.value })}
                    placeholder="e.g. Google"
                    className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                  />
                </div>
                <div>
                  <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Job Role *
                  </label>
                  <input
                    type="text"
                    required
                    value={formData.jobRole}
                    onChange={(e) => setFormData({ ...formData, jobRole: e.target.value })}
                    placeholder="e.g. Backend Engineer"
                    className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                  />
                </div>
              </div>

              {/* Round Type & Date */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Round Type
                  </label>
                  <select
                    value={formData.interviewType}
                    onChange={(e) => setFormData({ ...formData, interviewType: e.target.value })}
                    className="w-full rounded-xl border border-slate-300 p-2.5 bg-white text-slate-800"
                  >
                    {INTERVIEW_TYPES.map((t) => (
                      <option key={t.value} value={t.value}>
                        {t.label}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Date & Time *
                  </label>
                  <input
                    type="datetime-local"
                    required
                    value={formData.interviewDate}
                    onChange={(e) => setFormData({ ...formData, interviewDate: e.target.value })}
                    className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                  />
                </div>
              </div>

              {/* Meeting Link or Location */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Meeting Link or Location
                </label>
                <input
                  type="text"
                  value={formData.location}
                  onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                  placeholder="e.g. Google Meet URL or HQ Office address"
                  className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                />
              </div>

              {/* Interviewer Names */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Interviewer Names
                </label>
                <input
                  type="text"
                  value={formData.interviewerNames}
                  onChange={(e) => setFormData({ ...formData, interviewerNames: e.target.value })}
                  placeholder="e.g. Alex (Engineering Manager), Priya (Staff SWE)"
                  className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                />
              </div>

              {/* Notes */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Preparation Notes
                </label>
                <textarea
                  rows={3}
                  value={formData.notes}
                  onChange={(e) => setFormData({ ...formData, notes: e.target.value })}
                  placeholder="Key projects to highlight, system design diagrams to review, questions to ask interviewers..."
                  className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                />
              </div>

              {/* Buttons */}
              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowScheduleModal(false)}
                  className="px-4 py-2 rounded-xl bg-slate-100 text-slate-700 font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-semibold shadow-sm"
                >
                  {editingInterview ? "Update Round" : "Schedule Round"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ================= POST-INTERVIEW FEEDBACK MODAL ================= */}
      {showFeedbackModal && selectedForFeedback && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-base font-bold text-slate-900">Post-Interview Reflection</h3>
                <p className="text-xs text-slate-500">
                  {selectedForFeedback.companyName} – {selectedForFeedback.jobRole}
                </p>
              </div>
              <button
                onClick={() => setShowFeedbackModal(false)}
                className="text-slate-400 hover:text-slate-600 text-xl font-bold"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleFeedbackSubmit} className="space-y-4 text-xs">
              {/* Status */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Interview Status
                </label>
                <select
                  value={feedbackData.status}
                  onChange={(e) => setFeedbackData({ ...feedbackData, status: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 p-2.5 bg-white text-slate-800"
                >
                  <option value="COMPLETED">Completed</option>
                  <option value="RESCHEDULED">Rescheduled</option>
                  <option value="CANCELLED">Cancelled</option>
                  <option value="SCHEDULED">Scheduled</option>
                </select>
              </div>

              {/* Self Rating */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Self-Performance Rating
                </label>
                <div className="flex gap-2">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      type="button"
                      key={star}
                      onClick={() => setFeedbackData({ ...feedbackData, rating: star })}
                      className={`flex-1 py-2 rounded-xl border font-bold text-sm transition-all ${
                        feedbackData.rating >= star
                          ? "bg-amber-50 border-amber-300 text-amber-600"
                          : "bg-slate-50 border-slate-200 text-slate-400"
                      }`}
                    >
                      ★ {star}
                    </button>
                  ))}
                </div>
              </div>

              {/* Reflections */}
              <div>
                <label className="block font-bold text-slate-700 uppercase tracking-wider mb-1">
                  Questions Asked & Reflection Notes
                </label>
                <textarea
                  rows={4}
                  value={feedbackData.feedback}
                  onChange={(e) => setFeedbackData({ ...feedbackData, feedback: e.target.value })}
                  placeholder="What coding or architecture questions were asked? What went smoothly? What should you review before the next round?"
                  className="w-full rounded-xl border border-slate-300 p-2.5 text-slate-800"
                />
              </div>

              {/* Buttons */}
              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowFeedbackModal(false)}
                  className="px-4 py-2 rounded-xl bg-slate-100 text-slate-700 font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-semibold shadow-sm"
                >
                  Save Feedback
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
