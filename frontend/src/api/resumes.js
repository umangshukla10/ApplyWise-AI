import api from "./axios";

/**
 * Upload a PDF resume file with optional auto-activation.
 * @param {File} file - PDF file object
 * @param {boolean} setActive - Whether to set this version as active
 */
export const uploadResume = (file, setActive = true) => {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("setActive", setActive);

  return api.post("/api/resumes/upload", formData, {
    headers: {
      "Content-Type": "multipart/form-data",
    },
  });
};

/**
 * Get all resume versions for the authenticated user (sorted newest first).
 */
export const getResumes = () => api.get("/api/resumes");

/**
 * Get the currently active resume for the authenticated user.
 */
export const getActiveResume = () => api.get("/api/resumes/active");

/**
 * Get full details of a specific resume, including complete extracted text.
 * @param {number|string} id
 */
export const getResumeById = (id) => api.get(`/api/resumes/${id}`);

/**
 * Set a specific resume version as active.
 * @param {number|string} id
 */
export const activateResume = (id) => api.patch(`/api/resumes/${id}/activate`);

/**
 * Delete a resume version and remove its file from server storage.
 * @param {number|string} id
 */
export const deleteResume = (id) => api.delete(`/api/resumes/${id}`);

/**
 * Download the original PDF file as a blob.
 * @param {number|string} id
 */
export const downloadResume = (id) =>
  api.get(`/api/resumes/${id}/download`, { responseType: "blob" });
