import { useState, useEffect, useCallback } from "react";
import { useSearchParams, Link } from "react-router-dom";
import { getResumeTips, matchResume } from "../api/ai";
import { getActiveResume, getResumes } from "../api/resumes";
import { getApplications } from "../api/applications";

export default function AiAdvisorPage() {
  const [searchParams] = useSearchParams();
  const initialAppId = searchParams.get("applicationId") || searchParams.get("appId");

  // Tab State: 'matcher' | 'tips'
  const [activeTab, setActiveTab] = useState("matcher");

  // Shared Data
  const [activeResume, setActiveResume] = useState(null);
  const [savedApplications, setSavedApplications] = useState([]);
  const [loadingInitial, setLoadingInitial] = useState(true);

  // Matcher State
  const [selectedAppId, setSelectedAppId] = useState(initialAppId || "");
  const [customJobDescription, setCustomJobDescription] = useState("");
  const [inputMode, setInputMode] = useState(initialAppId ? "saved" : "saved");
  const [matcherLoading, setMatcherLoading] = useState(false);
  const [matcherError, setMatcherError] = useState("");
  const [matchResult, setMatchResult] = useState(null);

  // Tips State
  const [tipsJobDescription, setTipsJobDescription] = useState("");
  const [tipsLoading, setTipsLoading] = useState(false);
  const [tipsError, setTipsError] = useState("");
  const [tipsResult, setTipsResult] = useState("");

  const loadInitialData = useCallback(async () => {
    setLoadingInitial(true);
    try {
      const [resumeRes, appsRes] = await Promise.allSettled([
        getActiveResume(),
        getApplications(),
      ]);

      if (resumeRes.status === "fulfilled") {
        const resumeData = resumeRes.value.data?.data || resumeRes.value.data;
        setActiveResume(resumeData);
      } else {
        setActiveResume(null);
      }

      if (appsRes.status === "fulfilled") {
        const appsData = appsRes.value.data?.data || appsRes.value.data;
        const appList = Array.isArray(appsData)
          ? appsData
          : appsData?.content || [];
        setSavedApplications(appList);

        if (initialAppId && !selectedAppId) {
          setSelectedAppId(initialAppId);
        }
      }
    } catch (err) {
      console.error("Error loading advisor prerequisites:", err);
    } finally {
      setLoadingInitial(false);
    }
  }, [initialAppId, selectedAppId]);

  useEffect(() => {
    loadInitialData();
  }, [loadInitialData]);

  // When saved application selection changes in Matcher
  const handleSelectApplication = (e) => {
    const appId = e.target.value;
    setSelectedAppId(appId);
  };

  const handleRunMatch = async (e) => {
    e.preventDefault();
    setMatcherLoading(true);
    setMatcherError("");
    setMatchResult(null);

    const payload = {};
    if (inputMode === "saved") {
      if (!selectedAppId) {
        setMatcherError("Please select a saved job application to match.");
        setMatcherLoading(false);
        return;
      }
      payload.applicationId = Number(selectedAppId);
    } else {
      if (!customJobDescription.trim()) {
        setMatcherError("Please enter a job description to analyze.");
        setMatcherLoading(false);
        return;
      }
      payload.jobDescription = customJobDescription.trim();
    }

    try {
      const response = await matchResume(payload);
      const data = response.data?.data || response.data;
      setMatchResult(data);
    } catch (err) {
      console.error("Match analysis failed:", err);
      setMatcherError(
        err.response?.data?.message ||
          "Failed to complete match analysis. Please ensure an active resume is uploaded."
      );
    } finally {
      setMatcherLoading(false);
    }
  };

  const handleGetTips = async (e) => {
    e.preventDefault();
    if (!tipsJobDescription.trim()) return;

    setTipsLoading(true);
    setTipsResult("");
    setTipsError("");

    try {
      const response = await getResumeTips(tipsJobDescription);
      setTipsResult(response.data?.tips || "");
    } catch (err) {
      console.error("Tips request failed:", err);
      setTipsError(
        err.response?.data?.message ||
          "Failed to get AI tips. Please verify your job description and try again."
      );
    } finally {
      setTipsLoading(false);
    }
  };

  const getScoreColor = (score) => {
    if (score >= 80) return "text-green-600 bg-green-50 border-green-200";
    if (score >= 60) return "text-blue-600 bg-blue-50 border-blue-200";
    if (score >= 40) return "text-amber-600 bg-amber-50 border-amber-200";
    return "text-red-600 bg-red-50 border-red-200";
  };

  const getScoreLabel = (score) => {
    if (score >= 80) return "Strong Match";
    if (score >= 60) return "Good Match";
    if (score >= 40) return "Moderate Match";
    return "Developing Match";
  };

  return (
    <div className="min-h-screen bg-gray-50 py-8 px-4 sm:px-6 lg:px-8">
      <div className="max-w-5xl mx-auto space-y-6">
        {/* Header */}
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">
              AI Career Advisor
            </h1>
            <p className="mt-1 text-sm text-gray-600">
              Dual-engine resume matching and tailored AI application guidance.
            </p>
          </div>
          <span className="inline-flex items-center px-3 py-1 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-800 border border-indigo-200 self-start sm:self-auto">
            ApplyWise AI • Feature C
          </span>
        </div>

        {/* Navigation Tabs */}
        <div className="flex border-b border-gray-200 space-x-8">
          <button
            onClick={() => setActiveTab("matcher")}
            className={`pb-4 px-1 text-sm font-semibold border-b-2 transition ${
              activeTab === "matcher"
                ? "border-blue-600 text-blue-600"
                : "border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300"
            }`}
          >
            AI Resume Matcher (Feature C)
          </button>
          <button
            onClick={() => setActiveTab("tips")}
            className={`pb-4 px-1 text-sm font-semibold border-b-2 transition ${
              activeTab === "tips"
                ? "border-blue-600 text-blue-600"
                : "border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300"
            }`}
          >
            Quick Resume Tips
          </button>
        </div>

        {/* TAB 1: AI RESUME MATCHER */}
        {activeTab === "matcher" && (
          <div className="space-y-6">
            {/* Active Resume Status Card */}
            <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-lg bg-blue-100 text-blue-600 flex items-center justify-center font-bold text-sm">
                  PDF
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-bold text-gray-900">
                      {activeResume ? activeResume.fileName : "No Active Resume"}
                    </span>
                    {activeResume && (
                      <span className="px-2 py-0.5 rounded text-xs font-semibold bg-green-100 text-green-800 border border-green-200">
                        v{activeResume.version} Active
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-gray-500 mt-0.5">
                    {activeResume
                      ? `${activeResume.wordCount || 0} words extracted • Used automatically for matching`
                      : "Upload or activate a resume to run AI matching against jobs"}
                  </p>
                </div>
              </div>

              <Link
                to="/resumes"
                className="text-xs font-semibold text-blue-600 hover:text-blue-800 border border-blue-200 rounded-lg px-3 py-2 bg-blue-50/50 hover:bg-blue-100/50 transition self-start sm:self-auto"
              >
                {activeResume ? "Manage Resumes →" : "Upload Resume →"}
              </Link>
            </div>

            {/* Matcher Input Card */}
            <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
              <h2 className="text-lg font-bold text-gray-900 mb-2">
                Match Active Resume against Target Position
              </h2>
              <p className="text-sm text-gray-500 mb-4">
                Compare your active resume against a target job using transparent
                Java skill matching combined with Gemini AI semantic evaluation.
              </p>

              {matcherError && (
                <div className="mb-4 p-4 rounded-lg bg-red-50 border border-red-200 text-red-800 text-sm flex items-center justify-between">
                  <span>{matcherError}</span>
                  <button
                    onClick={() => setMatcherError("")}
                    className="text-red-600 font-bold ml-2"
                  >
                    ×
                  </button>
                </div>
              )}

              <form onSubmit={handleRunMatch} className="space-y-4">
                {/* Input Mode Selector */}
                <div className="flex gap-4 p-1 bg-gray-100 rounded-lg w-fit">
                  <button
                    type="button"
                    onClick={() => setInputMode("saved")}
                    className={`px-4 py-1.5 text-xs font-semibold rounded-md transition ${
                      inputMode === "saved"
                        ? "bg-white text-gray-900 shadow-sm"
                        : "text-gray-600 hover:text-gray-900"
                    }`}
                  >
                    Select Saved Application
                  </button>
                  <button
                    type="button"
                    onClick={() => setInputMode("custom")}
                    className={`px-4 py-1.5 text-xs font-semibold rounded-md transition ${
                      inputMode === "custom"
                        ? "bg-white text-gray-900 shadow-sm"
                        : "text-gray-600 hover:text-gray-900"
                    }`}
                  >
                    Paste Custom Job Description
                  </button>
                </div>

                {inputMode === "saved" ? (
                  <div>
                    <label className="block text-xs font-semibold text-gray-700 uppercase tracking-wider mb-2">
                      Target Job Application
                    </label>
                    {savedApplications.length === 0 ? (
                      <div className="text-sm text-gray-500 bg-gray-50 border border-gray-200 rounded-lg p-4">
                        You have no saved job applications yet.{" "}
                        <Link
                          to="/applications"
                          className="text-blue-600 font-semibold hover:underline"
                        >
                          Add an application
                        </Link>{" "}
                        or switch to "Paste Custom Job Description" above.
                      </div>
                    ) : (
                      <select
                        value={selectedAppId}
                        onChange={handleSelectApplication}
                        className="w-full text-sm border border-gray-300 rounded-lg p-2.5 bg-white text-gray-800 focus:outline-none focus:ring-2 focus:ring-blue-500"
                      >
                        <option value="">-- Choose an Application --</option>
                        {savedApplications.map((app) => (
                          <option key={app.id} value={app.id}>
                            {app.companyName || app.company} —{" "}
                            {app.jobRole || app.role} ({app.status})
                          </option>
                        ))}
                      </select>
                    )}
                  </div>
                ) : (
                  <div>
                    <label className="block text-xs font-semibold text-gray-700 uppercase tracking-wider mb-2">
                      Job Description
                    </label>
                    <textarea
                      value={customJobDescription}
                      onChange={(e) => setCustomJobDescription(e.target.value)}
                      placeholder="Paste the full job description, requirements, and tech stack here..."
                      rows={6}
                      className="w-full text-sm border border-gray-300 rounded-lg p-3 text-gray-800 focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none font-sans"
                    />
                  </div>
                )}

                <div className="pt-2 flex justify-end">
                  <button
                    type="submit"
                    disabled={matcherLoading || (!activeResume && !customJobDescription)}
                    className="px-6 py-2.5 rounded-lg text-sm font-semibold bg-blue-600 hover:bg-blue-700 text-white shadow-sm transition flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    {matcherLoading ? (
                      <>
                        <svg
                          className="animate-spin -ml-1 mr-2 h-4 w-4 text-white"
                          fill="none"
                          viewBox="0 0 24 24"
                        >
                          <circle
                            className="opacity-25"
                            cx="12"
                            cy="12"
                            r="10"
                            stroke="currentColor"
                            strokeWidth="4"
                          />
                          <path
                            className="opacity-75"
                            fill="currentColor"
                            d="M4 12a8 8 0 018-8v8z"
                          />
                        </svg>
                        Analyzing Match...
                      </>
                    ) : (
                      "Run Match Analysis"
                    )}
                  </button>
                </div>
              </form>
            </div>

            {/* Match Results Display */}
            {matchResult && (
              <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 space-y-6 animate-fadeIn">
                {/* Result Header & Overall Score */}
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-6 pb-6 border-b border-gray-200">
                  <div>
                    <div className="flex items-center gap-2 text-xs font-semibold text-gray-500 uppercase tracking-wider">
                      <span>Analysis for:</span>
                      <span className="text-gray-900 font-bold">
                        {matchResult.companyName} • {matchResult.jobRole}
                      </span>
                    </div>
                    <h3 className="text-xl font-extrabold text-gray-900 mt-1">
                      Match Result: {getScoreLabel(matchResult.matchPercentage)}
                    </h3>
                    <p className="text-xs text-gray-500 mt-1">
                      Resume: {matchResult.resumeTitle} •{" "}
                      {matchResult.aiAssisted
                        ? "Dual Engine (Gemini AI + Java Algorithmic)"
                        : "Deterministic Java Algorithmic Engine"}
                    </p>
                  </div>

                  {/* Score Indicator */}
                  <div
                    className={`flex items-center gap-4 px-6 py-4 rounded-xl border ${getScoreColor(
                      matchResult.matchPercentage
                    )}`}
                  >
                    <div className="text-center">
                      <span className="text-4xl font-black tracking-tight">
                        {matchResult.matchPercentage}%
                      </span>
                      <span className="block text-xs font-semibold uppercase mt-0.5">
                        Composite Match
                      </span>
                    </div>
                  </div>
                </div>

                {/* Score Breakdown Pills */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div className="bg-gray-50 rounded-lg p-3 border border-gray-200">
                    <span className="text-xs text-gray-500 font-medium">
                      Java Algorithmic Keyword Overlap
                    </span>
                    <div className="flex items-center justify-between mt-1">
                      <span className="text-lg font-bold text-gray-800">
                        {matchResult.algorithmicScore}%
                      </span>
                      <span className="text-xs text-gray-500">40% weight</span>
                    </div>
                  </div>

                  <div className="bg-gray-50 rounded-lg p-3 border border-gray-200">
                    <span className="text-xs text-gray-500 font-medium">
                      Gemini Semantic Context & Experience
                    </span>
                    <div className="flex items-center justify-between mt-1">
                      <span className="text-lg font-bold text-gray-800">
                        {matchResult.semanticScore}%
                      </span>
                      <span className="text-xs text-gray-500">60% weight</span>
                    </div>
                  </div>
                </div>

                {/* Skills Grid: Matched & Missing */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  {/* Matched Skills */}
                  <div className="rounded-xl border border-green-200 bg-green-50/30 p-5">
                    <h4 className="text-sm font-bold text-green-900 flex items-center gap-1.5 mb-3">
                      <span className="w-5 h-5 rounded-full bg-green-200 text-green-800 flex items-center justify-center text-xs">
                        ✓
                      </span>
                      Matched Skills ({matchResult.matchedSkills?.length || 0})
                    </h4>
                    {matchResult.matchedSkills?.length > 0 ? (
                      <div className="flex flex-wrap gap-2">
                        {matchResult.matchedSkills.map((skill, idx) => (
                          <span
                            key={idx}
                            className="inline-flex items-center px-2.5 py-1 rounded-md text-xs font-semibold bg-green-100 text-green-800 border border-green-200"
                          >
                            ✓ {skill}
                          </span>
                        ))}
                      </div>
                    ) : (
                      <p className="text-xs text-gray-500 italic">
                        No direct keyword overlap detected.
                      </p>
                    )}
                  </div>

                  {/* Missing Skills */}
                  <div className="rounded-xl border border-amber-200 bg-amber-50/30 p-5">
                    <h4 className="text-sm font-bold text-amber-900 flex items-center gap-1.5 mb-3">
                      <span className="w-5 h-5 rounded-full bg-amber-200 text-amber-800 flex items-center justify-center text-xs">
                        !
                      </span>
                      Missing Skills ({matchResult.missingSkills?.length || 0})
                    </h4>
                    {matchResult.missingSkills?.length > 0 ? (
                      <div className="flex flex-wrap gap-2">
                        {matchResult.missingSkills.map((skill, idx) => (
                          <span
                            key={idx}
                            className="inline-flex items-center px-2.5 py-1 rounded-md text-xs font-semibold bg-amber-100 text-amber-800 border border-amber-200"
                          >
                            ! {skill}
                          </span>
                        ))}
                      </div>
                    ) : (
                      <p className="text-xs text-green-700 font-medium">
                        Excellent! No critical skill gaps identified.
                      </p>
                    )}
                  </div>
                </div>

                {/* Relevant Experience Evaluation */}
                {matchResult.relevantExperience && (
                  <div className="bg-gray-50 rounded-xl p-5 border border-gray-200">
                    <h4 className="text-sm font-bold text-gray-900 mb-2">
                      Experience Relevance Analysis
                    </h4>
                    <p className="text-sm text-gray-700 leading-relaxed">
                      {matchResult.relevantExperience}
                    </p>
                  </div>
                )}

                {/* Improvement Suggestions */}
                {matchResult.improvementSuggestions?.length > 0 && (
                  <div>
                    <h4 className="text-sm font-bold text-gray-900 mb-3">
                      Actionable Resume Optimization Tips
                    </h4>
                    <div className="space-y-2.5">
                      {matchResult.improvementSuggestions.map((tip, idx) => (
                        <div
                          key={idx}
                          className="flex items-start gap-3 p-3 rounded-lg bg-blue-50/50 border border-blue-100 text-sm text-gray-800"
                        >
                          <span className="min-w-6 h-6 rounded-full bg-blue-200 text-blue-800 font-bold text-xs flex items-center justify-center mt-0.5">
                            {idx + 1}
                          </span>
                          <span className="leading-relaxed">{tip}</span>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                {/* Disclaimer */}
                <div className="pt-4 border-t border-gray-200">
                  <p className="text-xs text-gray-400 italic text-center">
                    {matchResult.disclaimer}
                  </p>
                </div>
              </div>
            )}
          </div>
        )}

        {/* TAB 2: QUICK RESUME TIPS */}
        {activeTab === "tips" && (
          <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6 space-y-6">
            <div>
              <h2 className="text-lg font-bold text-gray-900">
                Quick Resume Tailoring Tips
              </h2>
              <p className="text-sm text-gray-500 mt-1">
                Paste any job description to generate 5 targeted bullet points on
                how to optimize your resume for the role.
              </p>
            </div>

            {tipsError && (
              <div className="p-4 rounded-lg bg-red-50 border border-red-200 text-red-700 text-sm">
                {tipsError}
              </div>
            )}

            <form onSubmit={handleGetTips} className="space-y-4">
              <textarea
                value={tipsJobDescription}
                onChange={(e) => setTipsJobDescription(e.target.value)}
                placeholder="Paste the job description here..."
                rows={8}
                className="w-full text-sm border border-gray-300 rounded-lg p-3 text-gray-800 focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none font-sans"
              />

              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={!tipsJobDescription.trim() || tipsLoading}
                  className="px-6 py-2.5 bg-blue-600 text-white text-sm font-semibold rounded-lg hover:bg-blue-700 transition disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2"
                >
                  {tipsLoading ? "Generating Tips..." : "Get Tailored Tips"}
                </button>
              </div>
            </form>

            {tipsResult && (
              <div className="mt-6 pt-6 border-t border-gray-200 space-y-3">
                <h3 className="text-base font-bold text-gray-900">
                  Recommended Tailoring Strategies:
                </h3>
                <div className="space-y-3">
                  {tipsResult
                    .split("\n")
                    .filter(
                      (line) => line.trim() !== "" && /^\d+\./.test(line.trim())
                    )
                    .map((line, index) => (
                      <div
                        key={index}
                        className="flex gap-3 items-start p-3 rounded-lg bg-gray-50 border border-gray-200"
                      >
                        <span className="min-w-6 h-6 rounded-full bg-blue-100 text-blue-700 text-xs font-bold flex items-center justify-center mt-0.5">
                          {index + 1}
                        </span>
                        <p className="text-sm text-gray-700 leading-relaxed">
                          {line.replace(/^\d+\.\s\*?\*?/, "").replace(/\*\*/g, "")}
                        </p>
                      </div>
                    ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
