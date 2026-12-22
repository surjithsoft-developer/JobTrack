import { useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { useQuery } from "@tanstack/react-query";
import {
  CalendarDays,
  Clock3,
  Video,
  MapPin,
  RefreshCw,
  AlertCircle,
  CheckCircle2,
  XCircle,
  Trash2,
  ExternalLink,
  Search,
  ArrowUpDown,
  Eye,
  Pencil,
  X,
  Building2,
  UserRound,
  FileText,
  BriefcaseBusiness,
} from "lucide-react";

import DashboardLayout from "../../components/dashboard/DashboardLayout";
import EditInterviewModal from "../../components/dashboard/EditInterviewModal";
import { useAuth } from "../../context/AuthContext";
import { useUpdateInterviewStatus } from "../../hooks/useUpdateInterviewStatus";
import { useDeleteInterview } from "../../hooks/useDeleteInterview";
import interviewService from "../../services/interviewService";

import "../../styles/interviews/Interviews.css";
import "../../styles/dashboard/ScheduleInterviewModal.css";

const STATUS_OPTIONS = [
  { value: "ALL", label: "All interviews", icon: CalendarDays },
  { value: "SCHEDULED", label: "Scheduled", icon: Clock3 },
  { value: "COMPLETED", label: "Completed", icon: CheckCircle2 },
  { value: "CANCELLED", label: "Cancelled", icon: XCircle },
];

const STATUSES = ["SCHEDULED", "COMPLETED", "CANCELLED"];

const SORT_OPTIONS = [
  { value: "NEWEST", label: "Newest first" },
  { value: "OLDEST", label: "Oldest first" },
  { value: "UPCOMING", label: "Upcoming first" },
];

function formatDate(value) {
  if (!value) return "Date not specified";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "Date not specified";

  return date.toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function formatTime(value) {
  if (!value) return "Time not specified";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "Time not specified";

  return date.toLocaleTimeString("en-IN", {
    hour: "numeric",
    minute: "2-digit",
    hour12: true,
  });
}

function formatDateTime(value) {
  if (!value) return "Not specified";

  return `${formatDate(value)} at ${formatTime(value)}`;
}

function getCompanyName(interview) {
  return (
    interview.companyName ||
    interview.company?.name ||
    interview.application?.companyName ||
    interview.application?.company?.name ||
    "Company not specified"
  );
}

function getStatusLabel(status) {
  if (!status) return "Unknown";

  return status.charAt(0) + status.slice(1).toLowerCase();
}

/* =========================================
   COUNT-UP ANIMATION
========================================= */

function CountUp({ value }) {
  const [count, setCount] = useState(0);
  const elementRef = useRef(null);

  useEffect(() => {
    const element = elementRef.current;
    if (!element) return;

    const target = Number(value) || 0;
    const prefersReducedMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;

    let frameId;
    let observer;
    let cancelled = false;

    const animate = () => {
      if (prefersReducedMotion) {
        setCount(target);
        return;
      }

      const duration = 850;
      const startTime = performance.now();

      const update = (currentTime) => {
        if (cancelled) return;

        const progress = Math.min((currentTime - startTime) / duration, 1);
        const eased = 1 - Math.pow(1 - progress, 3);

        setCount(Math.round(target * eased));

        if (progress < 1) {
          frameId = requestAnimationFrame(update);
        }
      };

      frameId = requestAnimationFrame(update);
    };

    if (!("IntersectionObserver" in window)) {
      animate();

      return () => {
        cancelled = true;
        if (frameId) cancelAnimationFrame(frameId);
      };
    }

    observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          animate();
          observer.disconnect();
        }
      },
      { threshold: 0.3 },
    );

    observer.observe(element);

    return () => {
      cancelled = true;
      observer?.disconnect();

      if (frameId) {
        cancelAnimationFrame(frameId);
      }
    };
  }, [value]);

  return <span ref={elementRef}>{count}</span>;
}

/* =========================================
   INTERVIEWS PAGE
========================================= */

