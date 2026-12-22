import { useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { useNavigate } from "react-router-dom";

import {
  BriefcaseBusiness,
  Search,
  SlidersHorizontal,
  ArrowUpDown,
  Pencil,
  Trash2,
  ExternalLink,
  MapPin,
  CalendarDays,
  LoaderCircle,
  AlertCircle,
  RefreshCw,
  X,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Check,
  AlertTriangle,
  Eye,
} from "lucide-react";

import { useAuth } from "../../context/AuthContext";
import { useApplications } from "../../hooks/useApplications";
import { useDeleteApplication } from "../../hooks/useDeleteApplication";
import { useUpdateApplicationStatus } from "../../hooks/useUpdateApplicationStatus";

import DashboardLayout from "../../components/dashboard/DashboardLayout";
import EditApplicationModal from "../../components/applications/EditApplicationModal";

import "../../styles/applications/Applications.css";

const PAGE_SIZE = 6;

const STATUS_OPTIONS = [
  { value: "APPLIED", label: "Applied" },
  { value: "INTERVIEW", label: "Interview" },
  { value: "OFFER", label: "Offer" },
  { value: "REJECTED", label: "Rejected" },
];

const FILTER_OPTIONS = [
  { value: "ALL", label: "All statuses" },
  ...STATUS_OPTIONS,
];

const SORT_OPTIONS = [
  { value: "NEWEST", label: "Newest first" },
  { value: "OLDEST", label: "Oldest first" },
  { value: "TITLE", label: "Job title" },
];

function formatDate(date) {
  if (!date) return "Not specified";

  return new Date(`${date}T00:00:00`).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatSalary(min, max) {
  if (min == null && max == null) return "Not specified";

  const format = (value) =>
    new Intl.NumberFormat("en-IN", {
      maximumFractionDigits: 0,
    }).format(value);

  if (min != null && max != null) {
    return `₹${format(min)} – ₹${format(max)}`;
  }

  if (min != null) return `From ₹${format(min)}`;

  return `Up to ₹${format(max)}`;
}

/* =========================================
   CUSTOM DROPDOWN
========================================= */

function CustomDropdown({
  value,
  options,
  onChange,
  ariaLabel,
  className = "",
  disabled = false,
}) {
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);

  const selectedOption =
    options.find((option) => option.value === value) || options[0];

  useEffect(() => {
    if (!isOpen) return;

    const handlePointerDown = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("pointerdown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("pointerdown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [isOpen]);

  const handleSelect = (optionValue) => {
    onChange(optionValue);
    setIsOpen(false);
  };

  return (
    <div
      className={`applications-dropdown ${className} ${
        isOpen ? "applications-dropdown--open" : ""
      }`}
      ref={dropdownRef}
    >
      <button
        type="button"
        className="applications-dropdown__trigger"
        onClick={() => setIsOpen((previous) => !previous)}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
        disabled={disabled}
      >
        <span className="applications-dropdown__value">
          {selectedOption?.label}
        </span>

        <ChevronDown size={15} className="applications-dropdown__chevron" />
      </button>

      {isOpen && (
        <div
          className="applications-dropdown__menu"
          role="listbox"
          aria-label={ariaLabel}
        >
          {options.map((option) => {
            const isSelected = option.value === value;

            return (
              <button
                type="button"
                key={option.value}
                className={`applications-dropdown__option ${
                  isSelected ? "applications-dropdown__option--selected" : ""
                }`}
                onClick={() => handleSelect(option.value)}
                role="option"
                aria-selected={isSelected}
              >
                <span>{option.label}</span>
                {isSelected && <Check size={15} />}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* =========================================
   DELETE CONFIRMATION MODAL
========================================= */

function DeleteApplicationModal({
  application,
  onClose,
  onConfirm,
  isDeleting,
  error,
}) {
  useEffect(() => {
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    const handleKeyDown = (event) => {
      if (event.key === "Escape" && !isDeleting) {
        onClose();
      }
    };

    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [onClose, isDeleting]);

  return createPortal(
    <div
      className="application-delete-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isDeleting) {
          onClose();
        }
      }}
    >
      <section
        className="application-delete-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="application-delete-title"
        aria-describedby="application-delete-description"
      >
        <button
          type="button"
          className="application-delete-modal__close"
          onClick={onClose}
          disabled={isDeleting}
          aria-label="Close confirmation"
        >
          <X size={19} />
        </button>

        <div className="application-delete-modal__icon">
          <AlertTriangle size={25} />
        </div>

        <div className="application-delete-modal__content">
          <p className="application-delete-modal__eyebrow">
            DELETE APPLICATION
          </p>

          <h2 id="application-delete-title">Delete this application?</h2>

          <p id="application-delete-description">
            Are you sure you want to delete your application for{" "}
            <strong>{application.jobTitle}</strong>? This action cannot be
            undone.
          </p>
        </div>

        {error && (
          <div className="application-delete-modal__error" role="alert">
            <AlertCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <div className="application-delete-modal__actions">
          <button
            type="button"
            className="application-delete-modal__cancel"
            onClick={onClose}
            disabled={isDeleting}
          >
            Cancel
          </button>

          <button
            type="button"
            className="application-delete-modal__confirm"
            onClick={onConfirm}
            disabled={isDeleting}
          >
            {isDeleting ? (
              <>
                <LoaderCircle size={16} className="applications-spin" />
                Deleting...
              </>
            ) : (
              <>
                <Trash2 size={16} />
                Delete application
              </>
            )}
          </button>
        </div>
      </section>
    </div>,
    document.body,
  );
}

/* =========================================
   PAGINATION
========================================= */

function ApplicationsPagination({ currentPage, totalPages, onPageChange }) {
  if (totalPages <= 1) return null;

  return (
    <nav
      className="applications-pagination"
      aria-label="Applications pagination"
      data-reveal
    >
      <button
        type="button"
        className="applications-pagination__arrow"
        onClick={() => onPageChange(currentPage - 1)}
        disabled={currentPage === 1}
        aria-label="Previous page"
      >
        <ChevronLeft size={17} />
      </button>

      <div className="applications-pagination__pages">
        {Array.from({ length: totalPages }, (_, index) => index + 1).map(
          (page) => (
            <button
              type="button"
              key={page}
              className={`applications-pagination__page ${
                currentPage === page
                  ? "applications-pagination__page--active"
                  : ""
              }`}
              onClick={() => onPageChange(page)}
              aria-label={`Page ${page}`}
              aria-current={currentPage === page ? "page" : undefined}
            >
              {page}
            </button>
          ),
        )}
      </div>

      <button
        type="button"
        className="applications-pagination__arrow"
        onClick={() => onPageChange(currentPage + 1)}
        disabled={currentPage === totalPages}
        aria-label="Next page"
      >
        <ChevronRight size={17} />
      </button>
    </nav>
  );
}

/* =========================================
   APPLICATIONS PAGE
========================================= */

function Applications() {
  const navigate = useNavigate();
  const { user } = useAuth();

  const {
    data: applicationsData,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useApplications();

  const deleteApplication = useDeleteApplication();
  const updateStatus = useUpdateApplicationStatus();

  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [sortOrder, setSortOrder] = useState("NEWEST");
  const [currentPage, setCurrentPage] = useState(1);
  const [editingApplication, setEditingApplication] = useState(null);
  const [deletingApplication, setDeletingApplication] = useState(null);
  const [deleteError, setDeleteError] = useState("");

  const applications = Array.isArray(applicationsData)
    ? applicationsData
    : applicationsData?.content || [];

  const filteredApplications = useMemo(() => {
    const search = searchTerm.trim().toLowerCase();

    return [...applications]
      .filter((application) => {
        const matchesSearch =
          !search ||
          application.jobTitle?.toLowerCase().includes(search) ||
          application.companyName?.toLowerCase().includes(search) ||
          application.location?.toLowerCase().includes(search);

        const matchesStatus =
          statusFilter === "ALL" || application.status === statusFilter;

        return matchesSearch && matchesStatus;
      })
      .sort((a, b) => {
        if (sortOrder === "OLDEST") {
          return new Date(a.createdAt) - new Date(b.createdAt);
        }

        if (sortOrder === "TITLE") {
          return (a.jobTitle || "").localeCompare(b.jobTitle || "");
        }

        return new Date(b.createdAt) - new Date(a.createdAt);
      });
  }, [applications, searchTerm, statusFilter, sortOrder]);

  const totalPages = Math.max(
    1,
    Math.ceil(filteredApplications.length / PAGE_SIZE),
  );

  const paginatedApplications = useMemo(() => {
    const startIndex = (currentPage - 1) * PAGE_SIZE;

    return filteredApplications.slice(startIndex, startIndex + PAGE_SIZE);
  }, [filteredApplications, currentPage]);

  const startItem =
    filteredApplications.length === 0 ? 0 : (currentPage - 1) * PAGE_SIZE + 1;

  const endItem = Math.min(
    currentPage * PAGE_SIZE,
    filteredApplications.length,
  );

  useEffect(() => {
    setCurrentPage(1);
  }, [searchTerm, statusFilter, sortOrder]);

  useEffect(() => {
    if (currentPage > totalPages) {
      setCurrentPage(totalPages);
    }
  }, [currentPage, totalPages]);

  const handlePageChange = (page) => {
    if (page < 1 || page > totalPages) return;

    setCurrentPage(page);
  };

  const handleStatusChange = (application, status) => {
    if (!user?.id || application.status === status) return;

    updateStatus.mutate({
      applicationId: application.id,
      userId: user.id,
      status,
    });
  };

  const openDeleteConfirmation = (application) => {
    setDeleteError("");
    setDeletingApplication(application);
  };

  const closeDeleteConfirmation = () => {
    if (deleteApplication.isPending) return;

    setDeletingApplication(null);
    setDeleteError("");
  };

  const confirmDelete = async () => {
    if (!deletingApplication || !user?.id) return;

    setDeleteError("");

    try {
      await deleteApplication.mutateAsync({
        applicationId: deletingApplication.id,
        userId: user.id,
      });

      setDeletingApplication(null);
    } catch (err) {
      setDeleteError(
        err.response?.data?.message ||
          "Unable to delete this application. Please try again.",
      );
    }
  };

  const clearFilters = () => {
    setSearchTerm("");
    setStatusFilter("ALL");
    setSortOrder("NEWEST");
  };

  const handleViewDetails = (applicationId) => {
    navigate(`/applications/${applicationId}`);
  };

  return (
    <DashboardLayout>
      <div className="applications-page">
        {/* PAGE HEADER */}

        <header className="applications-page__header" data-reveal>
          <div>
            <p className="dashboard-eyebrow">JOB SEARCH WORKSPACE</p>
            <h1>Applications</h1>
            <p className="applications-page__description">
              Manage and track every job application in one place.
            </p>
          </div>

          <div className="applications-page__total">
            <span>Total Applications</span>
            <strong>{applications.length}</strong>
          </div>
        </header>

        {/* SEARCH AND FILTER TOOLBAR */}

        <section className="applications-toolbar" data-reveal>
          <div className="applications-search">
            <Search size={17} />

            <input
              type="search"
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              placeholder="Search job title, company or location..."
              aria-label="Search applications"
            />

            {searchTerm && (
              <button
                type="button"
                onClick={() => setSearchTerm("")}
                aria-label="Clear search"
              >
                <X size={15} />
              </button>
            )}
          </div>

          <div className="applications-toolbar__filters">
            <div className="applications-filter">
              <SlidersHorizontal size={15} />

              <CustomDropdown
                value={statusFilter}
                options={FILTER_OPTIONS}
                onChange={setStatusFilter}
                ariaLabel="Filter by application status"
                className="applications-dropdown--filter"
              />
            </div>

            <div className="applications-filter">
              <ArrowUpDown size={15} />

              <CustomDropdown
                value={sortOrder}
                options={SORT_OPTIONS}
                onChange={setSortOrder}
                ariaLabel="Sort applications"
                className="applications-dropdown--filter"
              />
            </div>
          </div>
        </section>

        {/* RESULTS HEADING */}

        <div className="applications-results-heading" data-reveal>
          <div>
            <h2>Your Applications</h2>
            <p>
              Showing {startItem}–{endItem} of {filteredApplications.length}{" "}
              applications
            </p>
          </div>

          {(searchTerm || statusFilter !== "ALL" || sortOrder !== "NEWEST") && (
            <button
              type="button"
              className="applications-clear-button"
              onClick={clearFilters}
            >
              <X size={14} />
              Clear filters
            </button>
          )}
        </div>

        {/* PAGE STATES */}

        {isLoading ? (
          <div className="applications-state" data-reveal>
            <LoaderCircle className="applications-spin" size={28} />
            <p>Loading your applications...</p>
          </div>
        ) : isError ? (
          <div
            className="applications-state applications-state--error"
            data-reveal
          >
            <AlertCircle size={30} />
            <h3>Couldn't load applications</h3>
            <p>
              {error?.response?.data?.message ||
                "Something went wrong while loading your applications."}
            </p>

            <button
              type="button"
              onClick={() => refetch()}
              disabled={isFetching}
            >
              <RefreshCw
                size={15}
                className={isFetching ? "applications-spin" : ""}
              />
              Try again
            </button>
          </div>
        ) : filteredApplications.length === 0 ? (
          <div
            className="applications-state applications-state--empty"
            data-reveal
          >
            <div className="applications-state__icon">
              <BriefcaseBusiness size={28} />
            </div>

            <h3>
              {applications.length === 0
                ? "No applications yet"
                : "No matching applications"}
            </h3>

            <p>
              {applications.length === 0
                ? "Your job applications will appear here when you add them."
                : "Try changing your search or filters to find an application."}
            </p>

            {applications.length > 0 && (
              <button type="button" onClick={clearFilters}>
                Clear filters
              </button>
            )}
          </div>
        ) : (
          <>
            {/* APPLICATION CARDS */}

            <section
              key={`applications-page-${currentPage}`}
              className="applications-list"
              data-reveal-stagger
            >
              {paginatedApplications.map((application, index) => (
                <article
                  className="applications-card"
                  key={application.id}
                  style={{ "--jt-index": index }}
                >
                  <div className="applications-card__main">
                    <div className="applications-card__identity">
                      <div className="applications-card__icon">
                        <BriefcaseBusiness size={20} />
                      </div>

                      <div className="applications-card__title">
                        <h3>{application.jobTitle}</h3>
                        <p>
                          {application.companyName || "Company not specified"}
                        </p>
                      </div>
                    </div>

                    <div className="applications-card__details">
                      <span>
                        <MapPin size={14} />
                        {application.location || "Location not specified"}
                      </span>

                      <span>
                        <CalendarDays size={14} />
                        Applied: {formatDate(application.appliedAt)}
                      </span>

                      <span>
                        {formatSalary(
                          application.salaryMin,
                          application.salaryMax,
                        )}
                      </span>
                    </div>
                  </div>

                  <div className="applications-card__actions">
                    <label className="applications-status">
                      <span>Status</span>

                      <CustomDropdown
                        value={application.status}
                        options={STATUS_OPTIONS}
                        onChange={(status) =>
                          handleStatusChange(application, status)
                        }
                        ariaLabel={`Change status for ${application.jobTitle}`}
                        className="applications-dropdown--status"
                        disabled={updateStatus.isPending}
                      />
                    </label>

                    <div className="applications-card__buttons">
                      <button
                        type="button"
                        className="applications-icon-button"
                        onClick={() => handleViewDetails(application.id)}
                        aria-label={`View details for ${application.jobTitle}`}
                        title="View application details"
                      >
                        <Eye size={16} />
                      </button>

                      {application.jobUrl && (
                        <a
                          className="applications-icon-button"
                          href={application.jobUrl}
                          target="_blank"
                          rel="noopener noreferrer"
                          aria-label="Open job posting"
                          title="Open job posting"
                        >
                          <ExternalLink size={16} />
                        </a>
                      )}

                      <button
                        type="button"
                        className="applications-icon-button"
                        onClick={() => setEditingApplication(application)}
                        aria-label={`Edit ${application.jobTitle}`}
                        title="Edit application"
                      >
                        <Pencil size={16} />
                      </button>

                      <button
                        type="button"
                        className="applications-icon-button applications-icon-button--delete"
                        onClick={() => openDeleteConfirmation(application)}
                        aria-label={`Delete ${application.jobTitle}`}
                        title="Delete application"
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </section>

            <ApplicationsPagination
              currentPage={currentPage}
              totalPages={totalPages}
              onPageChange={handlePageChange}
            />
          </>
        )}

        {/* EDIT MODAL */}

        {editingApplication && (
          <EditApplicationModal
            application={editingApplication}
            onClose={() => setEditingApplication(null)}
          />
        )}

        {/* DELETE CONFIRMATION */}

        {deletingApplication && (
          <DeleteApplicationModal
            application={deletingApplication}
            onClose={closeDeleteConfirmation}
            onConfirm={confirmDelete}
            isDeleting={deleteApplication.isPending}
            error={deleteError}
          />
        )}
      </div>
    </DashboardLayout>
  );
}

export default Applications;
