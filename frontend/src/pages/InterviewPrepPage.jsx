import { useState, useEffect, useCallback } from "react";
import { useSearchParams } from "react-router-dom";
import {
  generateQuestions,
  saveQuestion,
  getSavedQuestions,
  updateSavedQuestion,
  deleteSavedQuestion,
  getStudyStats,
} from "../api/interviewPrep";
import { getApplications } from "../api/applications";

const CATEGORIES = [
  { value: "JAVA", label: "Java Core & JVM", icon: "☕" },
  { value: "SPRING_BOOT", label: "Spring Boot & Cloud", icon: "🍃" },
  { value: "SQL", label: "SQL & Databases", icon: "🗄️" },
  { value: "SYSTEM_DESIGN", label: "System Design & Microservices", icon: "🏗️" },
  { value: "BEHAVIORAL", label: "Behavioral & STAR", icon: "🤝" },
  { value: "JOB_SPECIFIC", label: "Role Specific", icon: "🎯" },
];

const DIFFICULTIES = [
  { value: "JUNIOR", label: "Junior (0-2 YOE)", badgeClass: "bg-blue-50 text-blue-700 border-blue-200" },
  { value: "MID", label: "Mid-Level (2-5 YOE)", badgeClass: "bg-emerald-50 text-emerald-700 border-emerald-200" },
  { value: "SENIOR", label: "Senior (5+ YOE)", badgeClass: "bg-purple-50 text-purple-700 border-purple-200" },
];

