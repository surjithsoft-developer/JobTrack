import { useEffect, useState } from "react";
import { createPortal } from "react-dom";

import {
  X,
  CalendarDays,
  Clock3,
  Video,
  MapPin,
  UserRound,
  FileText,
  ExternalLink,
  AlertCircle,
  RefreshCw,
  Pencil,
  Trash2,
  AlertTriangle,
  LoaderCircle,
  CheckCircle2,
  Ban,
} from "lucide-react";

import { useApplicationInterviews } from "../../hooks/useApplicationInterviews";
import { useDeleteInterview } from "../../hooks/useDeleteInterview";
import { useUpdateInterviewStatus } from "../../hooks/useUpdateInterviewStatus";

import EditInterviewModal from "./EditInterviewModal";

function formatDateTime(value) {
  if (!value) return "Not scheduled";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "Invalid date";

  return date.toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

function formatStatus(status) {
  if (!status) return "Unknown";

  return String(status)
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/\b\w/g, (character) => character.toUpperCase());
}

function ApplicationInterviewsModal({
  applicationId,
  applicationTitle = "this application",
  onClose,
}) {
  const [selectedInterview, setSelectedInterview] = useState(null);
  const [interviewToDelete, setInterviewToDelete] = useState(null);
  const [interviewToUpdateStatus, setInterviewToUpdateStatus] = useState(null);

  const validApplicationId = Number(applicationId);

  const hasValidApplicationId =
    Number.isInteger(validApplicationId) && validApplicationId > 0;

  const {
    data: interviews = [],
    isLoading,
    isError,
    refetch,
    isFetching,
  } = useApplicationInterviews(
    hasValidApplicationId ? validApplicationId : null,
  );

  const {
    mutate: deleteInterview,
    isPending: isDeleting,
    error: deleteError,
  } = useDeleteInterview();

  const {
    mutate: updateInterviewStatus,
    isPending: isUpdatingStatus,
    error: statusUpdateError,
  } = useUpdateInterviewStatus();

  // Prevent background page scrolling while the history modal is open.
  useEffect(() => {
    const body = document.body;
    const previousOverflow = body.style.overflow;

    body.style.overflow = "hidden";

    return () => {
      body.style.overflow = previousOverflow;
    };
  }, []);

  const handleCloseModal = () => {
    if (isDeleting || isUpdatingStatus) return;

    setSelectedInterview(null);
    setInterviewToDelete(null);
    setInterviewToUpdateStatus(null);

    onClose?.();
  };

  // Edit interview
  const handleEdit = (interview) => {
    setSelectedInterview(interview);
  };

  const handleCloseEdit = () => {
    setSelectedInterview(null);
  };

  // Delete interview
  const handleDeleteClick = (interview) => {
    setInterviewToDelete(interview);
  };

  const handleCancelDelete = () => {
    if (isDeleting) return;

    setInterviewToDelete(null);
  };

  const handleConfirmDelete = () => {
    if (!interviewToDelete || isDeleting || !hasValidApplicationId) return;

    deleteInterview(
      {
        interviewId: interviewToDelete.id,
        applicationId: validApplicationId,
      },
      {
        onSuccess: () => {
          setInterviewToDelete(null);
        },
      },
    );
  };

  // Update interview status
  const handleStatusClick = (interview, status) => {
    setInterviewToUpdateStatus({
      ...interview,
      newStatus: status,
    });
  };

  const handleCancelStatusUpdate = () => {
    if (isUpdatingStatus) return;

    setInterviewToUpdateStatus(null);
  };

  const handleConfirmStatusUpdate = () => {
    if (
      !interviewToUpdateStatus ||
      isUpdatingStatus ||
      !hasValidApplicationId
    ) {
      return;
    }

    updateInterviewStatus(
      {
        interviewId: interviewToUpdateStatus.id,
        applicationId: validApplicationId,
        status: interviewToUpdateStatus.newStatus,
      },
      {
        onSuccess: () => {
          setInterviewToUpdateStatus(null);
        },
      },
    );
  };

  const handleOverlayMouseDown = (event, closeHandler) => {
    if (event.target === event.currentTarget) {
      closeHandler();
    }
  };

  return (
    <>
      {/* Interview History Modal */}
      {createPortal(
        <div
          className="application-interviews-overlay"
          onMouseDown={(event) =>
            handleOverlayMouseDown(event, handleCloseModal)
          }
        >
          <section
            className="application-interviews-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="application-interviews-title"
            onMouseDown={(event) => event.stopPropagation()}
          >
            <header className="application-interviews-modal__header">
              <div>
                <div className="application-interviews-modal__icon">
                  <CalendarDays size={21} />
                </div>

                <h2 id="application-interviews-title">Interview History</h2>

                <p>
                  Interviews for <strong>{applicationTitle}</strong>
                </p>
              </div>

              <button
                type="button"
                className="application-interviews-modal__close"
                onClick={handleCloseModal}
                disabled={isDeleting || isUpdatingStatus}
                aria-label="Close interview history"
              >
                <X size={19} />
              </button>
            </header>

            <div className="application-interviews-modal__body">
              {!hasValidApplicationId && (
                <div className="application-interviews-state">
                  <AlertCircle size={30} />
                  <h3>Invalid application</h3>
                  <p>Unable to identify this application.</p>
                </div>
              )}

              {hasValidApplicationId && isLoading && (
                <div className="application-interviews-state">
                  <div className="application-interviews-spinner" />
                  <p>Loading interview history...</p>
                </div>
              )}

              {hasValidApplicationId && isError && !isLoading && (
                <div className="application-interviews-state">
                  <AlertCircle size={30} />

                  <h3>Unable to load interviews</h3>

                  <p>Something went wrong while fetching interview history.</p>

                  <button
                    type="button"
                    onClick={() => refetch()}
                    disabled={isFetching}
                  >
                    <RefreshCw size={15} />
                    Try again
                  </button>
                </div>
              )}

              {hasValidApplicationId &&
                !isLoading &&
                !isError &&
                interviews.length === 0 && (
                  <div className="application-interviews-state">
                    <CalendarDays size={34} />

                    <h3>No interviews yet</h3>

                    <p>
                      Scheduled interviews for this application will appear
                      here.
                    </p>
                  </div>
                )}

              {hasValidApplicationId &&
                !isLoading &&
                !isError &&
                interviews.length > 0 && (
                  <div className="application-interviews-list">
                    {interviews.map((interview) => {
                      const status = String(
                        interview.status || "UNKNOWN",
                      ).toUpperCase();

                      const isScheduled = status === "SCHEDULED";

                      return (
                        <article
                          className="application-interview-card"
                          key={interview.id}
                        >
                          <div className="application-interview-card__top">
                            <div>
                              <h3>
                                {interview.interviewRound ||
                                  interview.interviewType ||
                                  "Interview"}
                              </h3>

                              <p>
                                {interview.interviewType
                                  ? formatStatus(interview.interviewType)
                                  : "Interview"}
                              </p>
                            </div>

                            <span
                              className={`application-interview-card__status application-interview-card__status--${status.toLowerCase()}`}
                            >
                              {formatStatus(status)}
                            </span>
                          </div>

                          <div className="application-interview-card__details">
                            <div>
                              <CalendarDays size={16} />
                              <span>
                                {formatDateTime(interview.scheduledAt)}
                              </span>
                            </div>

                            {interview.durationMinutes && (
                              <div>
                                <Clock3 size={16} />
                                <span>{interview.durationMinutes} minutes</span>
                              </div>
                            )}

                            {interview.interviewerName && (
                              <div>
                                <UserRound size={16} />
                                <span>{interview.interviewerName}</span>
                              </div>
                            )}

                            {interview.location && (
                              <div>
                                <MapPin size={16} />
                                <span>{interview.location}</span>
                              </div>
                            )}
                          </div>

                          {interview.notes && (
                            <div className="application-interview-card__notes">
                              <FileText size={15} />
                              <p>{interview.notes}</p>
                            </div>
                          )}

                          {interview.meetingLink && (
                            <a
                              className="application-interview-card__meeting"
                              href={interview.meetingLink}
                              target="_blank"
                              rel="noopener noreferrer"
                            >
                              <Video size={16} />
                              Join meeting
                              <ExternalLink size={14} />
                            </a>
                          )}

                          {isScheduled && (
                            <div className="application-interview-card__actions">
                              <button
                                type="button"
                                onClick={() => handleEdit(interview)}
                              >
                                <Pencil size={15} />
                                Edit
                              </button>

                              <button
                                type="button"
                                onClick={() =>
                                  handleStatusClick(interview, "COMPLETED")
                                }
                              >
                                <CheckCircle2 size={15} />
                                Complete
                              </button>

                              <button
                                type="button"
                                onClick={() =>
                                  handleStatusClick(interview, "CANCELLED")
                                }
                              >
                                <Ban size={15} />
                                Cancel Interview
                              </button>

                              <button
                                type="button"
                                className="application-interview-card__delete"
                                onClick={() => handleDeleteClick(interview)}
                              >
                                <Trash2 size={15} />
                                Delete
                              </button>
                            </div>
                          )}
                        </article>
                      );
                    })}
                  </div>
                )}
            </div>
          </section>
        </div>,
        document.body,
      )}

      {/* Edit Interview Modal */}
      {selectedInterview && (
        <EditInterviewModal
          interview={selectedInterview}
          applicationId={validApplicationId}
          onClose={handleCloseEdit}
        />
      )}

      {/* Delete Confirmation Dialog */}
      {interviewToDelete &&
        createPortal(
          <div
            className="delete-interview-overlay"
            onMouseDown={(event) =>
              handleOverlayMouseDown(event, handleCancelDelete)
            }
          >
            <section
              className="delete-interview-dialog"
              role="alertdialog"
              aria-modal="true"
              aria-labelledby="delete-interview-title"
              aria-describedby="delete-interview-description"
              onMouseDown={(event) => event.stopPropagation()}
            >
              <div className="delete-interview-dialog__icon">
                <AlertTriangle size={23} />
              </div>

              <h3 id="delete-interview-title">Delete interview?</h3>

              <p id="delete-interview-description">
                Are you sure you want to delete{" "}
                <strong>
                  {interviewToDelete.interviewRound ||
                    interviewToDelete.interviewType ||
                    "this interview"}
                </strong>
                ? This action cannot be undone.
              </p>

              {deleteError && (
                <p className="delete-interview-dialog__error">
                  Unable to delete the interview. Please try again.
                </p>
              )}

              <div className="delete-interview-dialog__actions">
                <button
                  type="button"
                  className="delete-interview-dialog__cancel"
                  onClick={handleCancelDelete}
                  disabled={isDeleting}
                >
                  Cancel
                </button>

                <button
                  type="button"
                  className="delete-interview-dialog__confirm"
                  onClick={handleConfirmDelete}
                  disabled={isDeleting}
                >
                  {isDeleting ? (
                    <>
                      <LoaderCircle
                        size={16}
                        className="delete-interview-spinner"
                      />
                      Deleting...
                    </>
                  ) : (
                    <>
                      <Trash2 size={16} />
                      Delete Interview
                    </>
                  )}
                </button>
              </div>
            </section>
          </div>,
          document.body,
        )}

      {/* Complete / Cancel Status Confirmation Dialog */}
      {interviewToUpdateStatus &&
        createPortal(
          <div
            className="update-interview-status-overlay"
            onMouseDown={(event) =>
              handleOverlayMouseDown(event, handleCancelStatusUpdate)
            }
          >
            <section
              className="update-interview-status-dialog"
              role="alertdialog"
              aria-modal="true"
              aria-labelledby="update-interview-status-title"
              aria-describedby="update-interview-status-description"
              onMouseDown={(event) => event.stopPropagation()}
            >
              <div className="update-interview-status-dialog__icon">
                {interviewToUpdateStatus.newStatus === "COMPLETED" ? (
                  <CheckCircle2 size={23} />
                ) : (
                  <Ban size={23} />
                )}
              </div>

              <h3 id="update-interview-status-title">
                {interviewToUpdateStatus.newStatus === "COMPLETED"
                  ? "Complete interview?"
                  : "Cancel interview?"}
              </h3>

              <p id="update-interview-status-description">
                Are you sure you want to{" "}
                {interviewToUpdateStatus.newStatus === "COMPLETED"
                  ? "mark"
                  : "cancel"}{" "}
                <strong>
                  {interviewToUpdateStatus.interviewRound ||
                    interviewToUpdateStatus.interviewType ||
                    "this interview"}
                </strong>
                {interviewToUpdateStatus.newStatus === "COMPLETED"
                  ? " as completed?"
                  : "?"}
              </p>

              {statusUpdateError && (
                <p className="update-interview-status-dialog__error">
                  Unable to update interview status. Please try again.
                </p>
              )}

              <div className="update-interview-status-dialog__actions">
                <button
                  type="button"
                  className="update-interview-status-dialog__cancel"
                  onClick={handleCancelStatusUpdate}
                  disabled={isUpdatingStatus}
                >
                  Go Back
                </button>

                <button
                  type="button"
                  className="update-interview-status-dialog__confirm"
                  onClick={handleConfirmStatusUpdate}
                  disabled={isUpdatingStatus}
                >
                  {isUpdatingStatus ? (
                    <>
                      <LoaderCircle
                        size={16}
                        className="delete-interview-spinner"
                      />
                      Updating...
                    </>
                  ) : (
                    <>
                      {interviewToUpdateStatus.newStatus === "COMPLETED" ? (
                        <CheckCircle2 size={16} />
                      ) : (
                        <Ban size={16} />
                      )}
                      Confirm
                    </>
                  )}
                </button>
              </div>
            </section>
          </div>,
          document.body,
        )}
    </>
  );
}

export default ApplicationInterviewsModal;
