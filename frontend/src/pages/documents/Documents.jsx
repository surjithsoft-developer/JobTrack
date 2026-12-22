import { useEffect, useMemo, useRef, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  AlertCircle,
  ArrowDown,
  ArrowUp,
  Download,
  Eye,
  File,
  FileImage,
  FileText,
  Filter,
  RefreshCw,
  Search,
  Trash2,
  Upload,
  X,
  Building2,
  CalendarDays,
  HardDrive,
  FolderOpen,
  ChevronDown,
  Check,
} from "lucide-react";
import { createPortal } from "react-dom";
import DashboardLayout from "../../components/dashboard/DashboardLayout";
import { useAuth } from "../../context/AuthContext";
import { useApplications } from "../../hooks/useApplications";
import { useUploadDocument } from "../../hooks/useUploadDocument";
import { useDeleteDocument } from "../../hooks/useDeleteDocument";
import documentService from "../../services/documentService";

import "../../styles/documents/Documents.css";

const MAX_FILE_SIZE = 5 * 1024 * 1024;
const ALLOWED_EXTENSIONS = ["pdf", "doc", "docx", "png", "jpg", "jpeg"];
const DOCUMENT_TRANSITION_DURATION = 280;

/* HELPERS */

function getExtension(fileName = "") {
  return fileName.split(".").pop()?.toLowerCase() || "";
}

function getFileCategory(fileName = "") {
  const extension = getExtension(fileName);

  if (extension === "pdf") return "PDF";
  if (extension === "doc") return "DOC";
  if (extension === "docx") return "DOCX";
  if (["png", "jpg", "jpeg"].includes(extension)) return "IMAGE";

  return "OTHER";
}

function formatFileSize(bytes) {
  const size = Number(bytes || 0);

  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;

  return `${(size / (1024 * 1024)).toFixed(2)} MB`;
}

function formatDate(value) {
  if (!value) return "Date unavailable";

  return new Date(value).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function getApplicationCompany(application) {
  return (
    application?.companyName ||
    application?.company?.name ||
    "Company not specified"
  );
}

function getDocumentApplication(document, applications) {
  if (!document.applicationId) return null;

  return applications.find(
    (application) => Number(application.id) === Number(document.applicationId),
  );
}

function getDocumentTypeLabel(fileName) {
  const category = getFileCategory(fileName);
  return category === "IMAGE" ? "IMAGE" : category;
}

/* COUNT-UP ANIMATION */

function useCountUp(targetValue, duration = 650) {
  const [displayValue, setDisplayValue] = useState(0);

  useEffect(() => {
    const target = Number(targetValue) || 0;
    const startValue = 0;
    let animationFrame;

    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) {
      setDisplayValue(target);
      return undefined;
    }

    const startTime = performance.now();

    const animate = (currentTime) => {
      const progress = Math.min((currentTime - startTime) / duration, 1);
      const easedProgress = 1 - Math.pow(1 - progress, 3);

      setDisplayValue(
        Math.round(startValue + (target - startValue) * easedProgress),
      );

      if (progress < 1) {
        animationFrame = window.requestAnimationFrame(animate);
      }
    };

    animationFrame = window.requestAnimationFrame(animate);

    return () => {
      if (animationFrame) {
        window.cancelAnimationFrame(animationFrame);
      }
    };
  }, [targetValue, duration]);

  return displayValue;
}

/* DOCUMENT LIST TRANSITIONS */

