import {
  BriefcaseBusiness,
  MapPin,
  CalendarDays,
  AlertCircle,
  ExternalLink,
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  LoaderCircle,
  Search,
  SlidersHorizontal,
  X,
} from "lucide-react";
// NEW: Render interview modals outside the dashboard layout
import { createPortal } from "react-dom";
import { useEffect, useMemo, useRef, useState } from "react";

import { useAuth } from "../../context/AuthContext";
import { useApplications } from "../../hooks/useApplications";
import { useUpdateApplicationStatus } from "../../hooks/useUpdateApplicationStatus";

import InterviewActions from "./InterviewActions";
import ScheduleInterviewModal from "./ScheduleInterviewModal";
import ApplicationInterviewsModal from "./ApplicationInterviewsModal";

import "../../styles/dashboard/RecentApplications.css";
import "../../styles/dashboard/InterviewActions.css";
import "../../styles/dashboard/ScheduleInterviewModal.css";
import "../../styles/dashboard/ApplicationInterviewsModal.css";

const statusOptions = ["APPLIED", "INTERVIEW", "OFFER", "REJECTED"];

const sortOptions = [
  { value: "newest", label: "Newest first" },
  { value: "oldest", label: "Oldest first" },
  { value: "title", label: "Job title A–Z" },
];

function formatDate(date) {
  if (!date) return "Not specified";

  return new Date(`${date}T00:00:00`).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function formatSalary(min, max) {
  if (min == null && max == null) return "Salary not specified";

  const format = (value) =>
    new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: "INR",
      maximumFractionDigits: 0,
    }).format(value);

  if (min != null && max != null) {
    return `${format(min)} - ${format(max)}`;
  }

  return min != null ? `From ${format(min)}` : `Up to ${format(max)}`;
}

