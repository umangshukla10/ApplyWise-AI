import { useEffect, useState, useCallback } from "react";
import { Link } from "react-router-dom";
import AddApplicationModal from "../components/AddApplicationModal";
import EditApplicationModal from "../components/EditApplicationModal";
import ApplicationDetailsModal from "../components/ApplicationDetailsModal";
import DeleteConfirmModal from "../components/DeleteConfirmModal";
import {
  createApplication,
  deleteApplication,
  getApplications,
  updateApplication,
  updateApplicationStatus,
} from "../api/applications";

const STATUS_OPTIONS = [
  "Applied",
  "Shortlisted",
  "Interview",
  "Offered",
  "Rejected",
  "Withdrawn",
];

const JOB_TYPE_OPTIONS = [
  "Full-time",
  "Part-time",
  "Contract",
  "Internship",
  "Remote",
  "Hybrid",
  "On-site",
];

const STATUS_BADGES = {
  Applied: "bg-blue-100 text-blue-700 border-blue-200",
  Shortlisted: "bg-purple-100 text-purple-700 border-purple-200",
  Interview: "bg-yellow-100 text-yellow-800 border-yellow-200",
  Offer: "bg-green-100 text-green-700 border-green-200",
  Offered: "bg-green-100 text-green-700 border-green-200",
  Rejected: "bg-red-100 text-red-700 border-red-200",
  Withdrawn: "bg-gray-100 text-gray-700 border-gray-200",
};

