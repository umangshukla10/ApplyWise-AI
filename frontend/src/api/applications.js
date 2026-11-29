import api from "./axios";

export const getApplications = (params = {}) => api.get("/api/applications", { params });

export const getApplicationById = (id) => api.get(`/api/applications/${id}`);

export const createApplication = (data) => api.post("/api/applications", data);

export const updateApplication = (id, data) => api.put(`/api/applications/${id}`, data);

export const updateApplicationStatus = (id, status) =>
  api.patch(`/api/applications/${id}/status`, { status });

export const deleteApplication = (id) => api.delete(`/api/applications/${id}`);

// Backward compatibility aliases
export const createApplications = createApplication;
export const updateApplications = updateApplication;
export const deleteApplications = deleteApplication;
