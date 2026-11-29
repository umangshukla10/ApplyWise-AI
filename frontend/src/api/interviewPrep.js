import api from "./axios";

/**
 * Feature D: AI Interview Preparation API
 */

// Generate interview questions (AI-powered or curated fallback)
export const generateQuestions = (data) =>
  api.post("/api/interview-prep/generate", data);

// Bookmark / save a question to candidate study bank
export const saveQuestion = (data) =>
  api.post("/api/interview-prep/questions", data);

// Retrieve saved questions with optional filters (category, bookmarked, mastered)
export const getSavedQuestions = (params) =>
  api.get("/api/interview-prep/questions", { params });

// Update mastery status or user notes on a saved question
export const updateSavedQuestion = (id, data) =>
  api.patch(`/api/interview-prep/questions/${id}`, data);

// Remove question from study bank
export const deleteSavedQuestion = (id) =>
  api.delete(`/api/interview-prep/questions/${id}`);

// Get study progress statistics
export const getStudyStats = () =>
  api.get("/api/interview-prep/stats");
