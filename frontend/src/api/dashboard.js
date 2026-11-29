import api from "./axios";

/**
 * Feature F: Advanced Analytics Dashboard API
 */
export const getDashboardStats = () => api.get("/api/dashboard/stats");