function ApplicationPage() {
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState("");

  // Filters, Search & Pagination State
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [jobTypeFilter, setJobTypeFilter] = useState("");
  const [sortBy, setSortBy] = useState("applicationDate");
  const [sortDir, setSortDir] = useState("DESC");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modal States
  const [showAddModal, setShowAddModal] = useState(false);
  const [editingApp, setEditingApp] = useState(null);
  const [detailsApp, setDetailsApp] = useState(null);
  const [deletingApp, setDeletingApp] = useState(null);

  const fetchApplications = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = {
        page,
        size: 8,
        sortBy,
        sortDir,
      };
      if (search.trim()) params.search = search.trim();
      if (statusFilter) params.status = statusFilter.toUpperCase();
      if (jobTypeFilter) params.jobType = jobTypeFilter.toUpperCase().replace("-", "_");

      const response = await getApplications(params);
      const data = response.data?.data || response.data || {};

      if (data.content) {
        setApplications(data.content);
        setTotalPages(data.totalPages || 1);
        setTotalElements(data.totalElements || 0);
      } else if (Array.isArray(data)) {
        setApplications(data);
        setTotalPages(1);
        setTotalElements(data.length);
      } else {
        setApplications([]);
      }
    } catch (err) {
      console.error("Failed to load applications:", err);
      setError(err.response?.data?.message || "Failed to load applications from the server");
    } finally {
      setLoading(false);
    }
  }, [page, search, statusFilter, jobTypeFilter, sortBy, sortDir]);

  useEffect(() => {
    fetchApplications();
  }, [fetchApplications]);

  // Handle Search Input with Enter / Button or debounce
  const handleSearchSubmit = (e) => {
    e.preventDefault();
    setPage(0);
    fetchApplications();
  };

  const handleResetFilters = () => {
    setSearch("");
    setStatusFilter("");
    setJobTypeFilter("");
    setSortBy("applicationDate");
    setSortDir("DESC");
    setPage(0);
  };

  // CRUD Handlers
  const handleAdd = async (newApp) => {
    setError("");
    try {
      await createApplication(newApp);
      setPage(0);
      fetchApplications();
    } catch (err) {
      console.error("Failed to add application:", err);
      setError(err.response?.data?.message || "Failed to add application");
    }
  };

  const handleEdit = async (updatedApp) => {
    setError("");
    try {
      await updateApplication(updatedApp.id, updatedApp);
      fetchApplications();
    } catch (err) {
      console.error("Failed to update application:", err);
      setError(err.response?.data?.message || "Failed to update application");
    }
  };

  const handleQuickStatusChange = async (appId, newStatus) => {
    setError("");
    try {
      await updateApplicationStatus(appId, newStatus.toUpperCase());
      setApplications((prev) =>
        prev.map((app) => (app.id === appId ? { ...app, status: newStatus } : app))
      );
    } catch (err) {
      console.error("Failed to update status:", err);
      setError(err.response?.data?.message || "Failed to update application status");
    }
  };

  const handleDeleteConfirm = async (id) => {
    setActionLoading(true);
    setError("");
    try {
      await deleteApplication(id);
      setDeletingApp(null);
      fetchApplications();
    } catch (err) {
      console.error("Failed to delete application:", err);
      setError(err.response?.data?.message || "Failed to delete application");
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gray-50/50 p-6">
      <div className="max-w-6xl mx-auto space-y-6">
        {/* Page Title & Add Button */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-gray-900 tracking-tight">
              Job Applications
            </h1>
            <p className="text-sm text-gray-500 mt-0.5">
              Track, organize, and manage your career opportunities
            </p>
          </div>

          <button
            onClick={() => setShowAddModal(true)}
            className="inline-flex items-center justify-center gap-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold px-4 py-2.5 rounded-xl shadow-xs transition duration-150"
          >
            <span>+</span>
            <span>Add Application</span>
          </button>
        </div>

        {/* Error Alert */}
        {error && (
          <div className="bg-red-50 border border-red-200 text-red-700 text-sm px-4 py-3 rounded-xl flex items-center justify-between shadow-xs">
            <span>{error}</span>
            <button
              onClick={fetchApplications}
              className="text-xs bg-red-100 hover:bg-red-200 text-red-800 px-3 py-1 rounded-md font-medium transition"
            >
              Retry
            </button>
          </div>
        )}

        {/* Search, Filter & Sort Controls */}
        <div className="bg-white border border-gray-200 rounded-2xl p-4 shadow-xs space-y-3">
          <form onSubmit={handleSearchSubmit} className="flex flex-col md:flex-row gap-3">
            {/* Search Input */}
            <div className="flex-1 relative">
              <span className="absolute inset-y-0 left-0 flex items-center pl-3.5 text-gray-400">
                🔍
              </span>
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search by company or job role..."
                className="w-full pl-9 pr-4 py-2 border border-gray-300 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 transition"
              />
            </div>

            {/* Status Filter */}
            <select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
              className="border border-gray-300 rounded-xl px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white text-gray-700 font-medium"
            >
              <option value="">All Statuses</option>
              {STATUS_OPTIONS.map((st) => (
                <option key={st} value={st}>
                  {st}
                </option>
              ))}
            </select>

            {/* Job Type Filter */}
            <select
              value={jobTypeFilter}
              onChange={(e) => {
                setJobTypeFilter(e.target.value);
                setPage(0);
              }}
              className="border border-gray-300 rounded-xl px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white text-gray-700 font-medium"
            >
              <option value="">All Job Types</option>
              {JOB_TYPE_OPTIONS.map((jt) => (
                <option key={jt} value={jt}>
                  {jt}
                </option>
              ))}
            </select>

            {/* Sort Field */}
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value)}
              className="border border-gray-300 rounded-xl px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 bg-white text-gray-700 font-medium"
            >
              <option value="applicationDate">Date Applied</option>
              <option value="companyName">Company</option>
              <option value="jobRole">Job Role</option>
              <option value="status">Status</option>
            </select>

            {/* Sort Direction Toggle */}
            <button
              type="button"
              onClick={() => setSortDir((prev) => (prev === "ASC" ? "DESC" : "ASC"))}
              className="border border-gray-300 hover:bg-gray-50 rounded-xl px-3 py-2 text-xs font-semibold text-gray-700 flex items-center justify-center gap-1.5 transition"
              title="Toggle sort direction"
            >
              <span>{sortDir === "DESC" ? "↓ Newest" : "↑ Oldest"}</span>
            </button>

            {/* Search Submit Button */}
            <button
              type="submit"
              className="bg-gray-900 hover:bg-black text-white px-4 py-2 rounded-xl text-sm font-medium transition"
            >
              Search
            </button>
          </form>

          {/* Active Filter Tags */}
          {(search || statusFilter || jobTypeFilter) && (
            <div className="flex items-center gap-2 pt-2 border-t border-gray-100 text-xs text-gray-500 flex-wrap">
              <span className="font-medium">Active filters:</span>
              {search && (
                <span className="bg-blue-50 text-blue-700 px-2 py-0.5 rounded-md border border-blue-100">
                  Search: "{search}"
                </span>
              )}
              {statusFilter && (
                <span className="bg-purple-50 text-purple-700 px-2 py-0.5 rounded-md border border-purple-100">
                  Status: {statusFilter}
                </span>
              )}
              {jobTypeFilter && (
                <span className="bg-gray-100 text-gray-700 px-2 py-0.5 rounded-md">
                  Type: {jobTypeFilter}
                </span>
              )}
              <button
                type="button"
                onClick={handleResetFilters}
                className="text-red-500 hover:text-red-700 underline font-medium ml-auto"
              >
                Clear all filters
              </button>
            </div>
          )}
        </div>

        {/* Applications List / Table */}
        {loading ? (
          <div className="bg-white border border-gray-200 rounded-2xl p-16 text-center shadow-xs">
            <div className="inline-block animate-spin rounded-full h-8 w-8 border-4 border-gray-200 border-t-blue-600 mb-3" />
            <p className="text-sm text-gray-500 font-medium">Loading applications...</p>
          </div>
        ) : applications.length === 0 ? (
          <div className="bg-white border border-gray-200 rounded-2xl p-16 text-center shadow-xs">
            <div className="w-16 h-16 bg-blue-50 text-blue-600 rounded-full flex items-center justify-center mx-auto mb-4 text-2xl font-bold">
              📂
            </div>
            <h3 className="text-lg font-bold text-gray-800 mb-1">
              {search || statusFilter || jobTypeFilter
                ? "No matching applications"
                : "No applications tracked yet"}
            </h3>
            <p className="text-sm text-gray-500 max-w-md mx-auto mb-6">
              {search || statusFilter || jobTypeFilter
                ? "Try adjusting your search terms or clearing filters to see more results."
                : "Begin your organized career journey today by adding your first job application."}
            </p>
            {search || statusFilter || jobTypeFilter ? (
              <button
                onClick={handleResetFilters}
                className="bg-gray-100 hover:bg-gray-200 text-gray-800 text-sm font-semibold px-4 py-2 rounded-xl transition"
              >
                Reset Filters
              </button>
            ) : (
              <button
                onClick={() => setShowAddModal(true)}
                className="bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold px-5 py-2.5 rounded-xl transition shadow-xs"
              >
                + Add Your First Application
              </button>
            )}
          </div>
        ) : (
          <div className="bg-white border border-gray-200 rounded-2xl shadow-xs overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="bg-gray-50/75 border-b border-gray-200 text-xs font-semibold text-gray-600 uppercase tracking-wider">
                  <tr>
                    <th className="text-left px-6 py-3.5">Company</th>
                    <th className="text-left px-6 py-3.5">Job Role</th>
                    <th className="text-left px-6 py-3.5">Status</th>
                    <th className="text-left px-6 py-3.5">Job Type</th>
                    <th className="text-left px-6 py-3.5">Applied Date</th>
                    <th className="text-right px-6 py-3.5">Actions</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-gray-100">
                  {applications.map((app) => {
                    const company = app.companyName || app.company;
                    const role = app.jobRole || app.role;
                    const status = app.status || "Applied";
                    const date = app.applicationDate || app.date;

                    return (
                      <tr
                        key={app.id}
                        className="hover:bg-blue-50/20 transition duration-100 group"
                      >
                        {/* Company & Location */}
                        <td className="px-6 py-4">
                          <p className="font-semibold text-gray-900">{company}</p>
                          {app.location ? (
                            <p className="text-xs text-gray-400 mt-0.5">📍 {app.location}</p>
                          ) : (
                            <span className="text-[11px] text-gray-300 italic">No location</span>
                          )}
                        </td>

                        {/* Job Role & Salary */}
                        <td className="px-6 py-4">
                          <p className="font-medium text-gray-800">{role}</p>
                          {app.salaryRange && (
                            <p className="text-xs text-green-700 font-medium mt-0.5">
                              💰 {app.salaryRange}
                            </p>
                          )}
                        </td>

                        {/* Status (with quick inline changer) */}
                        <td className="px-6 py-4">
                          <select
                            value={status}
                            onChange={(e) => handleQuickStatusChange(app.id, e.target.value)}
                            className={`text-xs px-2.5 py-1 rounded-full font-semibold border cursor-pointer focus:outline-none transition ${STATUS_BADGES[status] || "bg-gray-100 text-gray-700 border-gray-200"}`}
                          >
                            {STATUS_OPTIONS.map((st) => (
                              <option key={st} value={st}>
                                {st}
                              </option>
                            ))}
                          </select>
                        </td>

                        {/* Job Type */}
                        <td className="px-6 py-4">
                          <span className="text-xs text-gray-600 font-medium bg-gray-100 px-2 py-0.5 rounded-md">
                            {app.jobType || "Standard"}
                          </span>
                        </td>

                        {/* Applied Date */}
                        <td className="px-6 py-4 text-xs font-medium text-gray-600">
                          {date || "—"}
                          {app.applicationDeadline && (
                            <p className="text-[10px] text-amber-600 font-semibold mt-0.5">
                              Due: {app.applicationDeadline}
                            </p>
                          )}
                        </td>

                        {/* Actions */}
                        <td className="px-6 py-4 text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <Link
                              to={`/ai-advisor?applicationId=${app.id}`}
                              className="text-xs text-indigo-600 hover:text-indigo-800 font-semibold px-2 py-1 rounded hover:bg-indigo-50 transition"
                              title="Match active resume against this position"
                            >
                              ⚡ Match
                            </Link>
                            <button
                              type="button"
                              onClick={() => setDetailsApp(app)}
                              className="text-xs text-gray-600 hover:text-blue-600 font-semibold px-2 py-1 rounded hover:bg-gray-100 transition"
                            >
                              View
                            </button>
                            <button
                              type="button"
                              onClick={() => setEditingApp(app)}
                              className="text-xs text-blue-600 hover:text-blue-800 font-semibold px-2 py-1 rounded hover:bg-blue-50 transition"
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              onClick={() => setDeletingApp(app)}
                              className="text-xs text-red-500 hover:text-red-700 font-semibold px-2 py-1 rounded hover:bg-red-50 transition"
                            >
                              Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>

            {/* Pagination Bar */}
            <div className="p-4 bg-gray-50 border-t border-gray-100 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-gray-500">
              <p>
                Showing{" "}
                <span className="font-semibold text-gray-800">
                  {applications.length}
                </span>{" "}
                of{" "}
                <span className="font-semibold text-gray-800">
                  {totalElements}
                </span>{" "}
                applications
              </p>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setPage((prev) => Math.max(prev - 1, 0))}
                  disabled={page === 0}
                  className="px-3 py-1.5 border border-gray-300 rounded-lg font-medium text-gray-700 hover:bg-white disabled:opacity-40 disabled:cursor-not-allowed transition"
                >
                  Previous
                </button>
                <span className="px-3 py-1.5 font-medium text-gray-700">
                  Page {page + 1} of {Math.max(totalPages, 1)}
                </span>
                <button
                  type="button"
                  onClick={() => setPage((prev) => (prev + 1 < totalPages ? prev + 1 : prev))}
                  disabled={page + 1 >= totalPages}
                  className="px-3 py-1.5 border border-gray-300 rounded-lg font-medium text-gray-700 hover:bg-white disabled:opacity-40 disabled:cursor-not-allowed transition"
                >
                  Next
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Modals */}
      {showAddModal && (
        <AddApplicationModal
          onClose={() => setShowAddModal(false)}
          onAdd={handleAdd}
        />
      )}

      {editingApp && (
        <EditApplicationModal
          application={editingApp}
          onClose={() => setEditingApp(null)}
          onEdit={handleEdit}
        />
      )}

      {detailsApp && (
        <ApplicationDetailsModal
          application={detailsApp}
          onClose={() => setDetailsApp(null)}
          onEdit={(app) => setEditingApp(app)}
          onDelete={(app) => setDeletingApp(app)}
        />
      )}

      {deletingApp && (
        <DeleteConfirmModal
          application={deletingApp}
          onClose={() => setDeletingApp(null)}
          onConfirm={handleDeleteConfirm}
          loading={actionLoading}
        />
      )}
    </div>
  );
}

export default ApplicationPage;
