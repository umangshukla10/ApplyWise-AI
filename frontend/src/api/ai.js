import api from "./axios";

/**
 * Generate quick resume tips from raw job description text.
 * @param {string} jobDescription
 */
export const getResumeTips = (jobDescription) =>
  api.post("/api/ai/resume-tips", { jobDescription });

/**
 * Feature C: Dual-engine AI Resume Matcher.
 * Matches candidate resume against job description or saved application.
 * @param {Object} data - { applicationId, resumeId, jobDescription, resumeText }
 */
export const matchResume = (data) => api.post("/api/ai/match", data);