function useDocumentListTransitions(filteredDocuments) {
  const [displayedDocuments, setDisplayedDocuments] = useState([]);

  useEffect(() => {
    setDisplayedDocuments((previous) => {
      const previousMap = new Map(
        previous.map((item, index) => [
          String(item.document.id),
          { ...item, previousIndex: index },
        ]),
      );

      const nextIds = new Set(
        filteredDocuments.map((document) => String(document.id)),
      );

      const visibleItems = filteredDocuments.map((document, index) => {
        const existing = previousMap.get(String(document.id));

        if (existing) {
          return {
            document,
            isEntering: existing.previousIndex !== index,
            isExiting: false,
          };
        }

        return {
          document,
          isEntering: true,
          isExiting: false,
        };
      });

      const exitingItems = previous
        .filter(
          (item) => !nextIds.has(String(item.document.id)) && !item.isExiting,
        )
        .map((item) => ({
          ...item,
          isEntering: false,
          isExiting: true,
        }));

      return [...visibleItems, ...exitingItems];
    });
  }, [filteredDocuments]);

  useEffect(() => {
    const hasTransitions = displayedDocuments.some(
      (item) => item.isEntering || item.isExiting,
    );

    if (!hasTransitions) return undefined;

    const timeout = window.setTimeout(() => {
      setDisplayedDocuments((previous) =>
        previous
          .filter((item) => !item.isExiting)
          .map((item) => ({
            ...item,
            isEntering: false,
          })),
      );
    }, DOCUMENT_TRANSITION_DURATION);

    return () => window.clearTimeout(timeout);
  }, [displayedDocuments]);

  return displayedDocuments;
}

/* CUSTOM DROPDOWN */

