import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { useNavigate, useParams } from "react-router-dom";

import {
  ArrowLeft,
  Building2,
  MapPin,
  CalendarDays,
  BriefcaseBusiness,
  Wallet,
  ExternalLink,
  Pencil,
  Trash2,
  Plus,
  FileText,
  Upload,
  Download,
  LoaderCircle,
  StickyNote,
  Video,
  Clock3,
  AlertCircle,
  X,
  Save,
  ShieldAlert,
} from "lucide-react";

import { useAuth } from "../../context/AuthContext";

import { useApplication } from "../../hooks/useApplication";
import { useApplicationActivityLogs } from "../../hooks/useApplicationActivityLogs";
import { useApplicationNotes } from "../../hooks/useApplicationNotes";
import { useCreateApplicationNote } from "../../hooks/useCreateApplicationNote";
import { useUpdateApplicationNote } from "../../hooks/useUpdateApplicationNote";
import { useDeleteApplicationNote } from "../../hooks/useDeleteApplicationNote";

import { useApplicationDocuments } from "../../hooks/useApplicationDocuments";
import { useUploadDocument } from "../../hooks/useUploadDocument";
import { useDeleteDocument } from "../../hooks/useDeleteDocument";

import documentService from "../../services/documentService";

import DashboardLayout from "../../components/dashboard/DashboardLayout";
import ActivityTimeline from "../../components/dashboard/ActivityTimeline";
import ApplicationInterviewsModal from "../../components/dashboard/ApplicationInterviewsModal";
import ScheduleInterviewModal from "../../components/dashboard/ScheduleInterviewModal";

import "./ApplicationDetails.css";
import "../../styles/dashboard/ActivityTimeline.css";

/* =========================================
   HELPER FUNCTIONS
========================================= */

function formatDate(date) {
  if (!date) return "Not specified";

  const value =
    typeof date === "string" && /^\d{4}-\d{2}-\d{2}$/.test(date)
      ? `${date}T00:00:00`
      : date;

  const parsedDate = new Date(value);

  if (Number.isNaN(parsedDate.getTime())) {
    return "Not specified";
  }

  return parsedDate.toLocaleDateString("en-IN", {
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
    return `₹${format(min)} - ₹${format(max)}`;
  }

  if (min != null) return `From ₹${format(min)}`;

  return `Up to ₹${format(max)}`;
}

function getStatusClass(status) {
  return (status || "unknown").toLowerCase().replaceAll("_", "-");
}

function CountUp({ value }) {
  const [count, setCount] = useState(0);
  const elementRef = useRef(null);

  useEffect(() => {
    const element = elementRef.current;
    if (!element) return;

    let frameId;
    let observer;
    let cancelled = false;

    const target = Number(value) || 0;

    const prefersReducedMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;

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
      cancelAnimationFrame(frameId);
    };
  }, [value]);

  return <span ref={elementRef}>{count}</span>;
}

/* =========================================
   APPLICATION DETAILS
========================================= */

