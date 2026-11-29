import { Link } from "react-router-dom";

const STATUS_BADGES = {
  Applied: "bg-blue-100 text-blue-700 border-blue-200",
  Shortlisted: "bg-purple-100 text-purple-700 border-purple-200",
  Interview: "bg-yellow-100 text-yellow-800 border-yellow-200",
  Offer: "bg-green-100 text-green-700 border-green-200",
  Offered: "bg-green-100 text-green-700 border-green-200",
  Rejected: "bg-red-100 text-red-700 border-red-200",
  Withdrawn: "bg-gray-100 text-gray-700 border-gray-200",
};

function ApplicationDetailsModal({ application, onClose, onEdit, onDelete }) {
  if (!application) return null;

  const company = application.companyName || application.company;
  const role = application.jobRole || application.role;
  const status = application.status || "Applied";
  const date = application.applicationDate || application.date;

  return (
    <div className="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center z-50 p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl border border-gray-200 w-full max-w-2xl shadow-xl overflow-hidden my-8 animate-in fade-in zoom-in duration-150">
        {/* Header */}
        <div className="p-6 border-b border-gray-100 flex items-start justify-between bg-gradient-to-r from-blue-50/50 to-indigo-50/30">
          <div>
            <div className="flex items-center gap-2 mb-1">
              <span
                className={`text-xs px-2.5 py-0.5 rounded-full font-semibold border ${STATUS_BADGES[status] || "bg-gray-100 text-gray-700"}`}
              >
                {status}
              </span>
              {application.jobType && (
                <span className="text-xs bg-gray-100 text-gray-600 px-2 py-0.5 rounded-md font-medium">
                  {application.jobType}
                </span>
              )}
            </div>
            <h2 className="text-2xl font-bold text-gray-900">{company}</h2>
            <p className="text-sm font-medium text-blue-600 mt-0.5">{role}</p>
          </div>
          <button
            onClick={onClose}
            className="text-gray-400 hover:text-gray-600 text-2xl font-bold p-1 rounded-lg hover:bg-gray-100 transition"
          >
            &times;
          </button>
        </div>

        {/* Content Body */}
        <div className="p-6 space-y-6 max-h-[70vh] overflow-y-auto">
          {/* Metadata Grid */}
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4 bg-gray-50 p-4 rounded-xl border border-gray-100">
            <div>
              <p className="text-xs text-gray-400 font-medium">Location</p>
              <p className="text-sm font-medium text-gray-800 mt-0.5">
                {application.location || "Not specified"}
              </p>
            </div>
            <div>
              <p className="text-xs text-gray-400 font-medium">Salary Range</p>
              <p className="text-sm font-medium text-gray-800 mt-0.5">
                {application.salaryRange || "Not specified"}
              </p>
            </div>
            <div>
              <p className="text-xs text-gray-400 font-medium">Applied On</p>
              <p className="text-sm font-medium text-gray-800 mt-0.5">
                {date || "Not specified"}
              </p>
            </div>
            <div>
              <p className="text-xs text-gray-400 font-medium">Deadline</p>
              <p className="text-sm font-medium text-gray-800 mt-0.5">
                {application.applicationDeadline || "None set"}
              </p>
            </div>
          </div>

          {/* Job Posting URL */}
          {application.jobUrl && (
            <div>
              <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-1">
                Job Posting Link
              </h4>
              <a
                href={application.jobUrl.startsWith("http") ? application.jobUrl : `https://${application.jobUrl}`}
                target="_blank"
                rel="noreferrer"
                className="text-sm text-blue-600 hover:text-blue-800 underline break-all inline-flex items-center gap-1.5"
              >
                <span>{application.jobUrl}</span>
                <span className="text-xs">↗</span>
              </a>
            </div>
          )}

          {/* Job Description */}
          {application.jobDescription && (
            <div>
              <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-2">
                Job Description
              </h4>
              <div className="bg-gray-50 rounded-xl p-4 text-sm text-gray-700 whitespace-pre-line border border-gray-100 leading-relaxed max-h-60 overflow-y-auto">
                {application.jobDescription}
              </div>
            </div>
          )}

          {/* Notes */}
          {application.notes && (
            <div>
              <h4 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-2">
                Personal Notes & Log
              </h4>
              <div className="bg-amber-50/60 border border-amber-100 text-amber-900 rounded-xl p-4 text-sm whitespace-pre-line leading-relaxed">
                {application.notes}
              </div>
            </div>
          )}
        </div>

        {/* Footer Actions */}
        <div className="p-4 bg-gray-50 border-t border-gray-100 flex items-center justify-between">
          <button
            type="button"
            onClick={() => {
              onClose();
              onDelete(application);
            }}
            className="text-red-600 hover:text-red-700 text-sm font-medium px-4 py-2 rounded-lg hover:bg-red-50 transition"
          >
            Delete Application
          </button>
          <div className="flex gap-2">
            <Link
              to={`/ai-advisor?applicationId=${application.id}`}
              className="bg-indigo-50 text-indigo-700 border border-indigo-200 px-4 py-2 rounded-lg text-sm font-semibold hover:bg-indigo-100 transition inline-flex items-center gap-1.5"
            >
              <span>⚡ AI Match</span>
            </Link>
            <button
              type="button"
              onClick={onClose}
              className="border border-gray-300 text-gray-700 px-4 py-2 rounded-lg text-sm font-medium hover:bg-white transition"
            >
              Close
            </button>
            <button
              type="button"
              onClick={() => {
                onClose();
                onEdit(application);
              }}
              className="bg-blue-600 hover:bg-blue-700 text-white px-5 py-2 rounded-lg text-sm font-medium transition shadow-sm"
            >
              Edit Details
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

export default ApplicationDetailsModal;
