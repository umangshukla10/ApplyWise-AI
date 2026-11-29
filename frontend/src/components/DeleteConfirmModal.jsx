function DeleteConfirmModal({ application, onClose, onConfirm, loading }) {
  if (!application) return null;

  return (
    <div className="fixed inset-0 bg-black/50 backdrop-blur-xs flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl border border-gray-200 p-6 w-full max-w-md shadow-xl animate-in fade-in zoom-in duration-150">
        <div className="w-12 h-12 rounded-full bg-red-100 text-red-600 flex items-center justify-center mx-auto mb-4 text-xl">
          ⚠️
        </div>
        <h3 className="text-lg font-bold text-gray-900 text-center mb-2">
          Delete Application?
        </h3>
        <p className="text-sm text-gray-500 text-center mb-6">
          Are you sure you want to delete your application for{" "}
          <strong className="text-gray-800">
            {application.companyName || application.company}
          </strong>{" "}
          ({application.jobRole || application.role})? This action cannot be undone.
        </p>

        <div className="flex gap-3">
          <button
            type="button"
            onClick={onClose}
            disabled={loading}
            className="flex-1 border border-gray-300 text-gray-700 py-2.5 rounded-xl text-sm font-medium hover:bg-gray-50 transition"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={() => onConfirm(application.id)}
            disabled={loading}
            className="flex-1 bg-red-600 hover:bg-red-700 text-white py-2.5 rounded-xl text-sm font-medium transition shadow-sm disabled:opacity-50"
          >
            {loading ? "Deleting..." : "Delete"}
          </button>
        </div>
      </div>
    </div>
  );
}

export default DeleteConfirmModal;
