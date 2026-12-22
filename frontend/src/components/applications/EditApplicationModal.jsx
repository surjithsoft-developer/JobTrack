import { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { LoaderCircle, X } from "lucide-react";

import { useAuth } from "../../context/AuthContext";
import { useUpdateApplication } from "../../hooks/useUpdateApplication";

import ApplicationDatePicker from "../common/ApplicationDatePicker";

function EditApplicationModal({ application, onClose }) {
  const { user } = useAuth();
  const updateApplication = useUpdateApplication();

  const [formData, setFormData] = useState({
    jobTitle: "",
    jobType: "",
    location: "",
    jobUrl: "",
    salaryMin: "",
    salaryMax: "",
    appliedAt: "",
    description: "",
  });

  const [error, setError] = useState("");

  useEffect(() => {
    if (!application) return;

    setFormData({
      jobTitle: application.jobTitle || "",
      jobType: application.jobType || "",
      location: application.location || "",
      jobUrl: application.jobUrl || "",
      salaryMin: application.salaryMin ?? "",
      salaryMax: application.salaryMax ?? "",
      appliedAt: application.appliedAt || "",
      description: application.description || "",
    });
  }, [application]);

  useEffect(() => {
    if (!application) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [application]);

  useEffect(() => {
    const handleEscape = (event) => {
      if (event.key === "Escape" && !updateApplication.isPending) {
        onClose();
      }
    };

    window.addEventListener("keydown", handleEscape);

    return () => {
      window.removeEventListener("keydown", handleEscape);
    };
  }, [onClose, updateApplication.isPending]);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");

    if (!formData.jobTitle.trim()) {
      setError("Job title is required.");
      return;
    }

    const salaryMin =
      formData.salaryMin === "" ? null : Number(formData.salaryMin);

    const salaryMax =
      formData.salaryMax === "" ? null : Number(formData.salaryMax);

    if (
      (salaryMin !== null && (!Number.isFinite(salaryMin) || salaryMin < 0)) ||
      (salaryMax !== null && (!Number.isFinite(salaryMax) || salaryMax < 0))
    ) {
      setError("Please enter valid salary amounts.");
      return;
    }

    if (salaryMin !== null && salaryMax !== null && salaryMin > salaryMax) {
      setError("Minimum salary cannot exceed maximum salary.");
      return;
    }

    const applicationData = {
      jobTitle: formData.jobTitle.trim(),
      companyId: application.companyId ?? null,
      jobType: formData.jobType.trim() || null,
      location: formData.location.trim() || null,
      jobUrl: formData.jobUrl.trim() || null,
      salaryMin,
      salaryMax,
      status: application.status,
      appliedAt: formData.appliedAt || null,
      description: formData.description.trim() || null,
    };

    try {
      await updateApplication.mutateAsync({
        applicationId: application.id,
        userId: user.id,
        applicationData,
      });

      onClose();
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Unable to update application. Please try again.",
      );
    }
  };

  if (!application) return null;

  return createPortal(
    <div
      className="application-modal-backdrop"
      onMouseDown={(event) => {
        if (
          event.target === event.currentTarget &&
          !updateApplication.isPending
        ) {
          onClose();
        }
      }}
    >
      <section
        className="application-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="edit-application-title"
      >
        <form onSubmit={handleSubmit}>
          <header className="application-modal__header">
            <div>
              <p className="dashboard-eyebrow">APPLICATION MANAGEMENT</p>
              <h2 id="edit-application-title">Edit Application</h2>
              <p>Update the details of your job application.</p>
            </div>

            <button
              type="button"
              className="application-modal__close"
              onClick={onClose}
              disabled={updateApplication.isPending}
              aria-label="Close edit application modal"
            >
              <X size={19} />
            </button>
          </header>

          <div className="application-modal__body">
            <div className="application-form-field">
              <label htmlFor="edit-job-title">
                Job Title <span>*</span>
              </label>
              <input
                id="edit-job-title"
                name="jobTitle"
                value={formData.jobTitle}
                onChange={handleChange}
                placeholder="e.g. Java Full Stack Developer"
                maxLength={150}
                required
              />
            </div>

            <div className="application-form-field">
              <label>Company</label>
              <input
                value={application.companyName || "No company selected"}
                readOnly
                disabled
              />
              <small>Company cannot be changed from this form.</small>
            </div>

            <div className="application-form-row">
              <div className="application-form-field">
                <label htmlFor="edit-job-type">Job Type</label>
                <input
                  id="edit-job-type"
                  name="jobType"
                  value={formData.jobType}
                  onChange={handleChange}
                  placeholder="e.g. Full-time"
                  maxLength={50}
                />
              </div>

              <div className="application-form-field">
                <label htmlFor="edit-location">Location</label>
                <input
                  id="edit-location"
                  name="location"
                  value={formData.location}
                  onChange={handleChange}
                  placeholder="e.g. Bengaluru"
                  maxLength={150}
                />
              </div>
            </div>

            <div className="application-form-field">
              <label htmlFor="edit-job-url">Job URL</label>
              <input
                id="edit-job-url"
                name="jobUrl"
                type="url"
                value={formData.jobUrl}
                onChange={handleChange}
                placeholder="https://company.com/careers/job"
                maxLength={500}
              />
            </div>

            <div className="application-form-row">
              <div className="application-form-field">
                <label htmlFor="edit-salary-min">Minimum Salary</label>
                <input
                  id="edit-salary-min"
                  name="salaryMin"
                  type="number"
                  min="0"
                  step="0.01"
                  value={formData.salaryMin}
                  onChange={handleChange}
                  placeholder="e.g. 400000"
                />
              </div>

              <div className="application-form-field">
                <label htmlFor="edit-salary-max">Maximum Salary</label>
                <input
                  id="edit-salary-max"
                  name="salaryMax"
                  type="number"
                  min="0"
                  step="0.01"
                  value={formData.salaryMax}
                  onChange={handleChange}
                  placeholder="e.g. 600000"
                />
              </div>
            </div>

            <div className="application-form-field">
              <label htmlFor="edit-applied-date">Applied Date</label>

              <ApplicationDatePicker
                id="edit-applied-date"
                value={formData.appliedAt}
                onChange={(value) =>
                  setFormData((previous) => ({
                    ...previous,
                    appliedAt: value,
                  }))
                }
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="edit-description">Description / Notes</label>
              <textarea
                id="edit-description"
                name="description"
                value={formData.description}
                onChange={handleChange}
                placeholder="Add notes about this application..."
              />
            </div>

            <p className="application-modal__hint">
              Current application status: {application.status}
            </p>

            {error && (
              <p className="application-modal__error" role="alert">
                {error}
              </p>
            )}
          </div>

          <footer className="application-modal__footer">
            <button
              type="button"
              className="application-button application-button--secondary"
              onClick={onClose}
              disabled={updateApplication.isPending}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="application-button application-button--primary"
              disabled={updateApplication.isPending}
            >
              {updateApplication.isPending ? (
                <>
                  <LoaderCircle className="dashboard-spin" size={15} />
                  Saving...
                </>
              ) : (
                "Save Changes"
              )}
            </button>
          </footer>
        </form>
      </section>
    </div>,
    document.body,
  );
}

export default EditApplicationModal;