function Interviews() {
  const { user } = useAuth();

  const [activeFilter, setActiveFilter] = useState("ALL");
  const [searchTerm, setSearchTerm] = useState("");
  const [sortBy, setSortBy] = useState("UPCOMING");
  const [isSortOpen, setIsSortOpen] = useState(false);

  const sortDropdownRef = useRef(null);

  const [selectedInterview, setSelectedInterview] = useState(null);
  const [editingInterview, setEditingInterview] = useState(null);
  const [confirmation, setConfirmation] = useState(null);
  const [actionError, setActionError] = useState("");

  /*
   * IMPORTANT:
   * Mutation hooks must be declared before effects
   * that use their pending states.
   */
  const updateStatus = useUpdateInterviewStatus();
  const deleteInterview = useDeleteInterview();

  const isActionPending = updateStatus.isPending || deleteInterview.isPending;

  /* Fetch interviews */

  const {
    data: interviews = [],
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ["allInterviews", user?.id],
    queryFn: async () => {
      const results = await Promise.all(
        STATUSES.map((status) =>
          interviewService.getInterviewsByStatus(status),
        ),
      );

      const uniqueInterviews = new Map();

      results.flat().forEach((interview) => {
        if (interview?.id != null) {
          uniqueInterviews.set(interview.id, interview);
        }
      });

      return Array.from(uniqueInterviews.values());
    },
    enabled: Boolean(user?.id),
  });

  /* Close sort dropdown */

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (
        sortDropdownRef.current &&
        !sortDropdownRef.current.contains(event.target)
      ) {
        setIsSortOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsSortOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  /* Lock background scrolling while a modal is open */

  const isModalOpen = Boolean(selectedInterview || confirmation);

  useEffect(() => {
    if (!isModalOpen) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [isModalOpen]);

  /* Close the active modal with Escape */

  useEffect(() => {
    if (!isModalOpen) return;

    const handleModalEscape = (event) => {
      if (event.key !== "Escape") return;

      if (confirmation) {
        if (!isActionPending) {
          setConfirmation(null);
        }

        return;
      }

      setSelectedInterview(null);
    };

    document.addEventListener("keydown", handleModalEscape);

    return () => {
      document.removeEventListener("keydown", handleModalEscape);
    };
  }, [isModalOpen, confirmation, isActionPending]);

  /* Interview counts */

  const counts = useMemo(
    () => ({
      ALL: interviews.length,
      SCHEDULED: interviews.filter(
        (interview) => interview.status === "SCHEDULED",
      ).length,
      COMPLETED: interviews.filter(
        (interview) => interview.status === "COMPLETED",
      ).length,
      CANCELLED: interviews.filter(
        (interview) => interview.status === "CANCELLED",
      ).length,
    }),
    [interviews],
  );

  /* Filtering and sorting */

  const filteredInterviews = useMemo(() => {
    const normalizedSearch = searchTerm.trim().toLowerCase();

    const result = interviews.filter((interview) => {
      const matchesStatus =
        activeFilter === "ALL" || interview.status === activeFilter;

      const searchableText = [
        interview.jobTitle,
        getCompanyName(interview),
        interview.interviewRound,
        interview.interviewType,
        interview.interviewerName,
      ]
        .filter(Boolean)
        .join(" ")
        .toLowerCase();

      return (
        matchesStatus &&
        (!normalizedSearch || searchableText.includes(normalizedSearch))
      );
    });

    return result.sort((a, b) => {
      const dateA = new Date(a.scheduledAt || 0).getTime();
      const dateB = new Date(b.scheduledAt || 0).getTime();

      if (sortBy === "NEWEST") {
        const createdA = new Date(a.createdAt || a.scheduledAt || 0).getTime();

        const createdB = new Date(b.createdAt || b.scheduledAt || 0).getTime();

        return createdB - createdA;
      }

      if (sortBy === "OLDEST") {
        const createdA = new Date(a.createdAt || a.scheduledAt || 0).getTime();

        const createdB = new Date(b.createdAt || b.scheduledAt || 0).getTime();

        return createdA - createdB;
      }

      return dateA - dateB;
    });
  }, [interviews, activeFilter, searchTerm, sortBy]);

  /* Refresh */

  const handleRefresh = async () => {
    setActionError("");

    try {
      await refetch();
    } catch {
      setActionError("Unable to refresh interviews. Please try again.");
    }
  };

  /* Open details */

  const handleViewDetails = (interview) => {
    setIsSortOpen(false);
    setSelectedInterview(interview);
  };

  /* Confirmation */

  const openConfirmation = (interview, action) => {
    setActionError("");
    setConfirmation({ interview, action });
  };

  const handleConfirmedAction = async () => {
    if (!confirmation || isActionPending) return;

    const { interview, action } = confirmation;

    setActionError("");

    try {
      if (action === "DELETE") {
        await deleteInterview.mutateAsync({
          interviewId: interview.id,
          applicationId: interview.applicationId,
        });
      } else {
        await updateStatus.mutateAsync({
          interviewId: interview.id,
          applicationId: interview.applicationId,
          status: action,
        });
      }

      setConfirmation(null);

      if (selectedInterview?.id === interview.id) {
        setSelectedInterview(null);
      }
    } catch (err) {
      setConfirmation(null);

      setActionError(
        err.response?.data?.message ||
          `Unable to ${action.toLowerCase()} this interview. Please try again.`,
      );
    }
  };

  const confirmationContent = {
    COMPLETED: {
      title: "Mark interview as completed?",
      description:
        "This interview will be moved to your completed interview history.",
      button: "Mark Completed",
      icon: CheckCircle2,
      variant: "success",
    },
    CANCELLED: {
      title: "Cancel this interview?",
      description:
        "This interview will be marked as cancelled and kept in your history.",
      button: "Cancel Interview",
      icon: XCircle,
      variant: "warning",
    },
    DELETE: {
      title: "Delete this interview?",
      description:
        "This scheduled interview will be permanently deleted. This action cannot be undone.",
      button: "Delete Interview",
      icon: Trash2,
      variant: "danger",
    },
  };

  return (
    <DashboardLayout>
      <main className="interviews-page">
        {/* PAGE HEADER */}

        <header className="interviews-page__header" data-reveal>
          <div>
            <p className="dashboard-eyebrow">INTERVIEW WORKSPACE</p>

            <h1>Interviews</h1>

            <p>
              Track your interviews, manage schedules and review your progress.
            </p>
          </div>

          <div className="interviews-page__total">
            <CalendarDays size={18} />

            <span>
              <CountUp value={interviews.length} /> total interviews
            </span>
          </div>
        </header>

        {/* STATISTICS */}

        <section className="interviews-stats" data-reveal-stagger>
          {STATUS_OPTIONS.map((option) => {
            const Icon = option.icon;

            return (
              <button
                type="button"
                key={option.value}
                className={`interviews-stat ${
                  activeFilter === option.value ? "interviews-stat--active" : ""
                }`}
                onClick={() => setActiveFilter(option.value)}
                aria-pressed={activeFilter === option.value}
              >
                <span className="interviews-stat__top">
                  <span className="interviews-stat__icon">
                    <Icon size={17} />
                  </span>

                  <span className="interviews-stat__label">{option.label}</span>
                </span>

                <strong className="interviews-stat__value">
                  <CountUp value={counts[option.value]} />
                </strong>
              </button>
            );
          })}
        </section>

        {/* ACTION ERROR */}

        {actionError && (
          <div className="interviews-error" role="alert">
            <AlertCircle size={17} />

            <span>{actionError}</span>

            <button
              type="button"
              onClick={() => setActionError("")}
              aria-label="Dismiss error"
            >
              <X size={16} />
            </button>
          </div>
        )}

        {/* TOOLBAR */}

        <section className="interviews-toolbar" data-reveal>
          <div className="interviews-toolbar__search">
            <Search size={18} />

            <input
              type="search"
              placeholder="Search by job title or company..."
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              aria-label="Search interviews"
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

          <div className="interviews-toolbar__controls">
            <div className="interviews-sort" ref={sortDropdownRef}>
              <ArrowUpDown size={16} className="interviews-sort__icon" />

              <button
                type="button"
                className="interviews-sort__trigger"
                onClick={() => setIsSortOpen((open) => !open)}
                aria-label="Sort interviews"
                aria-haspopup="listbox"
                aria-expanded={isSortOpen}
              >
                <span>
                  {
                    SORT_OPTIONS.find((option) => option.value === sortBy)
                      ?.label
                  }
                </span>

                <span
                  className={`interviews-sort__chevron ${
                    isSortOpen ? "is-open" : ""
                  }`}
                />
              </button>

              {isSortOpen && (
                <div
                  className="interviews-sort__menu"
                  role="listbox"
                  aria-label="Sort interviews"
                >
                  {SORT_OPTIONS.map((option) => (
                    <button
                      type="button"
                      role="option"
                      aria-selected={sortBy === option.value}
                      key={option.value}
                      className={`interviews-sort__option ${
                        sortBy === option.value ? "is-selected" : ""
                      }`}
                      onClick={() => {
                        setSortBy(option.value);
                        setIsSortOpen(false);
                      }}
                    >
                      <span>{option.label}</span>

                      {sortBy === option.value && <CheckCircle2 size={15} />}
                    </button>
                  ))}
                </div>
              )}
            </div>

            <button
              type="button"
              className="interviews-refresh"
              onClick={handleRefresh}
              disabled={isFetching}
            >
              <RefreshCw
                size={16}
                className={isFetching ? "interviews-spin" : ""}
              />

              {isFetching ? "Refreshing..." : "Refresh"}
            </button>
          </div>
        </section>

        {/* LIST HEADING */}

        <div className="interviews-list-header" data-reveal>
          <div>
            <h2>
              {
                STATUS_OPTIONS.find((option) => option.value === activeFilter)
                  ?.label
              }
            </h2>

            <p>
              Showing {filteredInterviews.length} of {interviews.length}{" "}
              interviews
            </p>
          </div>
        </div>

        {/* LOADING / ERROR / EMPTY / LIST */}

        {isLoading ? (
          <div className="interviews-state">
            <RefreshCw size={26} className="interviews-spin" />

            <h3>Loading interviews</h3>

            <p>Please wait while we fetch your interviews.</p>
          </div>
        ) : isError ? (
          <div className="interviews-state interviews-state--error">
            <AlertCircle size={30} />

            <h3>Couldn't load interviews</h3>

            <p>
              {error?.response?.data?.message ||
                error?.message ||
                "Please try again."}
            </p>

            <button type="button" onClick={handleRefresh}>
              Try again
            </button>
          </div>
        ) : filteredInterviews.length === 0 ? (
          <div className="interviews-state">
            <CalendarDays size={32} />

            <h3>
              {searchTerm ? "No matching interviews" : "No interviews found"}
            </h3>

            <p>
              {searchTerm
                ? "Try another job title or company name."
                : activeFilter === "ALL"
                  ? "Your interviews will appear here when you schedule them."
                  : `There are no ${activeFilter.toLowerCase()} interviews.`}
            </p>

            {searchTerm && (
              <button type="button" onClick={() => setSearchTerm("")}>
                Clear search
              </button>
            )}
          </div>
        ) : (
          <section
            className="interviews-list"
            key={`${activeFilter}-${searchTerm}-${sortBy}`}
          >
            {filteredInterviews.map((interview, index) => (
              <article
                className="interview-item"
                key={interview.id}
                style={{
                  "--interview-item-index": index,
                }}
              >
                <div className="interview-item__date">
                  <CalendarDays size={19} />

                  <div>
                    <strong>{formatDate(interview.scheduledAt)}</strong>

                    <span>{formatTime(interview.scheduledAt)}</span>
                  </div>
                </div>

                <div className="interview-item__content">
                  <div className="interview-item__heading">
                    <div className="interview-item__title">
                      <h3>{interview.jobTitle || "Interview"}</h3>

                      <p>
                        <Building2 size={14} />
                        {getCompanyName(interview)}
                      </p>
                    </div>

                    <span
                      className={`interview-status interview-status--${interview.status?.toLowerCase()}`}
                    >
                      {getStatusLabel(interview.status)}
                    </span>
                  </div>

                  <div className="interview-item__metadata">
                    <span>
                      <BriefcaseBusiness size={15} />
                      {interview.interviewRound || "Interview"}
                    </span>

                    {interview.interviewType && (
                      <span>{interview.interviewType}</span>
                    )}

                    {interview.durationMinutes && (
                      <span>
                        <Clock3 size={15} />
                        {interview.durationMinutes} min
                      </span>
                    )}

                    {interview.location && (
                      <span>
                        <MapPin size={15} />
                        {interview.location}
                      </span>
                    )}

                    {interview.meetingLink && (
                      <a
                        href={interview.meetingLink}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        <Video size={15} />
                        Join meeting
                        <ExternalLink size={13} />
                      </a>
                    )}
                  </div>

                  {interview.interviewerName && (
                    <p className="interview-item__interviewer">
                      <UserRound size={14} />
                      Interviewer: {interview.interviewerName}
                    </p>
                  )}

                  <div className="interview-item__actions">
                    <button
                      type="button"
                      className="interview-action--details"
                      onClick={() => handleViewDetails(interview)}
                    >
                      <Eye size={15} />
                      View Details
                    </button>

                    {interview.status === "SCHEDULED" && (
                      <>
                        <button
                          type="button"
                          onClick={() => setEditingInterview(interview)}
                        >
                          <Pencil size={15} />
                          Edit
                        </button>

                        <button
                          type="button"
                          className="interview-action--complete"
                          onClick={() =>
                            openConfirmation(interview, "COMPLETED")
                          }
                        >
                          <CheckCircle2 size={15} />
                          Complete
                        </button>

                        <button
                          type="button"
                          className="interview-action--cancel"
                          onClick={() =>
                            openConfirmation(interview, "CANCELLED")
                          }
                        >
                          <XCircle size={15} />
                          Cancel
                        </button>

                        <button
                          type="button"
                          className="interview-action--delete"
                          onClick={() => openConfirmation(interview, "DELETE")}
                        >
                          <Trash2 size={15} />
                          Delete
                        </button>
                      </>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </section>
        )}
      </main>

      {/* DETAILS MODAL */}

      {selectedInterview &&
        createPortal(
          <div
            className="interview-modal-overlay"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                setSelectedInterview(null);
              }
            }}
          >
            <section
              className="interview-detail-modal"
              role="dialog"
              aria-modal="true"
              aria-labelledby="interview-detail-title"
            >
              <header className="interview-modal__header">
                <div>
                  <span className="interview-modal__eyebrow">
                    INTERVIEW DETAILS
                  </span>

                  <h2 id="interview-detail-title">
                    {selectedInterview.jobTitle || "Interview"}
                  </h2>

                  <p>{getCompanyName(selectedInterview)}</p>
                </div>

                <button
                  type="button"
                  onClick={() => setSelectedInterview(null)}
                  aria-label="Close details"
                >
                  <X size={20} />
                </button>
              </header>

              <div className="interview-detail-modal__body">
                <div className="interview-detail-modal__status">
                  <span>Status</span>

                  <span
                    className={`interview-status interview-status--${selectedInterview.status?.toLowerCase()}`}
                  >
                    {getStatusLabel(selectedInterview.status)}
                  </span>
                </div>

                <div className="interview-detail-grid">
                  <DetailItem
                    icon={<CalendarDays />}
                    label="Date"
                    value={formatDate(selectedInterview.scheduledAt)}
                  />

                  <DetailItem
                    icon={<Clock3 />}
                    label="Time"
                    value={formatTime(selectedInterview.scheduledAt)}
                  />

                  <DetailItem
                    icon={<BriefcaseBusiness />}
                    label="Interview round"
                    value={selectedInterview.interviewRound}
                  />

                  <DetailItem
                    icon={<Video />}
                    label="Interview type"
                    value={selectedInterview.interviewType}
                  />

                  <DetailItem
                    icon={<Clock3 />}
                    label="Duration"
                    value={
                      selectedInterview.durationMinutes
                        ? `${selectedInterview.durationMinutes} minutes`
                        : null
                    }
                  />

                  <DetailItem
                    icon={<UserRound />}
                    label="Interviewer"
                    value={selectedInterview.interviewerName}
                  />

                  <DetailItem
                    icon={<MapPin />}
                    label="Location"
                    value={selectedInterview.location}
                  />

                  <DetailItem
                    icon={<Building2 />}
                    label="Company"
                    value={getCompanyName(selectedInterview)}
                  />
                </div>

                <div className="interview-detail-block">
                  <h3>
                    <Video size={16} />
                    Meeting link
                  </h3>

                  {selectedInterview.meetingLink ? (
                    <a
                      href={selectedInterview.meetingLink}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      {selectedInterview.meetingLink}
                      <ExternalLink size={14} />
                    </a>
                  ) : (
                    <p>Not provided</p>
                  )}
                </div>

                <div className="interview-detail-block">
                  <h3>
                    <FileText size={16} />
                    Notes
                  </h3>

                  <p className="interview-detail-notes">
                    {selectedInterview.notes || "No notes added."}
                  </p>
                </div>

                {selectedInterview.applicationId && (
                  <div className="interview-detail-block">
                    <h3>Application reference</h3>

                    <p>Application #{selectedInterview.applicationId}</p>
                  </div>
                )}
              </div>

              <footer className="interview-modal__footer">
                <button
                  type="button"
                  className="interview-modal__secondary"
                  onClick={() => setSelectedInterview(null)}
                >
                  Close
                </button>

                {selectedInterview.status === "SCHEDULED" && (
                  <button
                    type="button"
                    className="interview-modal__primary"
                    onClick={() => {
                      setEditingInterview(selectedInterview);
                      setSelectedInterview(null);
                    }}
                  >
                    <Pencil size={15} />
                    Edit Interview
                  </button>
                )}
              </footer>
            </section>
          </div>,
          document.body,
        )}

      {/* EDIT INTERVIEW MODAL */}

      {editingInterview && (
        <EditInterviewModal
          interview={editingInterview}
          applicationId={editingInterview.applicationId}
          onClose={() => setEditingInterview(null)}
        />
      )}

      {/* CONFIRMATION MODAL */}

      {confirmation &&
        createPortal(
          (() => {
            const config = confirmationContent[confirmation.action];
            const Icon = config.icon;

            return (
              <div
                className="interview-modal-overlay"
                onMouseDown={(event) => {
                  if (
                    event.target === event.currentTarget &&
                    !isActionPending
                  ) {
                    setConfirmation(null);
                  }
                }}
              >
                <section
                  className="interview-confirm-modal"
                  role="alertdialog"
                  aria-modal="true"
                  aria-labelledby="interview-confirm-title"
                  aria-describedby="interview-confirm-description"
                >
                  <div
                    className={`interview-confirm-modal__icon interview-confirm-modal__icon--${config.variant}`}
                  >
                    <Icon size={25} />
                  </div>

                  <h2 id="interview-confirm-title">{config.title}</h2>

                  <p id="interview-confirm-description">{config.description}</p>

                  <div className="interview-confirm-modal__target">
                    <strong>
                      {confirmation.interview.jobTitle || "Interview"}
                    </strong>

                    <span>{getCompanyName(confirmation.interview)}</span>

                    <span>
                      {formatDateTime(confirmation.interview.scheduledAt)}
                    </span>
                  </div>

                  <div className="interview-confirm-modal__actions">
                    <button
                      type="button"
                      className="interview-confirm-modal__keep"
                      onClick={() => setConfirmation(null)}
                      disabled={isActionPending}
                    >
                      Go Back
                    </button>

                    <button
                      type="button"
                      className={`interview-confirm-modal__submit interview-confirm-modal__submit--${config.variant}`}
                      onClick={handleConfirmedAction}
                      disabled={isActionPending}
                    >
                      {isActionPending ? (
                        <>
                          <RefreshCw size={15} className="interviews-spin" />
                          Processing...
                        </>
                      ) : (
                        <>
                          <Icon size={15} />
                          {config.button}
                        </>
                      )}
                    </button>
                  </div>
                </section>
              </div>
            );
          })(),
          document.body,
        )}
    </DashboardLayout>
  );
}

/* =========================================
   INTERVIEW DETAIL ITEM
========================================= */

function DetailItem({ icon, label, value }) {
  return (
    <div className="interview-detail-item">
      <span className="interview-detail-item__icon">{icon}</span>

      <div>
        <span>{label}</span>

        <strong>{value || "Not provided"}</strong>
      </div>
    </div>
  );
}

export default Interviews;