function StatusDropdown({ status, onChange, disabled }) {
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const handleSelect = (newStatus) => {
    setIsOpen(false);

    if (newStatus !== status) {
      onChange(newStatus);
    }
  };

  return (
    <div className="status-dropdown" ref={dropdownRef}>
      <button
        type="button"
        className={`status-dropdown__trigger status-dropdown__trigger--${status.toLowerCase()}`}
        onClick={() => setIsOpen((previous) => !previous)}
        disabled={disabled}
        aria-haspopup="menu"
        aria-expanded={isOpen}
      >
        <span className="status-dropdown__current">
          <span
            className={`status-dropdown__dot status-dropdown__dot--${status.toLowerCase()}`}
          />
          {status}
        </span>

        {disabled ? (
          <LoaderCircle size={15} className="status-dropdown__loader" />
        ) : (
          <ChevronDown
            size={16}
            className={`status-dropdown__chevron ${
              isOpen ? "status-dropdown__chevron--open" : ""
            }`}
          />
        )}
      </button>

      {isOpen && (
        <div className="status-dropdown__menu" role="menu">
          <p className="status-dropdown__label">UPDATE STATUS</p>

          {statusOptions.map((option) => (
            <button
              type="button"
              role="menuitemradio"
              aria-checked={status === option}
              key={option}
              className={`status-dropdown__option ${
                status === option ? "status-dropdown__option--active" : ""
              }`}
              onClick={() => handleSelect(option)}
            >
              <span className="status-dropdown__option-left">
                <span
                  className={`status-dropdown__dot status-dropdown__dot--${option.toLowerCase()}`}
                />
                {option}
              </span>

              {status === option && <Check size={16} />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function FilterDropdown({ value, options, onChange, icon: Icon, ariaLabel }) {
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);

  const selectedOption = options.find((option) => option.value === value);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const handleSelect = (newValue) => {
    onChange(newValue);
    setIsOpen(false);
  };

  return (
    <div className="filter-dropdown" ref={dropdownRef}>
      <button
        type="button"
        className="filter-dropdown__trigger"
        onClick={() => setIsOpen((previous) => !previous)}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
      >
        {Icon && <Icon size={15} />}

        <span>{selectedOption?.label}</span>

        <ChevronDown
          size={15}
          className={`filter-dropdown__chevron ${
            isOpen ? "filter-dropdown__chevron--open" : ""
          }`}
        />
      </button>

      {isOpen && (
        <div className="filter-dropdown__menu" role="listbox">
          {options.map((option) => (
            <button
              key={option.value}
              type="button"
              role="option"
              aria-selected={value === option.value}
              className={`filter-dropdown__option ${
                value === option.value ? "filter-dropdown__option--active" : ""
              }`}
              onClick={() => handleSelect(option.value)}
            >
              <span>{option.label}</span>

              {value === option.value && <Check size={15} />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function RecentApplications() {
  const { user } = useAuth();

  const {
    data: applications = [],
    isLoading,
    isError,
    error,
    refetch,
  } = useApplications();

  const updateStatus = useUpdateApplicationStatus();

  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [sortBy, setSortBy] = useState("newest");

  const [currentPage, setCurrentPage] = useState(1);

  const [selectedInterviewApplication, setSelectedInterviewApplication] =
    useState(null);

  const [interviewModalType, setInterviewModalType] = useState(null);

  // FIX: Prevent background scrolling while an interview modal is open

  useEffect(() => {
    if (!interviewModalType) return;

    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [interviewModalType]);

  const ITEMS_PER_PAGE = 5;

  useEffect(() => {
    setCurrentPage(1);
  }, [searchTerm, statusFilter, sortBy]);

  const hasActiveFilters =
    searchTerm.trim() !== "" || statusFilter !== "ALL" || sortBy !== "newest";

  const filteredApplications = useMemo(() => {
    let result = [...applications];

    const search = searchTerm.trim().toLowerCase();

    if (search) {
      result = result.filter((application) => {
        const jobTitle = application.jobTitle?.toLowerCase() || "";
        const companyName = application.companyName?.toLowerCase() || "";

        return jobTitle.includes(search) || companyName.includes(search);
      });
    }

    if (statusFilter !== "ALL") {
      result = result.filter(
        (application) => application.status === statusFilter,
      );
    }

    result.sort((a, b) => {
      if (sortBy === "newest") {
        return (
          new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
        );
      }

      if (sortBy === "oldest") {
        return (
          new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
        );
      }

      if (sortBy === "title") {
        return (a.jobTitle || "").localeCompare(a.jobTitle || "", undefined, {
          sensitivity: "base",
        });
      }

      return 0;
    });

    return result;
  }, [applications, searchTerm, statusFilter, sortBy]);

  const totalPages = Math.ceil(filteredApplications.length / ITEMS_PER_PAGE);

  const displayedApplications = useMemo(() => {
    const startIndex = (currentPage - 1) * ITEMS_PER_PAGE;
    const endIndex = startIndex + ITEMS_PER_PAGE;

    return filteredApplications.slice(startIndex, endIndex);
  }, [filteredApplications, currentPage]);

  const handleStatusChange = async (applicationId, status) => {
    try {
      await updateStatus.mutateAsync({
        applicationId,
        userId: user.id,
        status,
      });
    } catch (error) {
      console.error("Unable to update application status:", error);
    }
  };

  const openScheduleInterview = (application) => {
    setSelectedInterviewApplication(application);
    setInterviewModalType("schedule");
  };

  const openInterviewHistory = (application) => {
    setSelectedInterviewApplication(application);
    setInterviewModalType("history");
  };

  const closeInterviewModal = () => {
    setInterviewModalType(null);
    setSelectedInterviewApplication(null);
  };

  const clearFilters = () => {
    setSearchTerm("");
    setStatusFilter("ALL");
    setSortBy("newest");
  };

  if (isLoading) {
    return (
      <section className="recent-applications">
        <div className="recent-applications__header">
          <div>
            <h2>Recent Applications</h2>
            <p>Your latest job opportunities.</p>
          </div>
        </div>

        <p className="recent-applications__message">Loading applications...</p>
      </section>
    );
  }

  if (isError) {
    return (
      <section className="recent-applications">
        <div className="recent-applications__header">
          <div>
            <h2>Recent Applications</h2>
            <p>Your latest job opportunities.</p>
          </div>
        </div>

        <div className="recent-applications__message" role="alert">
          <AlertCircle size={20} />
          <p>{error?.message || "Unable to load applications."}</p>
          <button type="button" onClick={() => refetch()}>
            Try Again
          </button>
        </div>
      </section>
    );
  }

  return (
    <section className="recent-applications">
      <div className="recent-applications__header">
        <div>
          <h2>Recent Applications</h2>
          <p>Your latest job opportunities.</p>
        </div>

        <span className="recent-applications__count">
          {applications.length} Total
        </span>
      </div>

      {applications.length > 0 && (
        <div className="recent-applications__toolbar">
          <div className="recent-applications__search">
            <Search size={17} />

            <input
              type="search"
              placeholder="Search job title or company..."
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              aria-label="Search applications"
            />

            {searchTerm && (
              <button
                type="button"
                onClick={() => setSearchTerm("")}
                aria-label="Clear search"
              >
                <X size={16} />
              </button>
            )}
          </div>

          <div className="recent-applications__filters">
            <FilterDropdown
              value={statusFilter}
              onChange={setStatusFilter}
              icon={SlidersHorizontal}
              ariaLabel="Filter by status"
              options={[
                { value: "ALL", label: "All statuses" },
                ...statusOptions.map((status) => ({
                  value: status,
                  label: status,
                })),
              ]}
            />

            <FilterDropdown
              value={sortBy}
              onChange={setSortBy}
              ariaLabel="Sort applications"
              options={sortOptions}
            />

            {hasActiveFilters && (
              <button
                type="button"
                className="recent-applications__clear"
                onClick={clearFilters}
              >
                <X size={14} />
                Clear
              </button>
            )}
          </div>
        </div>
      )}

      {applications.length === 0 ? (
        <div className="recent-applications__empty">
          <BriefcaseBusiness size={32} />
          <h3>No applications yet</h3>
          <p>Add your first job application to start tracking your progress.</p>
        </div>
      ) : displayedApplications.length === 0 ? (
        <div className="recent-applications__empty">
          <Search size={32} />
          <h3>No matching applications</h3>
          <p>Try changing your search or filter criteria.</p>

          <button
            type="button"
            className="recent-applications__reset"
            onClick={clearFilters}
          >
            Clear filters
          </button>
        </div>
      ) : (
        <>
          <div className="recent-applications__results">
            Showing {displayedApplications.length} of {applications.length}{" "}
            applications
          </div>

          <div className="recent-applications__list">
            {displayedApplications.map((application) => (
              <article className="recent-application-card" key={application.id}>
                <div className="recent-application-card__main">
                  <div className="recent-application-card__icon">
                    <BriefcaseBusiness size={21} />
                  </div>

                  <div className="recent-application-card__details">
                    <h3>{application.jobTitle}</h3>

                    <p className="recent-application-card__company">
                      {application.companyName || "Company not specified"}
                    </p>

                    <div className="recent-application-card__metadata">
                      {application.location && (
                        <span>
                          <MapPin size={14} />
                          {application.location}
                        </span>
                      )}

                      {application.jobType && (
                        <span>{application.jobType}</span>
                      )}

                      <span>
                        <CalendarDays size={14} />
                        {formatDate(application.appliedAt)}
                      </span>
                    </div>

                    <p className="recent-application-card__salary">
                      {formatSalary(
                        application.salaryMin,
                        application.salaryMax,
                      )}
                    </p>
                  </div>
                </div>

                <div className="recent-application-card__actions">
                  <StatusDropdown
                    status={application.status}
                    onChange={(status) =>
                      handleStatusChange(application.id, status)
                    }
                    disabled={updateStatus.isPending}
                  />

                  {application.status === "INTERVIEW" && (
                    <InterviewActions
                      onSchedule={() => openScheduleInterview(application)}
                      onView={() => openInterviewHistory(application)}
                    />
                  )}

                  {application.jobUrl && (
                    <a
                      href={application.jobUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      aria-label={`Open job posting for ${application.jobTitle}`}
                      title="Open job posting"
                    >
                      <ExternalLink size={17} />
                    </a>
                  )}
                </div>
              </article>
            ))}
          </div>

          {totalPages > 1 && (
            <div className="recent-applications__pagination">
              <button
                onClick={() => setCurrentPage((prev) => Math.max(prev - 1, 1))}
                disabled={currentPage === 1}
                aria-label="Previous page"
              >
                <ChevronLeft size={20} />
              </button>

              <span>
                Page {currentPage} of {totalPages}
              </span>

              <button
                onClick={() =>
                  setCurrentPage((prev) => Math.min(prev + 1, totalPages))
                }
                disabled={currentPage === totalPages}
                aria-label="Next page"
              >
                <ChevronRight size={20} />
              </button>
            </div>
          )}
        </>
      )}

      {/* FIX: Schedule Interview modal */}

      {selectedInterviewApplication &&
        interviewModalType === "schedule" &&
        createPortal(
          <ScheduleInterviewModal
            application={selectedInterviewApplication}
            onClose={closeInterviewModal}
          />,
          document.body,
        )}

      {/* FIX: Interview History modal */}

      {/* FIX: Pass application ID and title correctly */}

      {selectedInterviewApplication &&
        interviewModalType === "history" &&
        createPortal(
          <ApplicationInterviewsModal
            applicationId={selectedInterviewApplication.id}
            applicationTitle={selectedInterviewApplication.jobTitle}
            onClose={closeInterviewModal}
          />,
          document.body,
        )}
    </section>
  );
}

export default RecentApplications;
