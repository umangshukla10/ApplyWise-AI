import api from "./axios";

/**
 * Feature E: Interview Management API
 */

// Retrieve all interviews with optional filters (e.g. { upcoming: true }, { status: 'SCHEDULED' })
export const getInterviews = (params) => api.get("/api/interviews", { params });

// Retrieve single interview by ID
export const getInterviewById = (id) => api.get(`/api/interviews/${id}`);

// Schedule a new interview round
export const createInterview = (data) => api.post("/api/interviews", data);

// Update complete interview details
export const updateInterview = (id, data) => api.put(`/api/interviews/${id}`, data);

// Fast status and feedback update
export const updateInterviewStatus = (id, data) => api.patch(`/api/interviews/${id}/status`, data);

// Delete interview
export const deleteInterview = (id) => api.delete(`/api/interviews/${id}`);