export default function InterviewPrepPage() {
  const [searchParams] = useSearchParams();
  const initialAppId = searchParams.get("applicationId") || searchParams.get("appId");

  // Tab: 'generator' | 'studyBank'
  const [activeTab, setActiveTab] = useState("generator");

  // Generator form state
  const [selectedCategory, setSelectedCategory] = useState("JAVA");
  const [selectedDifficulty, setSelectedDifficulty] = useState("MID");
  const [questionCount, setQuestionCount] = useState(5);
  const [selectedAppId, setSelectedAppId] = useState(initialAppId || "");
  const [customJobDesc, setCustomJobDesc] = useState("");
  const [applications, setApplications] = useState([]);

  // Generator result state
  const [generating, setGenerating] = useState(false);
  const [generateError, setGenerateError] = useState("");
  const [generatedQuestions, setGeneratedQuestions] = useState([]);
  const [expandedCards, setExpandedCards] = useState({});
  const [savingMap, setSavingMap] = useState({});

  // Study Bank state
  const [savedQuestions, setSavedQuestions] = useState([]);
  const [studyStats, setStudyStats] = useState(null);
  const [loadingBank, setLoadingBank] = useState(false);
  const [bankError, setBankError] = useState("");
  const [bankFilterCategory, setBankFilterCategory] = useState("");
  const [bankFilterMastered, setBankFilterMastered] = useState("ALL");
  const [editingNotesId, setEditingNotesId] = useState(null);
  const [noteText, setNoteText] = useState("");

  // Load applications for dropdown
  useEffect(() => {
    getApplications()
      .then((res) => {
        const data = res.data?.data || res.data;
        const list = Array.isArray(data) ? data : data?.content || [];
        setApplications(list);
      })
      .catch((err) => console.error("Error loading applications:", err));
  }, []);

  // Load study stats & saved questions when switching to Study Bank
  const loadBankData = useCallback(async () => {
    setLoadingBank(true);
    setBankError("");
    try {
      const [statsRes, questionsRes] = await Promise.all([
        getStudyStats(),
        getSavedQuestions({
          category: bankFilterCategory || undefined,
          mastered:
            bankFilterMastered === "MASTERED"
              ? true
              : bankFilterMastered === "PRACTICE"
              ? false
              : undefined,
        }),
      ]);

      const statsData = statsRes.data?.data || statsRes.data;
      setStudyStats(statsData);

      const qData = questionsRes.data?.data || questionsRes.data;
      setSavedQuestions(Array.isArray(qData) ? qData : []);
    } catch (err) {
      setBankError("Failed to load study bank data. Please try again.");
      console.error(err);
    } finally {
      setLoadingBank(false);
    }
  }, [bankFilterCategory, bankFilterMastered]);

  useEffect(() => {
    if (activeTab === "studyBank") {
      loadBankData();
    }
  }, [activeTab, loadBankData]);

  // Handle Generate Questions
  const handleGenerate = async (e) => {
    e.preventDefault();
    setGenerating(true);
    setGenerateError("");
    setGeneratedQuestions([]);
    setExpandedCards({});

    try {
      const payload = {
        category: selectedCategory,
        difficulty: selectedDifficulty,
        count: Number(questionCount),
        applicationId: selectedAppId ? Number(selectedAppId) : null,
        jobDescription: customJobDesc.trim() || null,
      };

      const res = await generateQuestions(payload);
      const list = res.data?.data || res.data;
      setGeneratedQuestions(Array.isArray(list) ? list : []);
    } catch (err) {
      const msg = err.response?.data?.message || "Failed to generate questions. Please try again.";
      setGenerateError(msg);
    } finally {
      setGenerating(false);
    }
  };

  // Toggle card expansion
  const toggleCard = (idx) => {
    setExpandedCards((prev) => ({ ...prev, [idx]: !prev[idx] }));
  };

  // Bookmark a generated question
  const handleSaveQuestion = async (q, idx) => {
    setSavingMap((prev) => ({ ...prev, [idx]: true }));
    try {
      const payload = {
        applicationId: q.applicationId || (selectedAppId ? Number(selectedAppId) : null),
        question: q.question,
        category: q.category,
        difficulty: q.difficulty,
        expectedKeyPoints: q.expectedKeyPoints || [],
        sampleAnswer: q.sampleAnswer,
        explanation: q.explanation,
        userNotes: "",
      };

      const res = await saveQuestion(payload);
      const saved = res.data?.data || res.data;

      // Update local state to show saved
      setGeneratedQuestions((prev) =>
        prev.map((item, i) => (i === idx ? { ...item, bookmarked: true, id: saved.id } : item))
      );
    } catch (err) {
      alert("Failed to bookmark question. " + (err.response?.data?.message || ""));
    } finally {
      setSavingMap((prev) => ({ ...prev, [idx]: false }));
    }
  };

  // Toggle mastery on saved question
  const handleToggleMastery = async (q) => {
    try {
      const updatedStatus = !q.mastered;
      await updateSavedQuestion(q.id, { isMastered: updatedStatus });
      setSavedQuestions((prev) =>
        prev.map((item) => (item.id === q.id ? { ...item, mastered: updatedStatus } : item))
      );
      // Reload stats
      const statsRes = await getStudyStats();
      setStudyStats(statsRes.data?.data || statsRes.data);
    } catch (err) {
      alert("Failed to update mastery status: " + (err.response?.data?.message || ""));
    }
  };

  // Delete saved question
  const handleDeleteSaved = async (id) => {
    if (!window.confirm("Remove this question from your study bank?")) return;
    try {
      await deleteSavedQuestion(id);
      setSavedQuestions((prev) => prev.filter((item) => item.id !== id));
      const statsRes = await getStudyStats();
      setStudyStats(statsRes.data?.data || statsRes.data);
    } catch (err) {
      alert("Failed to delete question: " + (err.response?.data?.message || ""));
    }
  };

  // Save notes on saved question
  const handleSaveNotes = async (id) => {
    try {
      await updateSavedQuestion(id, { userNotes: noteText });
      setSavedQuestions((prev) =>
        prev.map((item) => (item.id === id ? { ...item, userNotes: noteText } : item))
      );
      setEditingNotesId(null);
      setNoteText("");
    } catch (err) {
      alert("Failed to save notes: " + (err.response?.data?.message || ""));
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header Banner */}
      <div className="mb-8">
        <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
          <div>
            <div className="flex items-center gap-2 mb-1">
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-800">
                AI Powered & Curated Bank
              </span>
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800">
                Feature D
              </span>
            </div>
            <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">
              AI Interview Preparation
            </h1>
            <p className="text-slate-600 mt-1 max-w-2xl text-sm">
              Practice targeted technical and behavioral interview questions tailored to your applications,
              review structured model answers, and track your topic mastery.
            </p>
          </div>

          {/* Tab Buttons */}
          <div className="flex items-center bg-slate-100 p-1 rounded-xl border border-slate-200">
            <button
              onClick={() => setActiveTab("generator")}
              className={`px-4 py-2 text-sm font-semibold rounded-lg transition-all ${
                activeTab === "generator"
                  ? "bg-white text-indigo-600 shadow-sm"
                  : "text-slate-600 hover:text-slate-900"
              }`}
            >
              🎯 Question Generator
            </button>
            <button
              onClick={() => setActiveTab("studyBank")}
              className={`px-4 py-2 text-sm font-semibold rounded-lg transition-all ${
                activeTab === "studyBank"
                  ? "bg-white text-indigo-600 shadow-sm"
                  : "text-slate-600 hover:text-slate-900"
              }`}
            >
              📚 Study Bank & Mastery
            </button>
          </div>
        </div>
      </div>

      {/* ================= TAB 1: QUESTION GENERATOR ================= */}
      {activeTab === "generator" && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8">
          {/* Controls Form Column */}
          <div className="lg:col-span-5 space-y-6">
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
              <h2 className="text-lg font-bold text-slate-900 mb-4 flex items-center gap-2">
                <span>⚙️</span> Configure Practice Session
              </h2>

              <form onSubmit={handleGenerate} className="space-y-5">
                {/* Category Selection */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                    Question Category
                  </label>
                  <div className="grid grid-cols-2 gap-2">
                    {CATEGORIES.map((cat) => (
                      <button
                        type="button"
                        key={cat.value}
                        onClick={() => setSelectedCategory(cat.value)}
                        className={`flex items-center gap-2 p-2.5 rounded-xl border text-left text-xs font-semibold transition-all ${
                          selectedCategory === cat.value
                            ? "bg-indigo-50 border-indigo-400 text-indigo-900 shadow-xs"
                            : "bg-white border-slate-200 text-slate-700 hover:bg-slate-50"
                        }`}
                      >
                        <span className="text-base">{cat.icon}</span>
                        <span className="truncate">{cat.label}</span>
                      </button>
                    ))}
                  </div>
                </div>

                {/* Difficulty Selector */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                    Difficulty Level
                  </label>
                  <div className="grid grid-cols-3 gap-2">
                    {DIFFICULTIES.map((diff) => (
                      <button
                        type="button"
                        key={diff.value}
                        onClick={() => setSelectedDifficulty(diff.value)}
                        className={`py-2 px-3 rounded-xl border text-xs font-semibold text-center transition-all ${
                          selectedDifficulty === diff.value
                            ? "bg-slate-900 border-slate-900 text-white shadow-xs"
                            : "bg-white border-slate-200 text-slate-700 hover:bg-slate-50"
                        }`}
                      >
                        {diff.label.split(" ")[0]}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Question Count */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                    Number of Questions
                  </label>
                  <div className="flex gap-2">
                    {[3, 5, 8].map((count) => (
                      <button
                        type="button"
                        key={count}
                        onClick={() => setQuestionCount(count)}
                        className={`flex-1 py-1.5 rounded-lg border text-xs font-semibold transition-all ${
                          questionCount === count
                            ? "bg-indigo-600 text-white border-indigo-600"
                            : "bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100"
                        }`}
                      >
                        {count} Questions
                      </button>
                    ))}
                  </div>
                </div>

                {/* Optional Job Application Context */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Link to Job Application (Optional)
                  </label>
                  <p className="text-xs text-slate-500 mb-2">
                    AI will align questions with the company's tech stack and job description.
                  </p>
                  <select
                    value={selectedAppId}
                    onChange={(e) => setSelectedAppId(e.target.value)}
                    className="w-full text-xs rounded-xl border border-slate-300 px-3 py-2.5 bg-white text-slate-800 focus:outline-none focus:ring-2 focus:ring-indigo-500"
                  >
                    <option value="">-- No specific application (General Practice) --</option>
                    {applications.map((app) => (
                      <option key={app.id} value={app.id}>
                        {app.companyName} – {app.jobRole} ({app.status})
                      </option>
                    ))}
                  </select>
                </div>

                {/* Custom Job Description (when no app selected) */}
                {!selectedAppId && (
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                      Paste Job Description (Optional)
                    </label>
                    <textarea
                      rows={3}
                      value={customJobDesc}
                      onChange={(e) => setCustomJobDesc(e.target.value)}
                      placeholder="Paste key responsibilities or requirements to generate custom questions..."
                      className="w-full text-xs rounded-xl border border-slate-300 p-2.5 text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-indigo-500"
                    />
                  </div>
                )}

                {/* Submit Button */}
                <button
                  type="submit"
                  disabled={generating}
                  className="w-full py-3 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-semibold text-sm shadow-md hover:shadow-lg transition-all flex items-center justify-center gap-2 disabled:opacity-60"
                >
                  {generating ? (
                    <>
                      <svg className="animate-spin h-4 w-4 text-white" viewBox="0 0 24 24">
                        <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
                        <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                      </svg>
                      <span>Generating Targeted Questions...</span>
                    </>
                  ) : (
                    <>
                      <span>⚡</span>
                      <span>Generate Practice Questions</span>
                    </>
                  )}
                </button>
              </form>
            </div>

            {/* Quick Tips Box */}
            <div className="bg-slate-50 border border-slate-200 rounded-2xl p-4 text-xs text-slate-600 space-y-2">
              <p className="font-bold text-slate-800 flex items-center gap-1.5">
                <span>💡</span> Preparation Strategy
              </p>
              <ul className="list-disc pl-4 space-y-1">
                <li>Practice explaining concepts out loud before checking the model answer.</li>
                <li>Bookmark questions you hesitate on to review in your Study Bank.</li>
                <li>Use STAR method (Situation, Task, Action, Result) for Behavioral questions.</li>
              </ul>
            </div>
          </div>

          {/* Results Column */}
          <div className="lg:col-span-7 space-y-4">
            {generateError && (
              <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-sm">
                ⚠️ {generateError}
              </div>
            )}

            {generating && (
              <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center shadow-sm space-y-4">
                <div className="inline-flex p-3 rounded-full bg-indigo-50 text-indigo-600 animate-pulse">
                  <svg className="animate-spin h-8 w-8" viewBox="0 0 24 24">
                    <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
                    <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                  </svg>
                </div>
                <h3 className="text-base font-bold text-slate-900">
                  Synthesizing Interview Questions...
                </h3>
                <p className="text-xs text-slate-500 max-w-sm mx-auto">
                  Analyzing role context, seniority requirements, and constructing comprehensive model answers and evaluation rubrics.
                </p>
              </div>
            )}

            {!generating && generatedQuestions.length === 0 && !generateError && (
              <div className="bg-white rounded-2xl border border-slate-200 border-dashed p-12 text-center text-slate-500">
                <div className="text-4xl mb-3">🎯</div>
                <h3 className="text-base font-bold text-slate-800 mb-1">
                  Ready to Practice?
                </h3>
                <p className="text-xs text-slate-500 max-w-md mx-auto">
                  Select your topic category and seniority on the left, then click{" "}
                  <strong>Generate Practice Questions</strong> to receive curated, role-specific questions with deep model answers.
                </p>
              </div>
            )}

            {!generating && generatedQuestions.length > 0 && (
              <div className="space-y-4">
                <div className="flex items-center justify-between px-1">
                  <h3 className="text-sm font-bold text-slate-800">
                    Generated Practice Set ({generatedQuestions.length} Questions)
                  </h3>
                  <span className="text-xs text-slate-500">
                    Click each question to inspect key points & answer
                  </span>
                </div>

                {generatedQuestions.map((q, idx) => {
                  const isExpanded = !!expandedCards[idx];
                  const isSaving = !!savingMap[idx];

                  return (
                    <div
                      key={idx}
                      className="bg-white rounded-2xl border border-slate-200 shadow-xs hover:border-indigo-200 transition-all overflow-hidden"
                    >
                      {/* Card Header */}
                      <div className="p-5">
                        <div className="flex items-start justify-between gap-4">
                          <div className="space-y-2 flex-1">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700">
                                #{idx + 1}
                              </span>
                              <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
                                {q.category}
                              </span>
                              <span
                                className={`text-xs font-semibold px-2 py-0.5 rounded-md border ${
                                  q.difficulty === "SENIOR"
                                    ? "bg-purple-50 text-purple-700 border-purple-200"
                                    : q.difficulty === "MID"
                                    ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                                    : "bg-blue-50 text-blue-700 border-blue-200"
                                }`}
                              >
                                {q.difficulty}
                              </span>
                            </div>

                            <h4
                              onClick={() => toggleCard(idx)}
                              className="text-base font-bold text-slate-900 cursor-pointer hover:text-indigo-600 transition-colors"
                            >
                              {q.question}
                            </h4>
                          </div>

                          {/* Bookmark Action */}
                          <div className="flex items-center gap-1">
                            <button
                              onClick={() => handleSaveQuestion(q, idx)}
                              disabled={q.bookmarked || isSaving}
                              title={q.bookmarked ? "Bookmarked to Study Bank" : "Bookmark to Study Bank"}
                              className={`p-2 rounded-xl text-xs font-medium transition-all flex items-center gap-1.5 ${
                                q.bookmarked
                                  ? "bg-amber-50 text-amber-700 border border-amber-200 cursor-default"
                                  : "bg-slate-50 hover:bg-indigo-50 text-slate-600 hover:text-indigo-600 border border-slate-200"
                              }`}
                            >
                              <span>{q.bookmarked ? "⭐" : "☆"}</span>
                              <span className="hidden sm:inline">
                                {q.bookmarked ? "Saved" : "Bookmark"}
                              </span>
                            </button>
                            <button
                              onClick={() => toggleCard(idx)}
                              className="p-2 rounded-xl text-slate-400 hover:text-slate-600 hover:bg-slate-50 transition-colors"
                            >
                              <span className="text-xs">{isExpanded ? "▲" : "▼"}</span>
                            </button>
                          </div>
                        </div>

                        {/* Collapsible Content */}
                        {isExpanded && (
                          <div className="mt-5 pt-4 border-t border-slate-100 space-y-4 text-xs">
                            {/* Key Evaluation Points */}
                            {q.expectedKeyPoints && q.expectedKeyPoints.length > 0 && (
                              <div className="bg-slate-50 rounded-xl p-3.5 border border-slate-100">
                                <p className="font-bold text-slate-800 mb-2 flex items-center gap-1.5">
                                  <span>🎯</span> Key Evaluation Criteria:
                                </p>
                                <ul className="list-disc pl-4 space-y-1 text-slate-700">
                                  {q.expectedKeyPoints.map((point, pIdx) => (
                                    <li key={pIdx}>{point}</li>
                                  ))}
                                </ul>
                              </div>
                            )}

                            {/* Sample Answer */}
                            {q.sampleAnswer && (
                              <div className="bg-indigo-50/50 rounded-xl p-3.5 border border-indigo-100">
                                <p className="font-bold text-indigo-950 mb-1.5 flex items-center gap-1.5">
                                  <span>💬</span> Structured Model Answer:
                                </p>
                                <p className="text-slate-700 leading-relaxed whitespace-pre-line font-mono text-[11px]">
                                  {q.sampleAnswer}
                                </p>
                              </div>
                            )}

                            {/* Detailed Explanation */}
                            {q.explanation && (
                              <div className="text-slate-600 leading-relaxed bg-slate-50 p-3 rounded-xl border border-slate-100">
                                <span className="font-bold text-slate-800">Concept Explanation: </span>
                                {q.explanation}
                              </div>
                            )}
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* ================= TAB 2: STUDY BANK & MASTERY ================= */}
      {activeTab === "studyBank" && (
        <div className="space-y-6">
          {/* Study Progress Stats Card */}
          {studyStats && (
            <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
              <div className="grid grid-cols-1 md:grid-cols-4 gap-6 items-center">
                <div className="border-b md:border-b-0 md:border-r border-slate-100 pb-4 md:pb-0 pr-0 md:pr-6">
                  <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
                    Total Bookmarked
                  </p>
                  <p className="text-3xl font-extrabold text-slate-900 mt-1">
                    {studyStats.totalSaved}
                  </p>
                  <p className="text-xs text-slate-500 mt-0.5">Questions in practice bank</p>
                </div>

                <div className="border-b md:border-b-0 md:border-r border-slate-100 pb-4 md:pb-0 pr-0 md:pr-6">
                  <p className="text-xs font-semibold text-emerald-600 uppercase tracking-wider">
                    Mastered
                  </p>
                  <p className="text-3xl font-extrabold text-emerald-600 mt-1">
                    {studyStats.masteredCount}
                  </p>
                  <p className="text-xs text-slate-500 mt-0.5">Confident in interviews</p>
                </div>

                <div className="border-b md:border-b-0 md:border-r border-slate-100 pb-4 md:pb-0 pr-0 md:pr-6">
                  <p className="text-xs font-semibold text-amber-600 uppercase tracking-wider">
                    Needs Practice
                  </p>
                  <p className="text-3xl font-extrabold text-amber-600 mt-1">
                    {studyStats.needsPracticeCount}
                  </p>
                  <p className="text-xs text-slate-500 mt-0.5">Review before upcoming round</p>
                </div>

                <div>
                  <div className="flex items-center justify-between text-xs font-semibold text-slate-700 mb-1.5">
                    <span>Mastery Progress</span>
                    <span className="text-indigo-600 font-bold">{studyStats.masteryPercentage}%</span>
                  </div>
                  <div className="w-full h-3 bg-slate-100 rounded-full overflow-hidden border border-slate-200">
                    <div
                      className="h-full bg-gradient-to-r from-indigo-500 to-emerald-500 rounded-full transition-all duration-500"
                      style={{ width: `${Math.min(100, studyStats.masteryPercentage)}%` }}
                    />
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Filters Bar */}
          <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm flex flex-wrap items-center justify-between gap-4">
            {/* Category Filter */}
            <div className="flex flex-wrap items-center gap-1.5">
              <button
                onClick={() => setBankFilterCategory("")}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all ${
                  bankFilterCategory === ""
                    ? "bg-slate-900 text-white"
                    : "bg-slate-100 text-slate-600 hover:bg-slate-200"
                }`}
              >
                All Topics
              </button>
              {CATEGORIES.map((cat) => (
                <button
                  key={cat.value}
                  onClick={() => setBankFilterCategory(cat.value)}
                  className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-all ${
                    bankFilterCategory === cat.value
                      ? "bg-indigo-600 text-white"
                      : "bg-slate-100 text-slate-600 hover:bg-slate-200"
                  }`}
                >
                  {cat.icon} {cat.label.split(" ")[0]}
                </button>
              ))}
            </div>

            {/* Status Filter */}
            <div className="flex items-center gap-1 bg-slate-100 p-1 rounded-lg">
              <button
                onClick={() => setBankFilterMastered("ALL")}
                className={`px-2.5 py-1 text-xs font-semibold rounded-md transition-all ${
                  bankFilterMastered === "ALL"
                    ? "bg-white text-slate-900 shadow-xs"
                    : "text-slate-600 hover:text-slate-900"
                }`}
              >
                All
              </button>
              <button
                onClick={() => setBankFilterMastered("PRACTICE")}
                className={`px-2.5 py-1 text-xs font-semibold rounded-md transition-all ${
                  bankFilterMastered === "PRACTICE"
                    ? "bg-white text-amber-700 shadow-xs"
                    : "text-slate-600 hover:text-slate-900"
                }`}
              >
                Needs Practice
              </button>
              <button
                onClick={() => setBankFilterMastered("MASTERED")}
                className={`px-2.5 py-1 text-xs font-semibold rounded-md transition-all ${
                  bankFilterMastered === "MASTERED"
                    ? "bg-white text-emerald-700 shadow-xs"
                    : "text-slate-600 hover:text-slate-900"
                }`}
              >
                Mastered
              </button>
            </div>
          </div>

          {/* Bank Content */}
          {loadingBank && (
            <div className="py-12 text-center text-slate-500 text-sm">
              Loading study bank questions...
            </div>
          )}

          {bankError && (
            <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-sm">
              ⚠️ {bankError}
            </div>
          )}

          {!loadingBank && savedQuestions.length === 0 && !bankError && (
            <div className="bg-white rounded-2xl border border-slate-200 border-dashed p-12 text-center text-slate-500">
              <div className="text-4xl mb-3">⭐</div>
              <h3 className="text-base font-bold text-slate-800 mb-1">
                No Questions in this Filter
              </h3>
              <p className="text-xs text-slate-500 max-w-md mx-auto">
                Generate questions in the <strong>Question Generator</strong> tab and bookmark the ones you wish to practice.
              </p>
            </div>
          )}

          {!loadingBank && savedQuestions.length > 0 && (
            <div className="space-y-4">
              {savedQuestions.map((q) => {
                const isEditingNotes = editingNotesId === q.id;

                return (
                  <div
                    key={q.id}
                    className={`bg-white rounded-2xl border transition-all p-5 shadow-xs ${
                      q.mastered ? "border-emerald-200 bg-emerald-50/20" : "border-slate-200"
                    }`}
                  >
                    <div className="flex flex-col md:flex-row md:items-start justify-between gap-4">
                      {/* Question Details */}
                      <div className="space-y-2 flex-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
                            {q.category}
                          </span>
                          <span
                            className={`text-xs font-semibold px-2 py-0.5 rounded-md border ${
                              q.difficulty === "SENIOR"
                                ? "bg-purple-50 text-purple-700 border-purple-200"
                                : q.difficulty === "MID"
                                ? "bg-emerald-50 text-emerald-700 border-emerald-200"
                                : "bg-blue-50 text-blue-700 border-blue-200"
                            }`}
                          >
                            {q.difficulty}
                          </span>
                          {q.mastered && (
                            <span className="text-xs font-semibold px-2 py-0.5 rounded-md bg-emerald-100 text-emerald-800">
                              ✓ Mastered
                            </span>
                          )}
                        </div>

                        <h4 className="text-base font-bold text-slate-900">{q.question}</h4>

                        {/* Model answer snippet */}
                        {q.sampleAnswer && (
                          <div className="bg-slate-50 rounded-xl p-3 border border-slate-100 text-xs">
                            <span className="font-bold text-slate-800 block mb-1">Model Answer:</span>
                            <p className="text-slate-600 line-clamp-3 font-mono text-[11px] whitespace-pre-line">
                              {q.sampleAnswer}
                            </p>
                          </div>
                        )}

                        {/* Candidate Personal Study Notes */}
                        {q.userNotes && !isEditingNotes && (
                          <div className="bg-amber-50/60 rounded-xl p-3 border border-amber-200/60 text-xs text-amber-900">
                            <span className="font-bold block mb-0.5">📝 Your Study Notes:</span>
                            <p className="text-amber-800">{q.userNotes}</p>
                          </div>
                        )}

                        {/* Edit Notes Box */}
                        {isEditingNotes && (
                          <div className="space-y-2 pt-2">
                            <textarea
                              rows={2}
                              value={noteText}
                              onChange={(e) => setNoteText(e.target.value)}
                              placeholder="Write your study notes, memory triggers, or key formulas..."
                              className="w-full text-xs rounded-xl border border-slate-300 p-2.5 text-slate-800 focus:outline-none focus:ring-2 focus:ring-indigo-500"
                            />
                            <div className="flex gap-2">
                              <button
                                onClick={() => handleSaveNotes(q.id)}
                                className="px-3 py-1 rounded-lg bg-indigo-600 text-white font-semibold text-xs"
                              >
                                Save Notes
                              </button>
                              <button
                                onClick={() => setEditingNotesId(null)}
                                className="px-3 py-1 rounded-lg bg-slate-100 text-slate-600 text-xs"
                              >
                                Cancel
                              </button>
                            </div>
                          </div>
                        )}
                      </div>

                      {/* Action Buttons */}
                      <div className="flex md:flex-col items-center md:items-end gap-2 shrink-0">
                        <button
                          onClick={() => handleToggleMastery(q)}
                          className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all border ${
                            q.mastered
                              ? "bg-emerald-600 text-white border-emerald-600"
                              : "bg-white text-slate-700 border-slate-300 hover:bg-emerald-50 hover:text-emerald-700"
                          }`}
                        >
                          {q.mastered ? "✓ Mastered" : "Mark Mastered"}
                        </button>

                        {!isEditingNotes && (
                          <button
                            onClick={() => {
                              setEditingNotesId(q.id);
                              setNoteText(q.userNotes || "");
                            }}
                            className="px-3 py-1.5 rounded-xl text-xs font-semibold bg-slate-50 text-slate-600 border border-slate-200 hover:bg-slate-100 transition-all"
                          >
                            📝 {q.userNotes ? "Edit Notes" : "Add Notes"}
                          </button>
                        )}

                        <button
                          onClick={() => handleDeleteSaved(q.id)}
                          className="px-2.5 py-1.5 rounded-xl text-xs text-rose-600 hover:bg-rose-50 border border-transparent hover:border-rose-200 transition-all"
                        >
                          🗑️ Remove
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