function ApplicationDetails() {
  const { applicationId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const fileInputRef = useRef(null);

  const [noteContent, setNoteContent] = useState("");
  const [editingNoteId, setEditingNoteId] = useState(null);
  const [editingContent, setEditingContent] = useState("");

  const [isScheduleModalOpen, setIsScheduleModalOpen] = useState(false);
  const [isInterviewsModalOpen, setIsInterviewsModalOpen] = useState(false);

  const [downloadingDocumentId, setDownloadingDocumentId] = useState(null);
  const [documentError, setDocumentError] = useState("");

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleteModalError, setDeleteModalError] = useState("");

  /* =========================================
     QUERIES
  ========================================= */

  const {
    data: application,
    isLoading: isApplicationLoading,
    isError: isApplicationError,
    error: applicationError,
    refetch: refetchApplication,
  } = useApplication(applicationId);

  const {
    data: activities = [],
    isLoading: areActivitiesLoading,
    isError: areActivitiesError,
    error: activitiesError,
    refetch: refetchActivities,
  } = useApplicationActivityLogs(applicationId);

  const {
    data: notes = [],
    isLoading: areNotesLoading,
    isError: areNotesError,
  } = useApplicationNotes(applicationId);

  const {
    data: documents = [],
    isLoading: areDocumentsLoading,
    isError: areDocumentsError,
  } = useApplicationDocuments(applicationId);

  /* =========================================
     MUTATIONS
  ========================================= */

  const createNote = useCreateApplicationNote();
  const updateNote = useUpdateApplicationNote();
  const deleteNote = useDeleteApplicationNote();

  const uploadDocument = useUploadDocument();
  const deleteDocument = useDeleteDocument();

  const isDeletePending =
    deleteTarget?.type === "note"
      ? deleteNote.isPending
      : deleteTarget?.type === "document"
        ? deleteDocument.isPending
        : false;

  /* =========================================
     DELETE MODAL CONTROLS
  ========================================= */

  const closeDeleteModal = () => {
    if (isDeletePending) return;

    setDeleteTarget(null);
    setDeleteModalError("");
  };

  useEffect(() => {
    if (!deleteTarget) return;

    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    const handleEscape = (event) => {
      if (event.key === "Escape" && !isDeletePending) {
        setDeleteTarget(null);
        setDeleteModalError("");
      }
    };

    window.addEventListener("keydown", handleEscape);

    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleEscape);
    };
  }, [deleteTarget, isDeletePending]);

  const handleConfirmDelete = async () => {
    if (!deleteTarget || isDeletePending) return;

    setDeleteModalError("");

    try {
      if (deleteTarget.type === "note") {
        await deleteNote.mutateAsync({
          noteId: deleteTarget.id,
          applicationId: Number(applicationId),
        });
      } else if (deleteTarget.type === "document") {
        await deleteDocument.mutateAsync({
          documentId: deleteTarget.id,
          applicationId: Number(applicationId),
        });
      }

      setDeleteTarget(null);
      setDeleteModalError("");
    } catch (error) {
      setDeleteModalError(
        error.response?.data?.message ||
          "Something went wrong. Please try again.",
      );
    }
  };

  /* =========================================
     NOTES
  ========================================= */

  const handleCreateNote = async (event) => {
    event.preventDefault();

    const content = noteContent.trim();

    if (!content) return;

    try {
      await createNote.mutateAsync({
        applicationId: Number(applicationId),
        content,
      });

      setNoteContent("");
    } catch (error) {
      console.error("Failed to create note:", error);
    }
  };

  const handleEditNote = (note) => {
    setEditingNoteId(note.id);
    setEditingContent(note.content || "");
  };

  const handleUpdateNote = async (event) => {
    event.preventDefault();

    const content = editingContent.trim();

    if (!content) return;

    try {
      await updateNote.mutateAsync({
        noteId: editingNoteId,
        applicationId: Number(applicationId),
        noteData: {
          applicationId: Number(applicationId),
          content,
        },
      });

      setEditingNoteId(null);
      setEditingContent("");
    } catch (error) {
      console.error("Failed to update note:", error);
    }
  };

  const handleCancelEdit = () => {
    setEditingNoteId(null);
    setEditingContent("");
  };

  const handleDeleteNote = (noteId) => {
    const note = notes.find((item) => item.id === noteId);

    setDeleteModalError("");

    setDeleteTarget({
      type: "note",
      id: noteId,
      name: "Application note",
      description: note?.content || "This application note",
    });
  };

  /* =========================================
     DOCUMENTS
  ========================================= */

  const handleUploadClick = () => {
    setDocumentError("");
    fileInputRef.current?.click();
  };

  const handleFileUpload = async (event) => {
    const file = event.target.files?.[0];

    if (!file) return;

    const allowedExtensions = ["pdf", "doc", "docx", "png", "jpg", "jpeg"];
    const extension = file.name.split(".").pop()?.toLowerCase();

    if (!allowedExtensions.includes(extension)) {
      setDocumentError(
        "Unsupported file type. Please upload PDF, DOC, DOCX, PNG or JPG.",
      );
      event.target.value = "";
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      setDocumentError("File size must not exceed 5 MB.");
      event.target.value = "";
      return;
    }

    setDocumentError("");

    try {
      await uploadDocument.mutateAsync({
        file,
        applicationId: Number(applicationId),
      });
    } catch (error) {
      setDocumentError(
        error.response?.data?.message || "Unable to upload document.",
      );
    } finally {
      event.target.value = "";
    }
  };

  const handleDownloadDocument = async (document) => {
    if (!user?.id) return;

    try {
      setDownloadingDocumentId(document.id);

      const blob = await documentService.downloadDocument(document.id, user.id);

      const downloadUrl = window.URL.createObjectURL(blob);
      const link = window.document.createElement("a");

      link.href = downloadUrl;
      link.download = document.fileName || `document-${document.id}`;

      window.document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(downloadUrl);
    } catch (error) {
      setDocumentError("Unable to download this document.");
      console.error("Document download failed:", error);
    } finally {
      setDownloadingDocumentId(null);
    }
  };

  const handleDeleteDocument = (documentId) => {
    const document = documents.find((item) => item.id === documentId);

    setDeleteModalError("");

    setDeleteTarget({
      type: "document",
      id: documentId,
      name: document?.fileName || "Selected document",
      description: "This document will be permanently removed.",
    });
  };

  /* =========================================
     LOADING STATE
  ========================================= */

  if (isApplicationLoading) {
    return (
      <DashboardLayout>
        <div className="application-details-state">
          <LoaderCircle className="application-details-spinner" size={32} />
          <p>Loading application details...</p>
        </div>
      </DashboardLayout>
    );
  }

  /* =========================================
     ERROR STATE
  ========================================= */

  if (isApplicationError || !application) {
    return (
      <DashboardLayout>
        <div className="application-details-state application-details-error">
          <AlertCircle size={32} />

          <h2>Unable to load application</h2>

          <p>
            {applicationError?.response?.data?.message ||
              applicationError?.message ||
              "The application could not be found."}
          </p>

          <div className="application-details-state-actions">
            <button
              type="button"
              className="application-details-secondary-button"
              onClick={() => refetchApplication()}
            >
              Try Again
            </button>

            <button
              type="button"
              className="application-details-primary-button"
              onClick={() => navigate("/applications")}
            >
              Back to Applications
            </button>
          </div>
        </div>
      </DashboardLayout>
    );
  }

  const status = application.status || "UNKNOWN";

  /* =========================================
     MAIN PAGE
  ========================================= */

  return (
    <DashboardLayout>
      <div className="application-details-page">
        <header className="application-details-header" data-reveal>
          <div className="application-details-heading">
            <button
              type="button"
              className="application-details-back-button"
              onClick={() => navigate("/applications")}
              aria-label="Back to applications"
            >
              <ArrowLeft size={19} />
            </button>

            <div>
              <span className="application-details-eyebrow">
                APPLICATION WORKSPACE
              </span>

              <h1>Application Details</h1>

              <p>Manage your application, interviews, notes and documents.</p>
            </div>
          </div>
        </header>

        <section className="application-details-overview" data-reveal>
          <div className="application-details-overview-main">
            <div className="application-details-company-icon">
              <Building2 size={28} />
            </div>

            <div className="application-details-job-info">
              <div className="application-details-title-row">
                <h2>{application.jobTitle}</h2>

                <span
                  className={`application-details-status ${getStatusClass(status)}`}
                >
                  {status.replaceAll("_", " ")}
                </span>
              </div>

              <div className="application-details-company-name">
                <Building2 size={15} />
                <span>
                  {application.companyName || "Company not specified"}
                </span>
              </div>

              <div className="application-details-meta">
                {application.location && (
                  <span>
                    <MapPin size={15} />
                    {application.location}
                  </span>
                )}

                {application.jobType && (
                  <span>
                    <BriefcaseBusiness size={15} />
                    {application.jobType}
                  </span>
                )}

                <span>
                  <CalendarDays size={15} />
                  Applied {formatDate(application.appliedAt)}
                </span>
              </div>
            </div>
          </div>

          <div className="application-details-overview-footer">
            <div className="application-details-salary">
              <Wallet size={17} />

              <div>
                <span>Expected salary</span>
                <strong>
                  {formatSalary(application.salaryMin, application.salaryMax)}
                </strong>
              </div>
            </div>

            {application.jobUrl && (
              <a
                href={application.jobUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="application-details-job-link"
              >
                View Job Posting
                <ExternalLink size={15} />
              </a>
            )}
          </div>

          {application.description && (
            <div className="application-details-description">
              <h3>Job Description</h3>
              <p>{application.description}</p>
            </div>
          )}
        </section>

        <div className="application-details-grid" data-reveal-stagger>
          {/* INTERVIEWS */}

          <section
            className="application-details-card application-details-interviews"
            style={{ "--application-card-index": 0 }}
          >
            <div className="application-details-card-header">
              <div className="application-details-card-heading">
                <div className="application-details-section-icon interview-icon">
                  <Video size={19} />
                </div>

                <div>
                  <h2>Interviews</h2>
                  <p>Manage your interview schedule and history.</p>
                </div>
              </div>

              <button
                type="button"
                className="application-details-icon-button"
                onClick={() => setIsInterviewsModalOpen(true)}
                aria-label="View interview history"
                title="View interview history"
              >
                <Clock3 size={18} />
              </button>
            </div>

            <div className="application-details-interview-content">
              <p>Keep track of interviews associated with this application.</p>

              <div className="application-details-action-row">
                <button
                  type="button"
                  className="application-details-primary-button"
                  onClick={() => setIsScheduleModalOpen(true)}
                >
                  <Plus size={17} />
                  Schedule Interview
                </button>

                <button
                  type="button"
                  className="application-details-secondary-button"
                  onClick={() => setIsInterviewsModalOpen(true)}
                >
                  View History
                </button>
              </div>
            </div>
          </section>

          {/* NOTES */}

          <section
            className="application-details-card application-details-notes"
            style={{ "--application-card-index": 1 }}
          >
            <div className="application-details-card-header">
              <div className="application-details-card-heading">
                <div className="application-details-section-icon notes-icon">
                  <StickyNote size={19} />
                </div>

                <div>
                  <h2>Application Notes</h2>
                  <p>Save important information and reminders.</p>
                </div>
              </div>

              <span className="application-details-count">
                <CountUp value={notes.length} />
              </span>
            </div>

            <form
              className="application-details-note-form"
              onSubmit={handleCreateNote}
            >
              <textarea
                value={noteContent}
                onChange={(event) => setNoteContent(event.target.value)}
                placeholder="Write something important about this application..."
                rows={3}
              />

              <div className="application-details-form-footer">
                <span>Keep your application information organized.</span>

                <button
                  type="submit"
                  className="application-details-primary-button"
                  disabled={!noteContent.trim() || createNote.isPending}
                >
                  {createNote.isPending ? (
                    <LoaderCircle
                      size={16}
                      className="application-details-spinner"
                    />
                  ) : (
                    <Plus size={16} />
                  )}
                  Add Note
                </button>
              </div>
            </form>

            {areNotesLoading ? (
              <div className="application-details-inline-state">
                <LoaderCircle
                  size={19}
                  className="application-details-spinner"
                />
                Loading notes...
              </div>
            ) : areNotesError ? (
              <div className="application-details-inline-error">
                Unable to load application notes.
              </div>
            ) : notes.length === 0 ? (
              <div className="application-details-empty">
                <StickyNote size={25} />
                <strong>No notes yet</strong>
                <span>Your notes will appear here.</span>
              </div>
            ) : (
              <div
                className="application-details-note-list"
                data-reveal-stagger
              >
                {notes.map((note, index) => (
                  <article
                    className="application-details-note"
                    key={note.id}
                    style={{ "--application-item-index": index }}
                  >
                    {editingNoteId === note.id ? (
                      <form onSubmit={handleUpdateNote}>
                        <textarea
                          value={editingContent}
                          onChange={(event) =>
                            setEditingContent(event.target.value)
                          }
                          rows={3}
                          autoFocus
                        />

                        <div className="application-details-note-actions">
                          <button
                            type="button"
                            className="application-details-secondary-button"
                            onClick={handleCancelEdit}
                          >
                            <X size={15} />
                            Cancel
                          </button>

                          <button
                            type="submit"
                            className="application-details-primary-button"
                            disabled={
                              !editingContent.trim() || updateNote.isPending
                            }
                          >
                            <Save size={15} />
                            Save
                          </button>
                        </div>
                      </form>
                    ) : (
                      <>
                        <p>{note.content}</p>

                        <div className="application-details-note-footer">
                          <span>{formatDate(note.createdAt)}</span>

                          <div className="application-details-note-actions">
                            <button
                              type="button"
                              className="application-details-icon-button"
                              onClick={() => handleEditNote(note)}
                              aria-label="Edit note"
                              title="Edit note"
                            >
                              <Pencil size={15} />
                            </button>

                            <button
                              type="button"
                              className="application-details-icon-button danger"
                              onClick={() => handleDeleteNote(note.id)}
                              aria-label="Delete note"
                              title="Delete note"
                              disabled={deleteNote.isPending}
                            >
                              <Trash2 size={15} />
                            </button>
                          </div>
                        </div>
                      </>
                    )}
                  </article>
                ))}
              </div>
            )}
          </section>

          {/* DOCUMENTS */}

          <section
            className="application-details-card application-details-documents"
            style={{ "--application-card-index": 2 }}
          >
            <div className="application-details-card-header">
              <div className="application-details-card-heading">
                <div className="application-details-section-icon documents-icon">
                  <FileText size={19} />
                </div>

                <div>
                  <h2>Documents</h2>
                  <p>Store resumes and other application files.</p>
                </div>
              </div>

              <span className="application-details-count">
                <CountUp value={documents.length} />
              </span>
            </div>

            <input
              ref={fileInputRef}
              type="file"
              accept=".pdf,.doc,.docx,.png,.jpg,.jpeg"
              hidden
              onChange={handleFileUpload}
            />

            <div
              className="application-details-upload-area"
              onClick={uploadDocument.isPending ? undefined : handleUploadClick}
              role="button"
              tabIndex={uploadDocument.isPending ? -1 : 0}
              onKeyDown={(event) => {
                if (
                  !uploadDocument.isPending &&
                  (event.key === "Enter" || event.key === " ")
                ) {
                  event.preventDefault();
                  handleUploadClick();
                }
              }}
              aria-label="Upload application document"
            >
              {uploadDocument.isPending ? (
                <LoaderCircle
                  size={25}
                  className="application-details-spinner"
                />
              ) : (
                <Upload size={25} />
              )}

              <strong>
                {uploadDocument.isPending
                  ? "Uploading document..."
                  : "Upload a document"}
              </strong>

              <span>PDF, DOC, DOCX, PNG or JPG · Maximum 5 MB</span>
            </div>

            {documentError && (
              <div className="application-details-inline-error">
                <AlertCircle size={16} />
                {documentError}
              </div>
            )}

            {areDocumentsLoading ? (
              <div className="application-details-inline-state">
                <LoaderCircle
                  size={19}
                  className="application-details-spinner"
                />
                Loading documents...
              </div>
            ) : areDocumentsError ? (
              <div className="application-details-inline-error">
                Unable to load application documents.
              </div>
            ) : documents.length === 0 ? (
              <div className="application-details-empty">
                <FileText size={25} />
                <strong>No documents uploaded</strong>
                <span>Upload files related to this application.</span>
              </div>
            ) : (
              <div
                className="application-details-document-list"
                data-reveal-stagger
              >
                {documents.map((document, index) => (
                  <article
                    className="application-details-document"
                    key={document.id}
                    style={{ "--application-item-index": index }}
                  >
                    <div className="application-details-document-info">
                      <div className="application-details-document-icon">
                        <FileText size={20} />
                      </div>

                      <div>
                        <strong title={document.fileName}>
                          {document.fileName}
                        </strong>

                        <span>
                          {document.fileType || "Document"} · Uploaded{" "}
                          {formatDate(document.uploadedAt)}
                        </span>
                      </div>
                    </div>

                    <div className="application-details-document-actions">
                      <button
                        type="button"
                        className="application-details-icon-button"
                        onClick={() => handleDownloadDocument(document)}
                        disabled={downloadingDocumentId === document.id}
                        aria-label="Download document"
                        title="Download document"
                      >
                        {downloadingDocumentId === document.id ? (
                          <LoaderCircle
                            size={16}
                            className="application-details-spinner"
                          />
                        ) : (
                          <Download size={16} />
                        )}
                      </button>

                      <button
                        type="button"
                        className="application-details-icon-button danger"
                        onClick={() => handleDeleteDocument(document.id)}
                        disabled={deleteDocument.isPending}
                        aria-label="Delete document"
                        title="Delete document"
                      >
                        <Trash2 size={16} />
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>

          {/* APPLICATION ACTIVITY */}

          <section
            className="application-details-card application-details-activity"
            style={{ "--application-card-index": 3 }}
          >
            <ActivityTimeline
              activities={activities}
              isLoading={areActivitiesLoading}
              isError={areActivitiesError}
              error={activitiesError}
              onRetry={refetchActivities}
              title="Application Activity"
              subtitle="Track changes and important events for this application."
            />
          </section>
        </div>

        {/* INTERVIEW MODALS */}

        {isScheduleModalOpen && (
          <ScheduleInterviewModal
            application={application}
            onClose={() => setIsScheduleModalOpen(false)}
          />
        )}

        {isInterviewsModalOpen && (
          <ApplicationInterviewsModal
            applicationId={Number(applicationId)}
            onClose={() => setIsInterviewsModalOpen(false)}
          />
        )}
      </div>

      {/* DELETE CONFIRMATION MODAL */}

      {deleteTarget &&
        createPortal(
          <div
            className="application-details-modal-overlay"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                closeDeleteModal();
              }
            }}
          >
            <section
              className="application-details-delete-modal"
              role="dialog"
              aria-modal="true"
              aria-labelledby="application-delete-title"
              aria-describedby="application-delete-description"
            >
              <button
                type="button"
                className="application-details-delete-close"
                onClick={closeDeleteModal}
                disabled={isDeletePending}
                aria-label="Close confirmation"
              >
                <X size={19} />
              </button>

              <div className="application-details-delete-icon">
                <ShieldAlert size={27} />
              </div>

              <span className="application-details-delete-eyebrow">
                DELETE CONFIRMATION
              </span>

              <h2 id="application-delete-title">
                Delete{" "}
                {deleteTarget.type === "document" ? "document?" : "note?"}
              </h2>

              <p
                id="application-delete-description"
                className="application-details-delete-description"
              >
                Are you sure you want to permanently delete this{" "}
                {deleteTarget.type}?
              </p>

              <div className="application-details-delete-preview">
                <div className="application-details-delete-preview-icon">
                  {deleteTarget.type === "document" ? (
                    <FileText size={21} />
                  ) : (
                    <StickyNote size={21} />
                  )}
                </div>

                <div className="application-details-delete-preview-info">
                  <strong title={deleteTarget.name}>{deleteTarget.name}</strong>

                  <span>
                    {deleteTarget.type === "note"
                      ? deleteTarget.description
                      : "This file will be removed from this application."}
                  </span>
                </div>
              </div>

              {deleteModalError && (
                <div className="application-details-delete-error">
                  <AlertCircle size={16} />
                  <span>{deleteModalError}</span>
                </div>
              )}

              <div className="application-details-delete-warning">
                <AlertCircle size={16} />
                <span>This action cannot be undone.</span>
              </div>

              <div className="application-details-delete-actions">
                <button
                  type="button"
                  className="application-details-delete-cancel"
                  onClick={closeDeleteModal}
                  disabled={isDeletePending}
                >
                  Cancel
                </button>

                <button
                  type="button"
                  className="application-details-delete-confirm"
                  onClick={handleConfirmDelete}
                  disabled={isDeletePending}
                >
                  {isDeletePending ? (
                    <>
                      <LoaderCircle
                        size={16}
                        className="application-details-spinner"
                      />
                      Deleting...
                    </>
                  ) : (
                    <>
                      <Trash2 size={16} />
                      Delete permanently
                    </>
                  )}
                </button>
              </div>
            </section>
          </div>,
          document.body,
        )}
    </DashboardLayout>
  );
}

export default ApplicationDetails;
