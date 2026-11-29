import { useEffect, useState, useCallback, useRef } from "react";
import {
  getResumes,
  uploadResume,
  activateResume,
  deleteResume,
  downloadResume,
  getResumeById,
} from "../api/resumes";

export default function ResumesPage() {
  const [resumes, setResumes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");

  // Upload Form State
  const [selectedFile, setSelectedFile] = useState(null);
  const [setActiveOnUpload, setSetActiveOnUpload] = useState(true);
  const [isDragging, setIsDragging] = useState(false);
  const fileInputRef = useRef(null);

  // View Extracted Text Modal State
  const [viewingResume, setViewingResume] = useState(null);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [copied, setCopied] = useState(false);
  const [textSearch, setTextSearch] = useState("");

  // Delete Confirmation Modal State
  const [deletingResume, setDeletingResume] = useState(null);
  const [deleteLoading, setDeleteLoading] = useState(false);

  const fetchResumes = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const response = await getResumes();
      // Handle ApiResponse envelope or raw array
      const data = response.data?.data || response.data || [];
      setResumes(Array.isArray(data) ? data : []);
    } catch (err) {
      console.error("Failed to fetch resumes:", err);
      setError(
        err.response?.data?.message || "Failed to load resumes. Please try again."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchResumes();
  }, [fetchResumes]);

  const showNotification = (msg) => {
    setSuccessMessage(msg);
    setTimeout(() => setSuccessMessage(""), 4000);
  };

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    validateAndSetFile(file);
  };

  const validateAndSetFile = (file) => {
    if (!file) return;
    setError("");

    if (!file.name.toLowerCase().endsWith(".pdf")) {
      setError("Please select a PDF file (.pdf).");
      return;
    }

    if (file.size > 10 * 1024 * 1024) {
      setError("File size exceeds 10 MB. Please select a smaller PDF.");
      return;
    }

    setSelectedFile(file);
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    setIsDragging(true);
  };

  const handleDragLeave = () => {
    setIsDragging(false);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setIsDragging(false);
    const file = e.dataTransfer.files?.[0];
    validateAndSetFile(file);
  };

  const handleUploadSubmit = async (e) => {
    e.preventDefault();
    if (!selectedFile) {
      setError("Please select a PDF file first.");
      return;
    }

    setUploading(true);
    setError("");
    try {
      const response = await uploadResume(selectedFile, setActiveOnUpload);
      const uploaded = response.data?.data || response.data;
      showNotification(
        `Resume "${uploaded.fileName || selectedFile.name}" uploaded successfully!`
      );
      setSelectedFile(null);
      if (fileInputRef.current) {
        fileInputRef.current.value = "";
      }
      await fetchResumes();
    } catch (err) {
      console.error("Failed to upload resume:", err);
      setError(
        err.response?.data?.message ||
          "Upload failed. Ensure the file is a valid, unencrypted PDF under 10 MB."
      );
    } finally {
      setUploading(false);
    }
  };

  const handleActivate = async (resume) => {
    if (resume.active) return;
    setError("");
    try {
      await activateResume(resume.id);
      showNotification(`Version ${resume.version} is now your active resume.`);
      await fetchResumes();
    } catch (err) {
      console.error("Failed to activate resume:", err);
      setError(err.response?.data?.message || "Failed to activate resume.");
    }
  };

  const handleOpenViewModal = async (resume) => {
    setViewingResume(resume);
    setTextSearch("");
    setCopied(false);

    // If extractedText isn't in list view, fetch full details
    if (!resume.extractedText) {
      setLoadingDetails(true);
      try {
        const response = await getResumeById(resume.id);
        const full = response.data?.data || response.data;
        setViewingResume(full);
      } catch (err) {
        console.error("Failed to fetch resume details:", err);
      } finally {
        setLoadingDetails(false);
      }
    }
  };

  const handleDownload = async (resume) => {
    try {
      const response = await downloadResume(resume.id);
      const blob = new Blob([response.data], { type: "application/pdf" });
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.setAttribute("download", resume.fileName || `resume_v${resume.version}.pdf`);
      document.body.appendChild(link);
      link.click();
      link.parentNode.removeChild(link);
      window.URL.revokeObjectURL(url);
    } catch (err) {
      console.error("Failed to download resume:", err);
      setError("Failed to download PDF resume file.");
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deletingResume) return;
    setDeleteLoading(true);
    try {
      await deleteResume(deletingResume.id);
      showNotification(`Resume version ${deletingResume.version} deleted.`);
      setDeletingResume(null);
      await fetchResumes();
    } catch (err) {
      console.error("Failed to delete resume:", err);
      setError(err.response?.data?.message || "Failed to delete resume.");
    } finally {
      setDeleteLoading(false);
    }
  };

  const handleCopyText = () => {
    if (!viewingResume?.extractedText) return;
    navigator.clipboard.writeText(viewingResume.extractedText);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const activeResume = resumes.find((r) => r.active);

  return (
    <div className="min-h-screen bg-gray-50 py-8 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-8">
        {/* Header */}
        <div>
          <div className="flex items-center justify-between">
            <div>
              <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">
                Resume Management
              </h1>
              <p className="mt-1 text-sm text-gray-600">
                Upload, manage versions, and preview extracted text from your PDF
                resumes.
              </p>
            </div>
            <span className="inline-flex items-center px-3 py-1 rounded-full text-xs font-medium bg-blue-100 text-blue-800 border border-blue-200">
              ApplyWise AI • Feature B
            </span>
          </div>
        </div>

        {/* Success Alert */}
        {successMessage && (
          <div className="p-4 rounded-lg bg-green-50 border border-green-200 text-green-800 flex items-center justify-between animate-fadeIn">
            <div className="flex items-center gap-2">
              <svg
                className="w-5 h-5 text-green-600"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth="2"
                  d="M5 13l4 4L19 7"
                />
              </svg>
              <span className="text-sm font-medium">{successMessage}</span>
            </div>
            <button
              onClick={() => setSuccessMessage("")}
              className="text-green-600 hover:text-green-800 text-sm font-semibold"
            >
              ×
            </button>
          </div>
        )}

        {/* Error Alert */}
        {error && (
          <div className="p-4 rounded-lg bg-red-50 border border-red-200 text-red-800 flex items-center justify-between">
            <div className="flex items-center gap-2">
              <svg
                className="w-5 h-5 text-red-600"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth="2"
                  d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
                />
              </svg>
              <span className="text-sm font-medium">{error}</span>
            </div>
            <button
              onClick={() => setError("")}
              className="text-red-600 hover:text-red-800 text-sm font-semibold"
            >
              ×
            </button>
          </div>
        )}

        {/* Upload Card */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 p-6">
          <h2 className="text-lg font-bold text-gray-900 mb-2">
            Upload New Resume Version
          </h2>
          <p className="text-sm text-gray-500 mb-4">
            Upload a PDF resume. Apache PDFBox automatically extracts the text
            for AI skill matching.
          </p>

          <form onSubmit={handleUploadSubmit} className="space-y-4">
            <div
              onDragOver={handleDragOver}
              onDragLeave={handleDragLeave}
              onDrop={handleDrop}
              onClick={() => fileInputRef.current?.click()}
              className={`border-2 border-dashed rounded-xl p-8 text-center cursor-pointer transition ${
                isDragging
                  ? "border-blue-500 bg-blue-50"
                  : selectedFile
                  ? "border-green-400 bg-green-50/50"
                  : "border-gray-300 hover:border-blue-400 bg-gray-50/50"
              }`}
            >
              <input
                ref={fileInputRef}
                type="file"
                accept=".pdf,application/pdf"
                onChange={handleFileChange}
                className="hidden"
              />

              <div className="flex flex-col items-center justify-center space-y-2">
                <div className="w-12 h-12 rounded-full bg-blue-100 text-blue-600 flex items-center justify-center">
                  <svg
                    className="w-6 h-6"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2"
                      d="M7 16a4 4 0 01-.88-7.903A5 5 0 1115.9 6L16 6a5 5 0 011 9.9M15 13l-3-3m0 0l-3 3m3-3v12"
                    />
                  </svg>
                </div>

                {selectedFile ? (
                  <div>
                    <p className="text-sm font-semibold text-gray-900">
                      {selectedFile.name}
                    </p>
                    <p className="text-xs text-gray-500 mt-1">
                      {(selectedFile.size / 1024).toFixed(1)} KB • Click to change
                    </p>
                  </div>
                ) : (
                  <div>
                    <p className="text-sm font-medium text-gray-700">
                      <span className="text-blue-600 font-semibold hover:underline">
                        Click to upload
                      </span>{" "}
                      or drag and drop your PDF resume here
                    </p>
                    <p className="text-xs text-gray-500 mt-1">
                      PDF up to 10 MB • Standard formatting recommended
                    </p>
                  </div>
                )}
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4 pt-2">
              <label className="flex items-center gap-2 text-sm text-gray-700 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={setActiveOnUpload}
                  onChange={(e) => setSetActiveOnUpload(e.target.checked)}
                  className="rounded border-gray-300 text-blue-600 focus:ring-blue-500 w-4 h-4"
                />
                <span>Set as active resume immediately</span>
              </label>

              <button
                type="submit"
                disabled={!selectedFile || uploading}
                className={`px-5 py-2.5 rounded-lg text-sm font-semibold shadow-sm transition flex items-center gap-2 ${
                  !selectedFile || uploading
                    ? "bg-gray-200 text-gray-400 cursor-not-allowed"
                    : "bg-blue-600 hover:bg-blue-700 text-white"
                }`}
              >
                {uploading ? (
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
                    Uploading & Parsing...
                  </>
                ) : (
                  "Upload & Process Resume"
                )}
              </button>
            </div>
          </form>
        </div>

        {/* Active Resume Summary Banner */}
        {activeResume ? (
          <div className="bg-gradient-to-r from-blue-50 via-indigo-50 to-purple-50 rounded-xl border border-blue-200 p-6 shadow-sm">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-green-100 text-green-800 border border-green-200 flex items-center gap-1">
                    <span className="w-1.5 h-1.5 rounded-full bg-green-500"></span>
                    Active Resume
                  </span>
                  <span className="px-2 py-0.5 rounded text-xs font-medium bg-blue-100 text-blue-700">
                    Version {activeResume.version}
                  </span>
                </div>
                <h3 className="text-xl font-bold text-gray-900 mt-2">
                  {activeResume.fileName}
                </h3>
                <div className="flex flex-wrap items-center gap-4 text-xs text-gray-600 mt-2">
                  <span>Size: {activeResume.formattedFileSize}</span>
                  <span>•</span>
                  <span>
                    Word Count: {activeResume.wordCount?.toLocaleString() || 0} words
                  </span>
                  <span>•</span>
                  <span>
                    Uploaded:{" "}
                    {new Date(activeResume.createdAt).toLocaleDateString(undefined, {
                      year: "numeric",
                      month: "short",
                      day: "numeric",
                    })}
                  </span>
                </div>
              </div>

              <div className="flex items-center gap-3">
                <button
                  onClick={() => handleOpenViewModal(activeResume)}
                  className="px-4 py-2 text-sm font-medium bg-white text-blue-700 border border-blue-200 rounded-lg hover:bg-blue-50 transition shadow-sm"
                >
                  View Extracted Text
                </button>
                <button
                  onClick={() => handleDownload(activeResume)}
                  className="px-4 py-2 text-sm font-medium bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition shadow-sm flex items-center gap-1.5"
                >
                  <svg
                    className="w-4 h-4"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2"
                      d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4"
                    />
                  </svg>
                  Download PDF
                </button>
              </div>
            </div>
          </div>
        ) : !loading && resumes.length === 0 ? (
          <div className="bg-amber-50 border border-amber-200 rounded-xl p-6 text-center text-amber-800">
            <h3 className="font-semibold text-amber-900">No Active Resume Found</h3>
            <p className="text-sm mt-1">
              Upload your first resume using the box above to enable AI Resume Matching
              and Interview Preparation.
            </p>
          </div>
        ) : null}

        {/* Resume Versions Table */}
        <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
          <div className="px-6 py-4 border-b border-gray-200 flex items-center justify-between">
            <h2 className="text-lg font-bold text-gray-900">
              Resume Versions ({resumes.length})
            </h2>
            <button
              onClick={fetchResumes}
              className="text-sm text-blue-600 hover:text-blue-800 font-medium"
            >
              Refresh
            </button>
          </div>

          {loading ? (
            <div className="p-12 text-center text-gray-500">
              <svg
                className="animate-spin mx-auto h-8 w-8 text-blue-600 mb-3"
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
              Loading resume history...
            </div>
          ) : resumes.length === 0 ? (
            <div className="p-12 text-center text-gray-500">
              <p className="text-base font-medium text-gray-700">
                No resumes uploaded yet
              </p>
              <p className="text-xs text-gray-400 mt-1">
                Your uploaded resume versions and history will appear here.
              </p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm text-gray-600">
                <thead className="bg-gray-50 text-xs font-semibold text-gray-700 uppercase tracking-wider border-b border-gray-200">
                  <tr>
                    <th className="px-6 py-3">Version</th>
                    <th className="px-6 py-3">File Name</th>
                    <th className="px-6 py-3">Size</th>
                    <th className="px-6 py-3">Words</th>
                    <th className="px-6 py-3">Uploaded</th>
                    <th className="px-6 py-3">Status</th>
                    <th className="px-6 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {resumes.map((resume) => (
                    <tr
                      key={resume.id}
                      className={`hover:bg-gray-50/80 transition ${
                        resume.active ? "bg-blue-50/30" : ""
                      }`}
                    >
                      <td className="px-6 py-4 font-bold text-gray-900 whitespace-nowrap">
                        <span className="inline-block px-2 py-0.5 rounded text-xs bg-gray-100 text-gray-800 border border-gray-200">
                          v{resume.version}
                        </span>
                      </td>
                      <td className="px-6 py-4 font-medium text-gray-900 max-w-xs truncate">
                        <div className="flex items-center gap-2">
                          <svg
                            className="w-5 h-5 text-red-500 flex-shrink-0"
                            fill="currentColor"
                            viewBox="0 0 20 20"
                          >
                            <path
                              fillRule="evenodd"
                              d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z"
                              clipRule="evenodd"
                            />
                          </svg>
                          <span title={resume.fileName}>{resume.fileName}</span>
                        </div>
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap text-gray-500">
                        {resume.formattedFileSize}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap text-gray-500">
                        {resume.wordCount?.toLocaleString() || 0}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap text-gray-500">
                        {new Date(resume.createdAt).toLocaleDateString(undefined, {
                          month: "short",
                          day: "numeric",
                          year: "numeric",
                        })}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap">
                        {resume.active ? (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold bg-green-100 text-green-800 border border-green-200">
                            Active
                          </span>
                        ) : (
                          <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium text-gray-500 bg-gray-100">
                            Inactive
                          </span>
                        )}
                      </td>
                      <td className="px-6 py-4 whitespace-nowrap text-right space-x-2">
                        <button
                          onClick={() => handleOpenViewModal(resume)}
                          className="text-xs font-medium text-blue-600 hover:text-blue-800 hover:underline"
                        >
                          View Text
                        </button>
                        <button
                          onClick={() => handleDownload(resume)}
                          className="text-xs font-medium text-gray-600 hover:text-gray-800 hover:underline"
                        >
                          Download
                        </button>
                        {!resume.active && (
                          <button
                            onClick={() => handleActivate(resume)}
                            className="text-xs font-medium text-indigo-600 hover:text-indigo-800 hover:underline"
                          >
                            Set Active
                          </button>
                        )}
                        <button
                          onClick={() => setDeletingResume(resume)}
                          className="text-xs font-medium text-red-600 hover:text-red-800 hover:underline"
                        >
                          Delete
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {/* Extracted Text Modal */}
      {viewingResume && (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-3xl w-full max-h-[90vh] flex flex-col shadow-2xl border border-gray-200">
            {/* Modal Header */}
            <div className="px-6 py-4 border-b border-gray-200 flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                  <span>Extracted Text</span>
                  <span className="text-xs font-semibold px-2 py-0.5 bg-blue-100 text-blue-700 rounded">
                    Version {viewingResume.version}
                  </span>
                  {viewingResume.active && (
                    <span className="text-xs font-semibold px-2 py-0.5 bg-green-100 text-green-700 rounded">
                      Active
                    </span>
                  )}
                </h3>
                <p className="text-xs text-gray-500 mt-0.5">
                  {viewingResume.fileName} • {viewingResume.wordCount || 0} words
                </p>
              </div>

              <div className="flex items-center gap-2">
                <button
                  onClick={handleCopyText}
                  className="px-3 py-1.5 text-xs font-medium bg-gray-100 text-gray-700 rounded-lg hover:bg-gray-200 transition flex items-center gap-1"
                >
                  {copied ? (
                    <>
                      <span className="text-green-600">✓</span> Copied!
                    </>
                  ) : (
                    "Copy Text"
                  )}
                </button>
                <button
                  onClick={() => setViewingResume(null)}
                  className="text-gray-400 hover:text-gray-600 text-xl font-bold p-1"
                >
                  ✕
                </button>
              </div>
            </div>

            {/* Search Filter in Text */}
            <div className="px-6 py-2.5 bg-gray-50 border-b border-gray-200">
              <input
                type="text"
                placeholder="Search keywords within extracted text..."
                value={textSearch}
                onChange={(e) => setTextSearch(e.target.value)}
                className="w-full text-xs px-3 py-1.5 border border-gray-300 rounded-md focus:outline-none focus:ring-1 focus:ring-blue-500"
              />
            </div>

            {/* Modal Content */}
            <div className="p-6 overflow-y-auto flex-1 font-mono text-xs text-gray-800 leading-relaxed bg-gray-50/50 whitespace-pre-wrap select-text">
              {loadingDetails ? (
                <div className="py-12 text-center text-gray-400 font-sans">
                  Loading full extracted text...
                </div>
              ) : viewingResume.extractedText ? (
                viewingResume.extractedText
              ) : (
                <div className="py-12 text-center text-gray-400 font-sans">
                  No text extracted. This PDF might be an image-only scanned
                  document without embedded text fonts.
                </div>
              )}
            </div>

            {/* Modal Footer */}
            <div className="px-6 py-3 border-t border-gray-200 flex justify-end bg-white rounded-b-2xl">
              <button
                onClick={() => setViewingResume(null)}
                className="px-4 py-2 text-sm font-semibold bg-gray-100 text-gray-700 hover:bg-gray-200 rounded-lg transition"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {deletingResume && (
        <div className="fixed inset-0 z-50 overflow-y-auto bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl border border-gray-200">
            <div className="w-12 h-12 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto mb-4">
              <svg
                className="w-6 h-6"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth="2"
                  d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"
                />
              </svg>
            </div>

            <h3 className="text-lg font-bold text-gray-900 text-center">
              Delete Resume Version {deletingResume.version}?
            </h3>
            <p className="text-xs text-gray-500 text-center mt-2">
              Are you sure you want to permanently delete &ldquo;
              {deletingResume.fileName}&rdquo;? The physical PDF file and all
              extracted text will be removed.
            </p>

            {deletingResume.active && resumes.length > 1 && (
              <p className="text-xs text-amber-700 bg-amber-50 p-2.5 rounded-lg border border-amber-200 mt-3 text-center">
                This is your currently active resume. Deleting it will
                automatically promote the next latest version to active.
              </p>
            )}

            <div className="flex gap-3 mt-6">
              <button
                type="button"
                onClick={() => setDeletingResume(null)}
                disabled={deleteLoading}
                className="flex-1 py-2 text-sm font-semibold bg-gray-100 text-gray-700 hover:bg-gray-200 rounded-lg transition"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleDeleteConfirm}
                disabled={deleteLoading}
                className="flex-1 py-2 text-sm font-semibold bg-red-600 text-white hover:bg-red-700 rounded-lg transition flex items-center justify-center gap-1.5"
              >
                {deleteLoading ? "Deleting..." : "Delete Version"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