function CustomDropdown({
  value,
  options,
  onChange,
  icon: Icon,
  className = "",
  ariaLabel,
  disabled = false,
}) {
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);

  const selectedOption = options.find(
    (option) => String(option.value) === String(value),
  );

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (!dropdownRef.current?.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, []);

  return (
    <div
      className={`documents-dropdown ${className} ${isOpen ? "is-open" : ""}`}
      ref={dropdownRef}
    >
      <button
        type="button"
        className="documents-dropdown-trigger"
        onClick={() => setIsOpen((previous) => !previous)}
        disabled={disabled}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
      >
        {Icon && <Icon size={15} />}

        <span>{selectedOption?.label || "Select an option"}</span>

        <ChevronDown size={15} className="documents-dropdown-chevron" />
      </button>

      {isOpen && (
        <div
          className="documents-dropdown-menu"
          role="listbox"
          aria-label={ariaLabel}
        >
          {options.map((option) => {
            const selected = String(option.value) === String(value);

            return (
              <button
                key={option.value}
                type="button"
                role="option"
                aria-selected={selected}
                className={`documents-dropdown-option ${
                  selected ? "is-selected" : ""
                }`}
                onClick={() => {
                  onChange(option.value);
                  setIsOpen(false);
                }}
              >
                <span>{option.label}</span>
                {selected && <Check size={15} />}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* MAIN COMPONENT */

function Documents() {
  const { user } = useAuth();

  const fileInputRef = useRef(null);
  const uploadFormRef = useRef(null);

  const [searchTerm, setSearchTerm] = useState("");
  const [typeFilter, setTypeFilter] = useState("ALL");
  const [applicationFilter, setApplicationFilter] = useState("ALL");
  const [sortBy, setSortBy] = useState("NEWEST");

  const [selectedFile, setSelectedFile] = useState(null);
  const [selectedApplicationId, setSelectedApplicationId] = useState("");
  const [uploadError, setUploadError] = useState("");
  const [actionError, setActionError] = useState("");

  const [previewDocument, setPreviewDocument] = useState(null);
  const [previewUrl, setPreviewUrl] = useState("");
  const [previewLoading, setPreviewLoading] = useState(false);
  const [previewError, setPreviewError] = useState("");

  const [deleteTarget, setDeleteTarget] = useState(null);

  const {
    data: documents = [],
    isLoading,
    isError,
    error,
    isFetching,
    refetch,
  } = useQuery({
    queryKey: ["documents", user?.id],
    queryFn: () => documentService.getAllDocuments(user.id),
    enabled: Boolean(user?.id),
  });

  const { data: applicationData = [], isLoading: applicationsLoading } =
    useApplications();

  const applications = Array.isArray(applicationData)
    ? applicationData
    : applicationData?.content || [];

  const uploadDocument = useUploadDocument();
  const deleteDocument = useDeleteDocument();

  const applicationOptions = useMemo(
    () => [
      { value: "", label: "No application (optional)" },
      ...applications.map((application) => ({
        value: String(application.id),
        label: `${application.jobTitle || "Untitled role"} — ${getApplicationCompany(application)}`,
      })),
    ],
    [applications],
  );

  const filterApplicationOptions = useMemo(
    () => [
      { value: "ALL", label: "All applications" },
      { value: "UNLINKED", label: "Unlinked documents" },
      ...applications.map((application) => ({
        value: String(application.id),
        label: `${application.jobTitle || "Untitled role"} — ${getApplicationCompany(application)}`,
      })),
    ],
    [applications],
  );

  const typeOptions = [
    { value: "ALL", label: "All file types" },
    { value: "PDF", label: "PDF" },
    { value: "DOC", label: "DOC" },
    { value: "DOCX", label: "DOCX" },
    { value: "IMAGE", label: "Images" },
  ];

  const sortOptions = [
    { value: "NEWEST", label: "Newest first" },
    { value: "OLDEST", label: "Oldest first" },
  ];

  const filteredDocuments = useMemo(() => {
    const normalizedSearch = searchTerm.trim().toLowerCase();

    const filtered = documents.filter((document) => {
      const application = getDocumentApplication(document, applications);

      const companyName = getApplicationCompany(application);
      const jobTitle = application?.jobTitle || "";

      const matchesSearch =
        !normalizedSearch ||
        document.fileName?.toLowerCase().includes(normalizedSearch) ||
        companyName.toLowerCase().includes(normalizedSearch) ||
        jobTitle.toLowerCase().includes(normalizedSearch);

      const category = getFileCategory(document.fileName);

      const matchesType = typeFilter === "ALL" || category === typeFilter;

      const matchesApplication =
        applicationFilter === "ALL" ||
        (applicationFilter === "UNLINKED"
          ? !document.applicationId
          : Number(document.applicationId) === Number(applicationFilter));

      return matchesSearch && matchesType && matchesApplication;
    });

    return filtered.sort((a, b) => {
      const dateA = new Date(a.uploadedAt || 0).getTime();
      const dateB = new Date(b.uploadedAt || 0).getTime();

      return sortBy === "NEWEST" ? dateB - dateA : dateA - dateB;
    });
  }, [
    documents,
    applications,
    searchTerm,
    typeFilter,
    applicationFilter,
    sortBy,
  ]);

  const displayedDocuments = useDocumentListTransitions(filteredDocuments);

  const totalSize = documents.reduce(
    (total, document) => total + Number(document.fileSize || 0),
    0,
  );

  const pdfCount = documents.filter(
    (document) => getFileCategory(document.fileName) === "PDF",
  ).length;

  const imageCount = documents.filter(
    (document) => getFileCategory(document.fileName) === "IMAGE",
  ).length;

  const animatedDocumentCount = useCountUp(documents.length);
  const animatedPdfCount = useCountUp(pdfCount);
  const animatedImageCount = useCountUp(imageCount);
  const animatedStorage = useCountUp(totalSize);

  const clearFilters = () => {
    setSearchTerm("");
    setTypeFilter("ALL");
    setApplicationFilter("ALL");
    setSortBy("NEWEST");
  };

  /* FILE SELECTION */

  const handleFileSelection = (event) => {
    const file = event.target.files?.[0];

    setUploadError("");
    setActionError("");

    if (!file) return;

    const extension = getExtension(file.name);

    if (!ALLOWED_EXTENSIONS.includes(extension)) {
      setUploadError(
        "Unsupported file format. Choose PDF, DOC, DOCX, PNG, JPG or JPEG.",
      );
      event.target.value = "";
      return;
    }

    if (file.size > MAX_FILE_SIZE) {
      setUploadError("File size must not exceed 5 MB.");
      event.target.value = "";
      return;
    }

    setSelectedFile(file);
  };

  /* UPLOAD */

  const handleUpload = async (event) => {
    event.preventDefault();

    if (!selectedFile) {
      setUploadError("Please select a file to upload.");
      return;
    }

    setUploadError("");
    setActionError("");

    try {
      await uploadDocument.mutateAsync({
        file: selectedFile,
        applicationId: selectedApplicationId || null,
      });

      setSelectedFile(null);
      setSelectedApplicationId("");

      if (fileInputRef.current) {
        fileInputRef.current.value = "";
      }

      uploadFormRef.current?.reset();
    } catch (err) {
      setUploadError(
        err.response?.data?.message ||
          "Unable to upload the document. Please try again.",
      );
    }
  };

  /* DOWNLOAD */

  const handleDownload = async (document) => {
    setActionError("");

    try {
      const blob = await documentService.downloadDocument(document.id, user.id);

      const url = URL.createObjectURL(blob);
      const link = window.document.createElement("a");

      link.href = url;
      link.download = document.fileName || "document";

      window.document.body.appendChild(link);
      link.click();
      link.remove();

      window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (err) {
      setActionError(
        err.response?.data?.message ||
          "Unable to download this document. Please try again.",
      );
    }
  };

  /* PREVIEW */

  const handlePreview = async (document) => {
    const category = getFileCategory(document.fileName);

    if (!["PDF", "IMAGE"].includes(category)) {
      setActionError("Preview is available only for PDF and image files.");
      return;
    }

    setPreviewDocument(document);
    setPreviewUrl("");
    setPreviewError("");
    setPreviewLoading(true);

    try {
      const blob = await documentService.downloadDocument(document.id, user.id);

      const url = URL.createObjectURL(blob);
      setPreviewUrl(url);
    } catch (err) {
      setPreviewError(
        err.response?.data?.message ||
          "Unable to preview this document. Please try downloading it.",
      );
    } finally {
      setPreviewLoading(false);
    }
  };

  const closePreview = () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);

    setPreviewDocument(null);
    setPreviewUrl("");
    setPreviewError("");
  };

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);

  /* DELETE */

  const handleDelete = async () => {
    if (!deleteTarget) return;

    setActionError("");

    try {
      await deleteDocument.mutateAsync({
        documentId: deleteTarget.id,
        applicationId: deleteTarget.applicationId,
      });

      setDeleteTarget(null);

      if (previewDocument?.id === deleteTarget.id) {
        closePreview();
      }
    } catch (err) {
      setDeleteTarget(null);
      setActionError(
        err.response?.data?.message ||
          "Unable to delete this document. Please try again.",
      );
    }
  };

  const isFiltered =
    Boolean(searchTerm) || typeFilter !== "ALL" || applicationFilter !== "ALL";

  const showDocumentTable = displayedDocuments.length > 0;

  return (
    <DashboardLayout>
      <main className="documents-page">
        <header className="documents-header">
          <div>
            <p className="dashboard-eyebrow">DOCUMENT WORKSPACE</p>
            <h1>Documents</h1>
            <p>
              Keep your resumes, cover letters and job-related files organized
              in one place.
            </p>
          </div>

          <button
            type="button"
            className="documents-upload-trigger"
            onClick={() => fileInputRef.current?.click()}
          >
            <Upload size={17} />
            Upload Document
          </button>
        </header>

        {/* STATISTICS */}

        <section className="documents-stats">
          <article className="documents-stat">
            <div className="documents-stat__icon documents-stat__icon--total">
              <FolderOpen size={20} />
            </div>
            <div>
              <span>Total documents</span>
              <strong>{animatedDocumentCount}</strong>
            </div>
          </article>

          <article className="documents-stat">
            <div className="documents-stat__icon documents-stat__icon--pdf">
              <FileText size={20} />
            </div>
            <div>
              <span>PDF files</span>
              <strong>{animatedPdfCount}</strong>
            </div>
          </article>

          <article className="documents-stat">
            <div className="documents-stat__icon documents-stat__icon--image">
              <FileImage size={20} />
            </div>
            <div>
              <span>Images</span>
              <strong>{animatedImageCount}</strong>
            </div>
          </article>

          <article className="documents-stat">
            <div className="documents-stat__icon documents-stat__icon--storage">
              <HardDrive size={20} />
            </div>
            <div>
              <span>Total storage</span>
              <strong>{formatFileSize(animatedStorage)}</strong>
            </div>
          </article>
        </section>

        {/* UPLOAD PANEL */}

        <section className="documents-upload-panel">
          <div className="documents-upload-panel__heading">
            <div className="documents-upload-panel__icon">
              <Upload size={20} />
            </div>
            <div>
              <h2>Upload a document</h2>
              <p>PDF, DOC, DOCX, PNG, JPG or JPEG · Maximum 5 MB</p>
            </div>
          </div>

          <form
            ref={uploadFormRef}
            className="documents-upload-form"
            onSubmit={handleUpload}
          >
            <div className="documents-file-picker">
              <input
                ref={fileInputRef}
                type="file"
                accept=".pdf,.doc,.docx,.png,.jpg,.jpeg"
                onChange={handleFileSelection}
                aria-label="Choose a document"
              />

              <button
                type="button"
                className="documents-choose-file"
                onClick={() => fileInputRef.current?.click()}
              >
                <File size={17} />
                Choose file
              </button>

              <span className="documents-selected-file">
                {selectedFile
                  ? `${selectedFile.name} · ${formatFileSize(selectedFile.size)}`
                  : "No file selected"}
              </span>

              {selectedFile && (
                <button
                  type="button"
                  className="documents-clear-file"
                  onClick={() => {
                    setSelectedFile(null);
                    if (fileInputRef.current) {
                      fileInputRef.current.value = "";
                    }
                  }}
                  aria-label="Remove selected file"
                >
                  <X size={16} />
                </button>
              )}
            </div>

            <div className="documents-upload-form__bottom">
              <div className="documents-application-select">
                <span>Link to application</span>

                <CustomDropdown
                  value={selectedApplicationId}
                  options={applicationOptions}
                  onChange={setSelectedApplicationId}
                  ariaLabel="Link document to application"
                  disabled={applicationsLoading}
                  className="documents-dropdown--upload"
                />
              </div>

              <button
                type="submit"
                className="documents-submit-upload"
                disabled={!selectedFile || uploadDocument.isPending}
              >
                {uploadDocument.isPending ? (
                  <>
                    <RefreshCw size={16} className="documents-spin" />
                    Uploading...
                  </>
                ) : (
                  <>
                    <Upload size={16} />
                    Upload file
                  </>
                )}
              </button>
            </div>

            {uploadError && (
              <p className="documents-inline-error" role="alert">
                <AlertCircle size={15} />
                {uploadError}
              </p>
            )}
          </form>
        </section>

        {/* ERRORS */}

        {(actionError || isError) && (
          <div className="documents-error" role="alert">
            <AlertCircle size={17} />
            <span>
              {actionError ||
                error?.response?.data?.message ||
                error?.message ||
                "Unable to load documents."}
            </span>
            <button
              type="button"
              onClick={() => {
                setActionError("");
                if (isError) refetch();
              }}
              aria-label="Dismiss error"
            >
              <X size={16} />
            </button>
          </div>
        )}

        {/* DOCUMENT LIBRARY */}

        <section className="documents-library">
          <div className="documents-library__heading">
            <div>
              <h2>Your library</h2>
              <p>
                {filteredDocuments.length} of {documents.length} documents
              </p>
            </div>

            <button
              type="button"
              className="documents-refresh"
              onClick={() => refetch()}
              disabled={isFetching}
            >
              <RefreshCw
                size={15}
                className={isFetching ? "documents-spin" : ""}
              />
              Refresh
            </button>
          </div>

          {/* TOOLBAR */}

          <div className="documents-toolbar">
            <div className="documents-search">
              <Search size={18} />
              <input
                type="search"
                placeholder="Search files, companies or job titles..."
                value={searchTerm}
                onChange={(event) => setSearchTerm(event.target.value)}
                aria-label="Search documents"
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

            <CustomDropdown
              value={typeFilter}
              options={typeOptions}
              onChange={setTypeFilter}
              icon={Filter}
              ariaLabel="Filter by file type"
              className="documents-filter documents-filter--type"
            />

            <CustomDropdown
              value={applicationFilter}
              options={filterApplicationOptions}
              onChange={setApplicationFilter}
              icon={Building2}
              ariaLabel="Filter by application"
              className="documents-filter documents-filter--application"
            />

            <CustomDropdown
              value={sortBy}
              options={sortOptions}
              onChange={setSortBy}
              icon={sortBy === "NEWEST" ? ArrowDown : ArrowUp}
              ariaLabel="Sort documents"
              className="documents-filter documents-filter--sort"
            />
          </div>

          {/* LIBRARY CONTENT */}

          {isLoading ? (
            <div className="documents-state">
              <RefreshCw size={27} className="documents-spin" />
              <h3>Loading documents</h3>
              <p>Getting your files ready...</p>
            </div>
          ) : isError ? (
            <div className="documents-state documents-state--error">
              <AlertCircle size={30} />
              <h3>Couldn't load documents</h3>
              <p>Please check your connection and try again.</p>
              <button type="button" onClick={() => refetch()}>
                Try again
              </button>
            </div>
          ) : showDocumentTable ? (
            <div className="documents-table-wrapper">
              <table className="documents-table">
                <thead>
                  <tr>
                    <th>Document</th>
                    <th>Application</th>
                    <th>File size</th>
                    <th>Uploaded</th>
                    <th>Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {displayedDocuments.map(
                    ({ document, isEntering, isExiting }) => {
                      const application = getDocumentApplication(
                        document,
                        applications,
                      );

                      const category = getFileCategory(document.fileName);

                      return (
                        <tr
                          key={document.id}
                          className={[
                            "documents-table-row",
                            isEntering ? "is-entering" : "",
                            isExiting ? "is-exiting" : "",
                          ]
                            .filter(Boolean)
                            .join(" ")}
                          aria-hidden={isExiting ? "true" : undefined}
                        >
                          <td>
                            <div className="documents-file-cell">
                              <div
                                className={`documents-file-icon documents-file-icon--${category.toLowerCase()}`}
                              >
                                {category === "IMAGE" ? (
                                  <FileImage size={20} />
                                ) : (
                                  <FileText size={20} />
                                )}
                              </div>

                              <div className="documents-file-info">
                                <strong title={document.fileName}>
                                  {document.fileName}
                                </strong>
                                <span>
                                  {getDocumentTypeLabel(document.fileName)}
                                </span>
                              </div>
                            </div>
                          </td>

                          <td>
                            {application ? (
                              <div className="documents-application-cell">
                                <strong>
                                  {application.jobTitle || "Untitled role"}
                                </strong>
                                <span>
                                  <Building2 size={13} />
                                  {getApplicationCompany(application)}
                                </span>
                              </div>
                            ) : (
                              <span className="documents-unlinked">
                                Not linked
                              </span>
                            )}
                          </td>

                          <td className="documents-size-cell">
                            {formatFileSize(document.fileSize)}
                          </td>

                          <td>
                            <span className="documents-date">
                              <CalendarDays size={14} />
                              {formatDate(document.uploadedAt)}
                            </span>
                          </td>

                          <td>
                            <div className="documents-row-actions">
                              {["PDF", "IMAGE"].includes(category) && (
                                <button
                                  type="button"
                                  onClick={() => handlePreview(document)}
                                  title="Preview document"
                                  aria-label={`Preview ${document.fileName}`}
                                  disabled={isExiting}
                                >
                                  <Eye size={16} />
                                </button>
                              )}

                              <button
                                type="button"
                                onClick={() => handleDownload(document)}
                                title="Download document"
                                aria-label={`Download ${document.fileName}`}
                                disabled={isExiting}
                              >
                                <Download size={16} />
                              </button>

                              <button
                                type="button"
                                className="documents-row-actions__delete"
                                onClick={() => setDeleteTarget(document)}
                                title="Delete document"
                                aria-label={`Delete ${document.fileName}`}
                                disabled={isExiting}
                              >
                                <Trash2 size={16} />
                              </button>
                            </div>
                          </td>
                        </tr>
                      );
                    },
                  )}
                </tbody>
              </table>
            </div>
          ) : (
            <div className="documents-state">
              <div className="documents-state__icon">
                <FolderOpen size={31} />
              </div>
              <h3>
                {isFiltered
                  ? "No matching documents"
                  : "Your document library is empty"}
              </h3>
              <p>
                {isFiltered
                  ? "Try changing your search or filters."
                  : "Upload your resume, cover letters and other job-related files to get started."}
              </p>

              {isFiltered ? (
                <button
                  type="button"
                  onClick={clearFilters}
                  className="documents-state__button"
                >
                  Clear filters
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  className="documents-state__button"
                >
                  <Upload size={16} />
                  Upload your first document
                </button>
              )}
            </div>
          )}
        </section>

        {/* PREVIEW MODAL */}

        {previewDocument && (
          <div
            className="documents-modal-overlay"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) closePreview();
            }}
          >
            <section
              className="documents-preview-modal"
              role="dialog"
              aria-modal="true"
              aria-labelledby="documents-preview-title"
            >
              <header className="documents-modal-header">
                <div>
                  <span>DOCUMENT PREVIEW</span>
                  <h2 id="documents-preview-title">
                    {previewDocument.fileName}
                  </h2>
                </div>

                <button
                  type="button"
                  onClick={closePreview}
                  aria-label="Close preview"
                >
                  <X size={20} />
                </button>
              </header>

              <div className="documents-preview-content">
                {previewLoading ? (
                  <div className="documents-state">
                    <RefreshCw size={25} className="documents-spin" />
                    <p>Preparing preview...</p>
                  </div>
                ) : previewError ? (
                  <div className="documents-state documents-state--error">
                    <AlertCircle size={28} />
                    <p>{previewError}</p>
                  </div>
                ) : previewUrl &&
                  getFileCategory(previewDocument.fileName) === "PDF" ? (
                  <iframe
                    src={previewUrl}
                    title={previewDocument.fileName}
                    className="documents-pdf-preview"
                  />
                ) : previewUrl ? (
                  <img
                    src={previewUrl}
                    alt={previewDocument.fileName}
                    className="documents-image-preview"
                  />
                ) : null}
              </div>

              <footer className="documents-modal-footer">
                <button
                  type="button"
                  className="documents-modal-secondary"
                  onClick={closePreview}
                >
                  Close
                </button>

                <button
                  type="button"
                  className="documents-modal-primary"
                  onClick={() => handleDownload(previewDocument)}
                >
                  <Download size={16} />
                  Download
                </button>
              </footer>
            </section>
          </div>
        )}

        {/* DELETE MODAL */}

        {deleteTarget &&
          createPortal(
            <div
              className="documents-modal-overlay documents-delete-overlay"
              onMouseDown={(event) => {
                if (
                  event.target === event.currentTarget &&
                  !deleteDocument.isPending
                ) {
                  setDeleteTarget(null);
                }
              }}
            >
              <section
                className="documents-confirm-modal"
                role="alertdialog"
                aria-modal="true"
                aria-labelledby="documents-delete-title"
                aria-describedby="documents-delete-description"
              >
                <div className="documents-confirm-modal__icon">
                  <Trash2 size={24} />
                </div>

                <h2 id="documents-delete-title">Delete this document?</h2>

                <p id="documents-delete-description">
                  This file will be permanently deleted. This action cannot be
                  undone.
                </p>

                <div className="documents-confirm-target">
                  <FileText size={19} />
                  <strong>{deleteTarget.fileName}</strong>
                </div>

                <div className="documents-confirm-actions">
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(null)}
                    disabled={deleteDocument.isPending}
                  >
                    Keep document
                  </button>

                  <button
                    type="button"
                    className="documents-confirm-delete"
                    onClick={handleDelete}
                    disabled={deleteDocument.isPending}
                  >
                    {deleteDocument.isPending ? (
                      <>
                        <RefreshCw size={15} className="documents-spin" />
                        Deleting...
                      </>
                    ) : (
                      <>
                        <Trash2 size={15} />
                        Delete document
                      </>
                    )}
                  </button>
                </div>
              </section>
            </div>,
            document.body,
          )}
      </main>
    </DashboardLayout>
  );
}

export default Documents;
