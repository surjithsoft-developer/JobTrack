import { useEffect, useMemo, useRef, useState } from "react";
import { createPortal } from "react-dom";
import {
  Bell,
  BellRing,
  CalendarDays,
  Check,
  CheckCircle2,
  Clock3,
  AlertCircle,
  Plus,
  Search,
  RefreshCw,
  Pencil,
  Trash2,
  X,
  BriefcaseBusiness,
  Filter,
  FileText,
  RotateCcw,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
} from "lucide-react";

import {
  useReminders,
  useCreateReminder,
  useUpdateReminder,
  useUpdateReminderCompletion,
  useDeleteReminder,
} from "../../hooks/useReminders";
import { useApplications } from "../../hooks/useApplications";
import DashboardLayout from "../../components/dashboard/DashboardLayout";

import "../../styles/reminders/Reminders.css";

const FILTERS = ["ALL", "PENDING", "COMPLETED", "OVERDUE"];
const REMINDER_TRANSITION_DURATION = 280;

const initialForm = {
  applicationId: "",
  title: "",
  description: "",
  reminderAt: "",
};

/* ---------------- CUSTOM DROPDOWN ---------------- */

function CustomDropdown({
  options,
  value,
  onChange,
  placeholder = "Select an option",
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

  const handleSelect = (option) => {
    onChange(option.value);
    setIsOpen(false);
  };

  return (
    <div
      ref={dropdownRef}
      className={`reminder-custom-dropdown ${className} ${
        isOpen ? "is-open" : ""
      } ${disabled ? "is-disabled" : ""}`}
    >
      <button
        type="button"
        className="reminder-custom-dropdown__trigger"
        onClick={() => !disabled && setIsOpen((previous) => !previous)}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
        disabled={disabled}
      >
        <span className={!selectedOption ? "is-placeholder" : ""}>
          {selectedOption?.label || placeholder}
        </span>

        <ChevronDown size={17} className="reminder-custom-dropdown__chevron" />
      </button>

      {isOpen && (
        <div
          className="reminder-custom-dropdown__menu"
          role="listbox"
          aria-label={ariaLabel}
        >
          {options.map((option) => {
            const isSelected = String(option.value) === String(value);

            return (
              <button
                key={option.value}
                type="button"
                role="option"
                aria-selected={isSelected}
                className={`reminder-custom-dropdown__option ${
                  isSelected ? "is-selected" : ""
                }`}
                onClick={() => handleSelect(option)}
              >
                <span>{option.label}</span>
                {isSelected && <Check size={16} />}
              </button>
            );
          })}

          {options.length === 0 && (
            <div className="reminder-custom-dropdown__empty">
              No options available
            </div>
          )}
        </div>
      )}
    </div>
  );
}

/* ---------------- CUSTOM DATE TIME PICKER ---------------- */

function ReminderDateTimePicker({ value, onChange }) {
  const [isOpen, setIsOpen] = useState(false);

  const [selectedDate, setSelectedDate] = useState("");
  const [selectedHour, setSelectedHour] = useState("");
  const [selectedMinute, setSelectedMinute] = useState("");

  const [currentMonth, setCurrentMonth] = useState(() => new Date());

  const pickerRef = useRef(null);
  const panelRef = useRef(null);

  const hours = useMemo(
    () =>
      Array.from({ length: 24 }, (_, index) => String(index).padStart(2, "0")),
    [],
  );

  const minutes = useMemo(
    () =>
      Array.from({ length: 60 }, (_, index) => String(index).padStart(2, "0")),
    [],
  );

  useEffect(() => {
    const date = value?.split("T")[0] || "";
    const time = value?.split("T")[1]?.slice(0, 5) || "";

    setSelectedDate(date);
    setSelectedHour(time.slice(0, 2));
    setSelectedMinute(time.slice(3, 5));

    if (date) {
      setCurrentMonth(new Date(`${date}T12:00:00`));
    }
  }, [value]);

  useEffect(() => {
    if (!isOpen) return undefined;

    const handleOutsideClick = (event) => {
      if (!pickerRef.current?.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("pointerdown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("pointerdown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [isOpen]);

  const year = currentMonth.getFullYear();
  const month = currentMonth.getMonth();

  const firstDay = new Date(year, month, 1).getDay();
  const daysInMonth = new Date(year, month + 1, 0).getDate();

  const pad = (number) => String(number).padStart(2, "0");

  const formatDate = (day) => `${year}-${pad(month + 1)}-${pad(day)}`;

  const today = new Date();
  const todayString = [
    today.getFullYear(),
    pad(today.getMonth() + 1),
    pad(today.getDate()),
  ].join("-");

  const completeSelection = (date, hour, minute) => {
    if (!date || !hour || !minute) return;

    onChange(`${date}T${hour}:${minute}`);
    setIsOpen(false);
  };

  const selectDate = (day) => {
    const date = formatDate(day);

    setSelectedDate(date);

    if (selectedHour && selectedMinute) {
      completeSelection(date, selectedHour, selectedMinute);
    }
  };

  const selectHour = (hour) => {
    setSelectedHour(hour);
    setSelectedMinute("");
  };

  const selectMinute = (minute) => {
    if (!selectedHour) return;

    setSelectedMinute(minute);

    if (selectedDate) {
      completeSelection(selectedDate, selectedHour, minute);
    }
  };

  const changeMonth = (offset) => {
    setCurrentMonth(new Date(year, month + offset, 1));
  };

  const displayValue = value
    ? (() => {
        const [datePart, timePart] = value.split("T");

        if (!datePart || !timePart) return "Select date and time";

        const [y, m, d] = datePart.split("-").map(Number);
        const [h, min] = timePart.split(":").map(Number);

        const localDate = new Date(y, m - 1, d, h, min);

        return localDate.toLocaleString("en-IN", {
          day: "2-digit",
          month: "short",
          year: "numeric",
          hour: "2-digit",
          minute: "2-digit",
        });
      })()
    : "Select date and time";

  return (
    <div className="jt-datetime" ref={pickerRef}>
      <button
        type="button"
        className="jt-datetime__trigger"
        aria-expanded={isOpen}
        aria-haspopup="dialog"
        onClick={() => setIsOpen((previous) => !previous)}
      >
        <span>{displayValue}</span>
        <CalendarDays size={17} />
      </button>

      {isOpen && (
        <div
          ref={panelRef}
          className="jt-datetime__panel"
          role="dialog"
          aria-label="Choose reminder date and time"
        >
          <div className="jt-datetime__month">
            <button
              type="button"
              onClick={() => changeMonth(-1)}
              aria-label="Previous month"
            >
              <ChevronLeft size={18} />
            </button>

            <strong>
              {currentMonth.toLocaleString("en-IN", {
                month: "long",
                year: "numeric",
              })}
            </strong>

            <button
              type="button"
              onClick={() => changeMonth(1)}
              aria-label="Next month"
            >
              <ChevronRight size={18} />
            </button>
          </div>

          <div className="jt-datetime__calendar">
            {["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"].map((day) => (
              <span key={day} className="jt-datetime__weekday">
                {day}
              </span>
            ))}

            {Array.from({ length: firstDay }, (_, index) => (
              <span key={`empty-${index}`} />
            ))}

            {Array.from({ length: daysInMonth }, (_, index) => {
              const day = index + 1;
              const date = formatDate(day);
              const isPast = date < todayString;

              return (
                <button
                  key={date}
                  type="button"
                  disabled={isPast}
                  className={`jt-datetime__day ${
                    selectedDate === date ? "jt-datetime__day--selected" : ""
                  }`}
                  aria-pressed={selectedDate === date}
                  onClick={() => selectDate(day)}
                >
                  {day}
                </button>
              );
            })}
          </div>

          <div className="jt-datetime__time">
            <div className="jt-datetime__time-heading">
              <Clock3 size={16} />
              <span>Select time</span>
            </div>

            <div className="jt-datetime__time-display">
              {selectedHour || "--"}:{selectedMinute || "--"}
            </div>

            <div className="jt-datetime__time-grid">
              <div className="jt-datetime__time-column">
                <span className="jt-datetime__time-label">Hours</span>

                <div
                  className="jt-datetime__time-options"
                  aria-label="Select hour"
                >
                  {hours.map((hour) => (
                    <button
                      key={hour}
                      type="button"
                      aria-pressed={selectedHour === hour}
                      className={`jt-datetime__time-option ${
                        selectedHour === hour
                          ? "jt-datetime__time-option--selected"
                          : ""
                      }`}
                      onClick={() => selectHour(hour)}
                    >
                      {hour}
                    </button>
                  ))}
                </div>
              </div>

              <div className="jt-datetime__time-column">
                <span className="jt-datetime__time-label">Minutes</span>

                <div
                  className="jt-datetime__time-options"
                  aria-label="Select minute"
                >
                  {minutes.map((minute) => (
                    <button
                      key={minute}
                      type="button"
                      disabled={!selectedHour}
                      aria-pressed={selectedMinute === minute}
                      className={`jt-datetime__time-option ${
                        selectedMinute === minute
                          ? "jt-datetime__time-option--selected"
                          : ""
                      }`}
                      onClick={() => selectMinute(minute)}
                    >
                      {minute}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>

          <p className="jt-datetime__hint">
            Select a date and time to continue.
          </p>
        </div>
      )}
    </div>
  );
}

/* ---------------- COUNT UP ANIMATION ---------------- */

function CountUp({ value, duration = 1000 }) {
  const [count, setCount] = useState(0);

  useEffect(() => {
    const target = Number(value) || 0;

    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      setCount(target);
      return;
    }

    let startTime = null;
    let animationFrame;

    const animate = (timestamp) => {
      if (!startTime) startTime = timestamp;

      const progress = Math.min((timestamp - startTime) / duration, 1);
      const easedProgress = 1 - Math.pow(1 - progress, 3);

      setCount(Math.floor(easedProgress * target));

      if (progress < 1) {
        animationFrame = requestAnimationFrame(animate);
      } else {
        setCount(target);
      }
    };

    setCount(0);
    animationFrame = requestAnimationFrame(animate);

    return () => cancelAnimationFrame(animationFrame);
  }, [value, duration]);

  return <strong className="reminder-stat-card__count">{count}</strong>;
}

/* ---------------- HELPERS ---------------- */

function getReminderStatus(reminder) {
  if (reminder.completed) return "COMPLETED";

  const reminderDate = new Date(reminder.reminderAt);

  if (reminderDate < new Date()) return "OVERDUE";

  return "PENDING";
}

function formatDate(value) {
  if (!value) return "No date";

  return new Date(value).toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatTime(value) {
  if (!value) return "";

  return new Date(value).toLocaleTimeString("en-IN", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

function getApplicationInfo(applicationId, applications) {
  const application = applications.find(
    (item) => String(item.id) === String(applicationId),
  );

  if (!application) {
    return {
      jobTitle: "Application unavailable",
      companyName: "Unknown company",
    };
  }

  return {
    jobTitle: application.jobTitle || "Untitled position",
    companyName:
      application.company?.name ||
      application.companyName ||
      application.company?.companyName ||
      "Company not specified",
  };
}

function toDateTimeLocal(value) {
  if (!value) return "";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "";

  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60000);

  return localDate.toISOString().slice(0, 16);
}

/* ---------------- REMINDER LIST TRANSITIONS ---------------- */

function useReminderListTransitions(filteredReminders) {
  const [displayedReminders, setDisplayedReminders] = useState(() =>
    filteredReminders.map((reminder) => ({
      reminder,
      isEntering: false,
      isExiting: false,
    })),
  );

  useEffect(() => {
    setDisplayedReminders((previous) => {
      const previousMap = new Map(
        previous.map((item) => [String(item.reminder.id), item]),
      );

      const nextIds = new Set(
        filteredReminders.map((reminder) => String(reminder.id)),
      );

      const visibleItems = filteredReminders.map((reminder) => {
        const existing = previousMap.get(String(reminder.id));

        if (existing) {
          return {
            reminder,
            isEntering: false,
            isExiting: false,
          };
        }

        return {
          reminder,
          isEntering: true,
          isExiting: false,
        };
      });

      const exitingItems = previous
        .filter((item) => !nextIds.has(String(item.reminder.id)))
        .map((item) => ({
          ...item,
          isEntering: false,
          isExiting: true,
        }));

      return [...visibleItems, ...exitingItems];
    });
  }, [filteredReminders]);

  useEffect(() => {
    const hasTransitions = displayedReminders.some(
      (item) => item.isEntering || item.isExiting,
    );

    if (!hasTransitions) return undefined;

    const timeout = window.setTimeout(() => {
      setDisplayedReminders((previous) =>
        previous
          .filter((item) => !item.isExiting)
          .map((item) => ({
            ...item,
            isEntering: false,
          })),
      );
    }, REMINDER_TRANSITION_DURATION);

    return () => window.clearTimeout(timeout);
  }, [displayedReminders]);

  return displayedReminders;
}

/* ---------------- REMINDER MODAL ---------------- */

function ReminderModal({ reminder, applications, onClose, onSave, isSaving }) {
  const [formData, setFormData] = useState(() => ({
    applicationId: reminder?.applicationId
      ? String(reminder.applicationId)
      : "",
    title: reminder?.title || "",
    description: reminder?.description || "",
    reminderAt: toDateTimeLocal(reminder?.reminderAt),
  }));

  const [error, setError] = useState("");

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

    if (!formData.title.trim()) {
      setError("Please enter a reminder title.");
      return;
    }

    if (!formData.applicationId) {
      setError("Please select an application.");
      return;
    }

    if (!formData.reminderAt) {
      setError("Please select a reminder date and time.");
      return;
    }

    const reminderDate = new Date(formData.reminderAt);

    if (Number.isNaN(reminderDate.getTime())) {
      setError("Please select a valid reminder date and time.");
      return;
    }

    try {
      await onSave({
        applicationId: Number(formData.applicationId),
        title: formData.title.trim(),
        description: formData.description.trim(),
        reminderAt: formData.reminderAt,
      });
    } catch (err) {
      setError(
        err.response?.data?.message ||
          err.message ||
          "Unable to save reminder.",
      );
    }
  };

  const applicationOptions = applications.map((application) => {
    const info = getApplicationInfo(application.id, applications);

    return {
      value: String(application.id),
      label: `${info.jobTitle} — ${info.companyName}`,
    };
  });

  return createPortal(
    <div
      className="reminder-modal-backdrop"
      style={{
        "--reminder-card": "var(--surface-primary)",
        "--reminder-surface": "var(--surface-secondary)",
        "--reminder-hover": "var(--surface-tertiary)",
        "--reminder-border": "var(--border-primary)",
        "--reminder-border-soft": "var(--border-secondary)",
        "--reminder-text": "var(--text-primary)",
        "--reminder-muted": "var(--text-secondary)",
        "--reminder-subtle": "var(--text-muted)",
        "--reminder-accent": "var(--brand-primary)",
        "--reminder-accent-hover": "var(--brand-hover)",
      }}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSaving) {
          onClose();
        }
      }}
    >
      <section
        className="reminder-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="reminder-modal-title"
      >
        <header className="reminder-modal__header">
          <div className="reminder-modal__heading-icon">
            <BellRing size={22} />
          </div>

          <div className="reminder-modal__heading-content">
            <span className="reminder-eyebrow">
              {reminder ? "UPDATE REMINDER" : "STAY ORGANIZED"}
            </span>

            <h2 id="reminder-modal-title">
              {reminder ? "Edit Reminder" : "Create Reminder"}
            </h2>

            <p>Never miss an important job search activity.</p>
          </div>

          <button
            type="button"
            className="reminder-icon-button"
            onClick={onClose}
            disabled={isSaving}
            aria-label="Close modal"
          >
            <X size={19} />
          </button>
        </header>

        <form onSubmit={handleSubmit}>
          <div className="reminder-modal__body">
            <div className="reminder-form-field">
              <label htmlFor="reminder-title">
                Reminder title <span>*</span>
              </label>

              <input
                id="reminder-title"
                name="title"
                value={formData.title}
                onChange={handleChange}
                placeholder="e.g. Follow up with recruiter"
                maxLength={255}
                required
              />
            </div>

            <div className="reminder-form-field">
              <label>
                Related application <span>*</span>
              </label>

              <CustomDropdown
                options={applicationOptions}
                value={formData.applicationId}
                onChange={(value) =>
                  handleChange({
                    target: {
                      name: "applicationId",
                      value,
                    },
                  })
                }
                placeholder="Select an application"
                ariaLabel="Related application"
                className="reminder-application-dropdown"
              />

              {applications.length === 0 && (
                <small>Add a job application before creating a reminder.</small>
              )}
            </div>

            <div className="reminder-form-field">
              <label>
                Reminder date and time <span>*</span>
              </label>

              <ReminderDateTimePicker
                value={formData.reminderAt}
                onChange={(value) =>
                  setFormData((previous) => ({
                    ...previous,
                    reminderAt: value,
                  }))
                }
              />
            </div>

            <div className="reminder-form-field">
              <label htmlFor="reminder-description">Description</label>

              <textarea
                id="reminder-description"
                name="description"
                value={formData.description}
                onChange={handleChange}
                placeholder="Add additional details..."
                rows={4}
              />
            </div>

            {error && (
              <div className="reminder-form-error" role="alert">
                <AlertCircle size={16} />
                {error}
              </div>
            )}
          </div>

          <footer className="reminder-modal__footer">
            <button
              type="button"
              className="reminder-button reminder-button--secondary"
              onClick={onClose}
              disabled={isSaving}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="reminder-button reminder-button--primary"
              disabled={isSaving || applications.length === 0}
            >
              {isSaving ? (
                <>
                  <RefreshCw size={16} className="reminder-spin" />
                  Saving...
                </>
              ) : (
                <>
                  <Check size={17} />
                  {reminder ? "Save Changes" : "Create Reminder"}
                </>
              )}
            </button>
          </footer>
        </form>
      </section>
    </div>,
    document.body,
  );
}

/* ---------------- DELETE MODAL ---------------- */

function DeleteModal({ reminder, onClose, onConfirm, isDeleting }) {
  return createPortal(
    <div
      className="reminder-modal-backdrop reminder-modal-backdrop--delete"
      style={{
        "--reminder-card": "var(--surface-primary)",
        "--reminder-surface": "var(--surface-secondary)",
        "--reminder-hover": "var(--surface-tertiary)",
        "--reminder-border": "var(--border-primary)",
        "--reminder-border-soft": "var(--border-secondary)",
        "--reminder-text": "var(--text-primary)",
        "--reminder-muted": "var(--text-secondary)",
        "--reminder-subtle": "var(--text-muted)",
        "--reminder-accent": "var(--brand-primary)",
        "--reminder-accent-hover": "var(--brand-hover)",
      }}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isDeleting) {
          onClose();
        }
      }}
    >
      <section
        className="reminder-delete-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="reminder-delete-title"
      >
        <div className="reminder-delete-modal__icon">
          <Trash2 size={23} />
        </div>

        <h2 id="reminder-delete-title">Delete reminder?</h2>

        <p>
          Are you sure you want to delete <strong>{reminder.title}</strong>?
          This action cannot be undone.
        </p>

        <div className="reminder-delete-modal__actions">
          <button
            type="button"
            className="reminder-button reminder-button--secondary"
            onClick={onClose}
            disabled={isDeleting}
          >
            Keep reminder
          </button>

          <button
            type="button"
            className="reminder-button reminder-button--danger"
            onClick={onConfirm}
            disabled={isDeleting}
          >
            {isDeleting ? "Deleting..." : "Delete reminder"}
          </button>
        </div>
      </section>
    </div>,
    document.body,
  );
}

/* ---------------- REMINDER CARD ---------------- */

function ReminderCard({
  reminder,
  applications,
  onEdit,
  onDelete,
  onToggleComplete,
  isUpdating,
}) {
  const status = getReminderStatus(reminder);

  const applicationInfo = getApplicationInfo(
    reminder.applicationId,
    applications,
  );

  return (
    <article className={`reminder-card reminder-card--${status.toLowerCase()}`}>
      <div className="reminder-card__main">
        <div className="reminder-card__icon">
          {status === "COMPLETED" ? (
            <CheckCircle2 size={21} />
          ) : status === "OVERDUE" ? (
            <AlertCircle size={21} />
          ) : (
            <Bell size={21} />
          )}
        </div>

        <div className="reminder-card__content">
          <div className="reminder-card__title-row">
            <h3>{reminder.title}</h3>

            <span
              className={`reminder-status reminder-status--${status.toLowerCase()}`}
            >
              {status === "COMPLETED"
                ? "Completed"
                : status === "OVERDUE"
                  ? "Overdue"
                  : "Pending"}
            </span>
          </div>

          {reminder.description && (
            <p className="reminder-card__description">{reminder.description}</p>
          )}

          <div className="reminder-card__application">
            <BriefcaseBusiness size={14} />
            <span>{applicationInfo.jobTitle}</span>
            <span className="reminder-card__separator">·</span>
            <span>{applicationInfo.companyName}</span>
          </div>

          <div className="reminder-card__date">
            <CalendarDays size={14} />
            <span>{formatDate(reminder.reminderAt)}</span>
            <Clock3 size={14} />
            <span>{formatTime(reminder.reminderAt)}</span>
          </div>
        </div>
      </div>

      <div className="reminder-card__actions">
        <button
          type="button"
          className={`reminder-icon-button ${
            reminder.completed
              ? "reminder-icon-button--reopen"
              : "reminder-icon-button--complete"
          }`}
          onClick={() => onToggleComplete(reminder)}
          disabled={isUpdating}
          aria-label={
            reminder.completed
              ? `Reopen ${reminder.title}`
              : `Complete ${reminder.title}`
          }
          title={reminder.completed ? "Reopen reminder" : "Mark as completed"}
        >
          {reminder.completed ? (
            <RotateCcw size={16} />
          ) : (
            <CheckCircle2 size={17} />
          )}
        </button>

        <button
          type="button"
          className="reminder-icon-button"
          onClick={() => onEdit(reminder)}
          aria-label={`Edit ${reminder.title}`}
          title="Edit reminder"
        >
          <Pencil size={16} />
        </button>

        <button
          type="button"
          className="reminder-icon-button reminder-icon-button--danger"
          onClick={() => onDelete(reminder)}
          aria-label={`Delete ${reminder.title}`}
          title="Delete reminder"
        >
          <Trash2 size={16} />
        </button>
      </div>
    </article>
  );
}

/* ---------------- MAIN PAGE ---------------- */

function Reminders() {
  const {
    data: reminderData = [],
    isLoading,
    isError,
    error,
    refetch,
    isRefetching,
  } = useReminders();

  const { data: applicationData = [], isLoading: applicationsLoading } =
    useApplications();

  const createReminder = useCreateReminder();
  const updateReminder = useUpdateReminder();
  const deleteReminder = useDeleteReminder();
  const updateReminderCompletion = useUpdateReminderCompletion();

  const reminders = Array.isArray(reminderData)
    ? reminderData
    : reminderData?.content || [];

  const applications = Array.isArray(applicationData)
    ? applicationData
    : applicationData?.content || [];

  const [activeFilter, setActiveFilter] = useState("ALL");
  const [searchTerm, setSearchTerm] = useState("");
  const [sortBy, setSortBy] = useState("NEWEST");

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingReminder, setEditingReminder] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [successMessage, setSuccessMessage] = useState("");

  const isSaving = createReminder.isPending || updateReminder.isPending;
  const isAnyModalOpen = isModalOpen || Boolean(deleteTarget);

  useEffect(() => {
    if (!isAnyModalOpen) return undefined;

    const previousOverflow = document.body.style.overflow;
    const previousPaddingRight = document.body.style.paddingRight;

    document.body.style.overflow = "hidden";

    const handleEscape = (event) => {
      if (event.key !== "Escape") return;

      if (deleteTarget && !deleteReminder.isPending) {
        setDeleteTarget(null);
      } else if (isModalOpen && !isSaving) {
        setIsModalOpen(false);
        setEditingReminder(null);
      }
    };

    document.addEventListener("keydown", handleEscape);

    return () => {
      document.body.style.overflow = previousOverflow;
      document.body.style.paddingRight = previousPaddingRight;
      document.removeEventListener("keydown", handleEscape);
    };
  }, [
    isAnyModalOpen,
    deleteTarget,
    deleteReminder.isPending,
    isModalOpen,
    isSaving,
  ]);

  const counts = useMemo(() => {
    const result = {
      ALL: reminders.length,
      PENDING: 0,
      COMPLETED: 0,
      OVERDUE: 0,
    };

    reminders.forEach((reminder) => {
      result[getReminderStatus(reminder)] += 1;
    });

    return result;
  }, [reminders]);

  const filteredReminders = useMemo(() => {
    let result = [...reminders];

    if (activeFilter !== "ALL") {
      result = result.filter(
        (reminder) => getReminderStatus(reminder) === activeFilter,
      );
    }

    const query = searchTerm.trim().toLowerCase();

    if (query) {
      result = result.filter((reminder) => {
        const applicationInfo = getApplicationInfo(
          reminder.applicationId,
          applications,
        );

        return [
          reminder.title,
          reminder.description,
          applicationInfo.jobTitle,
          applicationInfo.companyName,
        ]
          .filter(Boolean)
          .some((value) => value.toLowerCase().includes(query));
      });
    }

    result.sort((a, b) => {
      const dateA = new Date(a.reminderAt).getTime();
      const dateB = new Date(b.reminderAt).getTime();

      if (sortBy === "OLDEST") {
        return new Date(a.createdAt) - new Date(b.createdAt);
      }

      if (sortBy === "DUE_DATE") {
        return dateA - dateB;
      }

      return new Date(b.createdAt) - new Date(a.createdAt);
    });

    return result;
  }, [reminders, applications, activeFilter, searchTerm, sortBy]);

  const displayedReminders = useReminderListTransitions(filteredReminders);

  const handleSave = async (reminderData) => {
    if (editingReminder) {
      await updateReminder.mutateAsync({
        reminderId: editingReminder.id,
        reminderData,
      });

      setSuccessMessage("Reminder updated successfully.");
    } else {
      await createReminder.mutateAsync(reminderData);

      setSuccessMessage("Reminder created successfully.");
    }

    setIsModalOpen(false);
    setEditingReminder(null);
  };

  const handleToggleComplete = async (reminder) => {
    try {
      await updateReminderCompletion.mutateAsync({
        reminderId: reminder.id,
        completed: !reminder.completed,
      });

      setSuccessMessage(
        reminder.completed
          ? "Reminder reopened successfully."
          : "Reminder marked as completed.",
      );
    } catch (err) {
      setSuccessMessage(
        err.response?.data?.message || "Unable to update reminder status.",
      );
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;

    try {
      await deleteReminder.mutateAsync(deleteTarget.id);
      setDeleteTarget(null);
      setSuccessMessage("Reminder deleted successfully.");
    } catch (err) {
      setSuccessMessage(
        err.response?.data?.message || "Unable to delete reminder.",
      );
    }
  };

  const openCreateModal = () => {
    setEditingReminder(null);
    setIsModalOpen(true);
  };

  const openEditModal = (reminder) => {
    setEditingReminder(reminder);
    setIsModalOpen(true);
  };

  const clearSearch = () => setSearchTerm("");

  const sortOptions = [
    { value: "NEWEST", label: "Newest first" },
    { value: "OLDEST", label: "Oldest first" },
    { value: "DUE_DATE", label: "Due date" },
  ];

  const hasDisplayedReminders = displayedReminders.length > 0;

  return (
    <DashboardLayout>
      <main className="reminders-page">
        <header className="reminders-header">
          <div>
            <span className="reminder-eyebrow">STAY ON TRACK</span>
            <h1>Reminders</h1>
            <p>Keep important follow-ups and job search tasks organized.</p>
          </div>

          <button
            type="button"
            className="reminder-button reminder-button--primary reminders-create-button"
            onClick={openCreateModal}
            disabled={applicationsLoading || applications.length === 0}
          >
            <Plus size={18} />
            New Reminder
          </button>
        </header>

        {successMessage && (
          <div className="reminder-success-message" role="status">
            <CheckCircle2 size={17} />
            <span>{successMessage}</span>
            <button
              type="button"
              onClick={() => setSuccessMessage("")}
              aria-label="Dismiss message"
            >
              <X size={16} />
            </button>
          </div>
        )}

        <section className="reminder-stats">
          <article className="reminder-stat-card">
            <div className="reminder-stat-card__icon reminder-stat-card__icon--total">
              <BellRing size={20} />
            </div>
            <div>
              <span>Total reminders</span>
              <CountUp value={counts.ALL} />
            </div>
          </article>

          <article className="reminder-stat-card">
            <div className="reminder-stat-card__icon reminder-stat-card__icon--pending">
              <Clock3 size={20} />
            </div>
            <div>
              <span>Pending</span>
              <CountUp value={counts.PENDING} />
            </div>
          </article>

          <article className="reminder-stat-card">
            <div className="reminder-stat-card__icon reminder-stat-card__icon--overdue">
              <AlertCircle size={20} />
            </div>
            <div>
              <span>Overdue</span>
              <CountUp value={counts.OVERDUE} />
            </div>
          </article>

          <article className="reminder-stat-card">
            <div className="reminder-stat-card__icon reminder-stat-card__icon--completed">
              <CheckCircle2 size={20} />
            </div>
            <div>
              <span>Completed</span>
              <CountUp value={counts.COMPLETED} />
            </div>
          </article>
        </section>

        <section className="reminders-content">
          <div className="reminders-toolbar">
            <div className="reminders-search">
              <Search size={18} />

              <input
                type="search"
                value={searchTerm}
                onChange={(event) => setSearchTerm(event.target.value)}
                placeholder="Search reminders, jobs or companies..."
                aria-label="Search reminders"
              />

              {searchTerm && (
                <button
                  type="button"
                  onClick={clearSearch}
                  aria-label="Clear search"
                >
                  <X size={16} />
                </button>
              )}
            </div>

            <div className="reminders-sort">
              <Filter size={16} />

              <CustomDropdown
                options={sortOptions}
                value={sortBy}
                onChange={setSortBy}
                ariaLabel="Sort reminders"
                className="reminders-sort-dropdown"
              />
            </div>

            <button
              type="button"
              className="reminders-refresh"
              onClick={() => refetch()}
              disabled={isRefetching}
              aria-label="Refresh reminders"
              title="Refresh"
            >
              <RefreshCw
                size={17}
                className={isRefetching ? "reminder-spin" : ""}
              />
            </button>
          </div>

          <div className="reminders-filter-tabs">
            {FILTERS.map((filter) => (
              <button
                key={filter}
                type="button"
                className={`reminders-filter-tab ${
                  activeFilter === filter ? "is-active" : ""
                }`}
                onClick={() => setActiveFilter(filter)}
              >
                {filter.charAt(0) + filter.slice(1).toLowerCase()}
                <span>{counts[filter]}</span>
              </button>
            ))}
          </div>

          {isLoading || applicationsLoading ? (
            <div className="reminders-loading">
              <RefreshCw size={25} className="reminder-spin" />
              <p>Loading reminders...</p>
            </div>
          ) : isError ? (
            <div className="reminders-state">
              <div className="reminders-state__icon">
                <AlertCircle size={27} />
              </div>
              <h3>Unable to load reminders</h3>
              <p>
                {error?.message || "Something went wrong. Please try again."}
              </p>
              <button
                type="button"
                className="reminder-button reminder-button--primary"
                onClick={() => refetch()}
                disabled={isRefetching}
              >
                <RefreshCw size={16} />
                Try Again
              </button>
            </div>
          ) : filteredReminders.length === 0 && !hasDisplayedReminders ? (
            <div className="reminders-state">
              <div className="reminders-state__icon">
                {reminders.length === 0 ? (
                  <Bell size={28} />
                ) : (
                  <Search size={28} />
                )}
              </div>

              <h3>
                {reminders.length === 0
                  ? "No reminders yet"
                  : "No matching reminders"}
              </h3>

              <p>
                {reminders.length === 0
                  ? "Create your first reminder to stay on top of your job search."
                  : "Try changing your search or filter."}
              </p>

              {reminders.length === 0 && applications.length > 0 && (
                <button
                  type="button"
                  className="reminder-button reminder-button--primary"
                  onClick={openCreateModal}
                >
                  <Plus size={17} />
                  Create Reminder
                </button>
              )}

              {reminders.length > 0 && (
                <button
                  type="button"
                  className="reminder-button reminder-button--secondary"
                  onClick={() => {
                    setSearchTerm("");
                    setActiveFilter("ALL");
                  }}
                >
                  Clear filters
                </button>
              )}
            </div>
          ) : (
            <div className="reminders-list">
              <div className="reminders-list__heading">
                <div>
                  <h2>Your reminders</h2>
                  <p>
                    Showing {filteredReminders.length} of {reminders.length}{" "}
                    reminders
                  </p>
                </div>
              </div>

              <div className="reminders-list__items">
                {displayedReminders.map(
                  ({ reminder, isEntering, isExiting }) => (
                    <div
                      key={reminder.id}
                      className={`reminder-list-item ${
                        isEntering ? "is-entering" : ""
                      } ${isExiting ? "is-exiting" : ""}`}
                      aria-hidden={isExiting ? "true" : undefined}
                    >
                      <ReminderCard
                        reminder={reminder}
                        applications={applications}
                        onEdit={openEditModal}
                        onDelete={setDeleteTarget}
                        onToggleComplete={handleToggleComplete}
                        isUpdating={updateReminderCompletion.isPending}
                      />
                    </div>
                  ),
                )}
              </div>
            </div>
          )}
        </section>

        {applications.length === 0 && !applicationsLoading && (
          <div className="reminders-no-applications">
            <FileText size={19} />
            <span>
              You need at least one active job application to create a reminder.
            </span>
          </div>
        )}

        {isModalOpen && (
          <ReminderModal
            reminder={editingReminder}
            applications={applications}
            onClose={() => {
              setIsModalOpen(false);
              setEditingReminder(null);
            }}
            onSave={handleSave}
            isSaving={isSaving}
          />
        )}

        {deleteTarget && (
          <DeleteModal
            reminder={deleteTarget}
            onClose={() => setDeleteTarget(null)}
            onConfirm={handleDelete}
            isDeleting={deleteReminder.isPending}
          />
        )}
      </main>
    </DashboardLayout>
  );
}

export default Reminders;
