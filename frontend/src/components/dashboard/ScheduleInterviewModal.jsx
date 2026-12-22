import { useEffect, useId, useRef, useState } from "react";
import { createPortal } from "react-dom";

import {
  X,
  CalendarPlus,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  LoaderCircle,
  AlertCircle,
  ChevronDown,
  Check,
} from "lucide-react";

import { useCreateInterview } from "../../hooks/useCreateInterview";

/* =========================================
   JOBTRACK - INTERVIEW TYPE DROPDOWN
========================================= */

const interviewTypeOptions = [
  { value: "TECHNICAL", label: "Technical" },
  { value: "HR", label: "HR" },
  { value: "MANAGERIAL", label: "Managerial" },
  { value: "BEHAVIORAL", label: "Behavioral" },
  { value: "OTHER", label: "Other" },
];

function InterviewTypeDropdown({ value, onChange }) {
  const [isOpen, setIsOpen] = useState(false);

  const dropdownRef = useRef(null);
  const triggerRef = useRef(null);
  const optionRefs = useRef([]);
  const listboxId = useId();

  const selectedIndex = interviewTypeOptions.findIndex(
    (option) => option.value === value,
  );

  const selectedOption = interviewTypeOptions[selectedIndex];

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
        triggerRef.current?.focus();
      }
    };

    document.addEventListener("pointerdown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("pointerdown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const openAtIndex = (index) => {
    setIsOpen(true);

    requestAnimationFrame(() => {
      optionRefs.current[index]?.focus();
    });
  };

  const handleSelect = (newValue) => {
    onChange(newValue);
    setIsOpen(false);
    triggerRef.current?.focus();
  };

  const handleOptionKeyDown = (event, index) => {
    let nextIndex = index;

    switch (event.key) {
      case "ArrowDown":
        nextIndex = (index + 1) % interviewTypeOptions.length;
        break;

      case "ArrowUp":
        nextIndex =
          (index - 1 + interviewTypeOptions.length) %
          interviewTypeOptions.length;
        break;

      case "Home":
        nextIndex = 0;
        break;

      case "End":
        nextIndex = interviewTypeOptions.length - 1;
        break;

      default:
        return;
    }

    event.preventDefault();
    optionRefs.current[nextIndex]?.focus();
  };

  return (
    <div className="interview-type-dropdown" ref={dropdownRef}>
      <button
        ref={triggerRef}
        type="button"
        className="interview-type-dropdown__trigger"
        role="combobox"
        aria-label="Interview type"
        aria-expanded={isOpen}
        aria-controls={listboxId}
        aria-haspopup="listbox"
        onClick={() => {
          if (isOpen) {
            setIsOpen(false);
          } else {
            openAtIndex(Math.max(selectedIndex, 0));
          }
        }}
        onKeyDown={(event) => {
          if (
            !isOpen &&
            ["ArrowDown", "ArrowUp", "Enter", " "].includes(event.key)
          ) {
            event.preventDefault();
            openAtIndex(Math.max(selectedIndex, 0));
          }
        }}
      >
        <span>{selectedOption?.label || "Select interview type"}</span>

        <ChevronDown
          size={17}
          className={isOpen ? "interview-type-dropdown__chevron--open" : ""}
        />
      </button>

      {isOpen && (
        <div
          id={listboxId}
          className="interview-type-dropdown__menu"
          role="listbox"
          aria-label="Interview type options"
        >
          {interviewTypeOptions.map((option, index) => (
            <button
              key={option.value}
              ref={(element) => {
                optionRefs.current[index] = element;
              }}
              type="button"
              role="option"
              aria-selected={value === option.value}
              tabIndex={-1}
              className={`interview-type-dropdown__option ${
                value === option.value
                  ? "interview-type-dropdown__option--selected"
                  : ""
              }`}
              onClick={() => handleSelect(option.value)}
              onKeyDown={(event) => handleOptionKeyDown(event, index)}
            >
              <span>{option.label}</span>

              {value === option.value && <Check size={16} />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

/* =========================================
   JOBTRACK - CUSTOM DATE TIME PICKER
========================================= */

function InterviewDateTimePicker({ value, onChange }) {
  const [isOpen, setIsOpen] = useState(false);

  const initialDate = value ? value.split("T")[0] : "";
  const initialTime = value ? value.split("T")[1] : "";

  const [selectedDate, setSelectedDate] = useState(initialDate);
  const [selectedTime, setSelectedTime] = useState(initialTime);

  const [selectedHour, setSelectedHour] = useState(
    initialTime ? initialTime.slice(0, 2) : "",
  );

  const [selectedMinute, setSelectedMinute] = useState(
    initialTime ? initialTime.slice(3, 5) : "",
  );

  const hours = Array.from({ length: 24 }, (_, index) =>
    String(index).padStart(2, "0"),
  );

  const minutes = Array.from({ length: 60 }, (_, index) =>
    String(index).padStart(2, "0"),
  );

  const [currentMonth, setCurrentMonth] = useState(
    initialDate ? new Date(`${initialDate}T12:00:00`) : new Date(),
  );

  const triggerRef = useRef(null);
  const pickerRef = useRef(null);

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

  useEffect(() => {
    const handleOutside = (event) => {
      if (pickerRef.current && !pickerRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
        triggerRef.current?.focus();
      }
    };

    document.addEventListener("pointerdown", handleOutside);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("pointerdown", handleOutside);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const completeSelection = (date, time) => {
    if (!date || !time) return;

    setSelectedDate(date);
    setSelectedTime(time);
    setSelectedHour(time.slice(0, 2));
    setSelectedMinute(time.slice(3, 5));

    onChange(`${date}T${time}`);

    setIsOpen(false);
    triggerRef.current?.focus();
  };

  const selectDate = (day) => {
    const date = formatDate(day);

    setSelectedDate(date);

    if (selectedTime) {
      completeSelection(date, selectedTime);
    }
  };

  const selectHour = (hour) => {
    setSelectedHour(hour);
    setSelectedMinute("");
    setSelectedTime("");
  };

  const selectMinute = (minute) => {
    if (!selectedHour) return;

    const time = `${selectedHour}:${minute}`;

    setSelectedMinute(minute);
    setSelectedTime(time);

    if (selectedDate) {
      completeSelection(selectedDate, time);
    }
  };

  const changeMonth = (offset) => {
    setCurrentMonth(new Date(year, month + offset, 1));
  };

  const displayValue = value
    ? new Date(value).toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
      })
    : "Select date and time";

  return (
    <div className="jt-datetime" ref={pickerRef}>
      <button
        ref={triggerRef}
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
        <div className="jt-datetime__panel">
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

              return (
                <button
                  key={date}
                  type="button"
                  disabled={date < todayString}
                  className={
                    selectedDate === date
                      ? "jt-datetime__day jt-datetime__day--selected"
                      : "jt-datetime__day"
                  }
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

/* =========================================
   JOBTRACK - SCHEDULE INTERVIEW MODAL
========================================= */

function ScheduleInterviewModal({ application, onClose }) {
  const createInterview = useCreateInterview();

  const [formData, setFormData] = useState({
    interviewType: "TECHNICAL",
    interviewRound: "",
    scheduledAt: "",
    durationMinutes: 60,
    meetingLink: "",
    location: "",
    interviewerName: "",
    notes: "",
  });

  const [errorMessage, setErrorMessage] = useState("");

  // Keep the modal centered relative to the viewport
  // and prevent background scrolling while it is open.
  useEffect(() => {
    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    const handleEscape = (event) => {
      if (event.key === "Escape" && !createInterview.isPending) {
        onClose();
      }
    };

    document.addEventListener("keydown", handleEscape);

    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", handleEscape);
    };
  }, [onClose, createInterview.isPending]);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setErrorMessage("");

    if (!formData.scheduledAt) {
      setErrorMessage("Please select an interview date and time.");
      return;
    }

    const scheduledDate = new Date(formData.scheduledAt);

    if (Number.isNaN(scheduledDate.getTime())) {
      setErrorMessage("Please select a valid interview date and time.");
      return;
    }

    if (scheduledDate <= new Date()) {
      setErrorMessage("Interview date and time must be in the future.");
      return;
    }

    const duration = Number(formData.durationMinutes);

    if (!Number.isInteger(duration) || duration < 1) {
      setErrorMessage("Duration must be at least 1 minute.");
      return;
    }

    const interviewData = {
      applicationId: application.id,
      interviewType: formData.interviewType,
      interviewRound: formData.interviewRound.trim() || null,
      scheduledAt: formData.scheduledAt,
      durationMinutes: duration,
      meetingLink: formData.meetingLink.trim() || null,
      location: formData.location.trim() || null,
      interviewerName: formData.interviewerName.trim() || null,
      notes: formData.notes.trim() || null,
    };

    try {
      await createInterview.mutateAsync(interviewData);
      onClose();
    } catch (error) {
      setErrorMessage(
        error.response?.data?.message ||
          "Unable to schedule the interview. Please try again.",
      );
    }
  };

  return createPortal(
    <div
      className="schedule-interview-overlay"
      onMouseDown={(event) => {
        if (
          event.target === event.currentTarget &&
          !createInterview.isPending
        ) {
          onClose();
        }
      }}
    >
      <section
        className="schedule-interview-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="schedule-interview-title"
      >
        <header className="schedule-interview-modal__header">
          <div>
            <div className="schedule-interview-modal__icon">
              <CalendarPlus size={21} />
            </div>

            <h2 id="schedule-interview-title">Schedule Interview</h2>

            <p>
              Add an interview for <strong>{application.jobTitle}</strong>
            </p>
          </div>

          <button
            type="button"
            className="schedule-interview-modal__close"
            onClick={onClose}
            disabled={createInterview.isPending}
            aria-label="Close modal"
          >
            <X size={20} />
          </button>
        </header>

        <form onSubmit={handleSubmit}>
          <div className="schedule-interview-modal__body">
            <div className="schedule-interview-form__grid">
              <div className="schedule-interview-form__field">
                <label>Interview type</label>

                <InterviewTypeDropdown
                  value={formData.interviewType}
                  onChange={(newValue) => {
                    setFormData((previous) => ({
                      ...previous,
                      interviewType: newValue,
                    }));
                  }}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="interviewRound">Interview round</label>

                <input
                  id="interviewRound"
                  name="interviewRound"
                  value={formData.interviewRound}
                  onChange={handleChange}
                  placeholder="e.g. Technical Round 1"
                  maxLength={100}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label>Date and time *</label>

                <InterviewDateTimePicker
                  value={formData.scheduledAt}
                  onChange={(newValue) => {
                    setFormData((previous) => ({
                      ...previous,
                      scheduledAt: newValue,
                    }));
                  }}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="durationMinutes">Duration (minutes) *</label>

                <input
                  id="durationMinutes"
                  type="number"
                  name="durationMinutes"
                  min="1"
                  step="1"
                  value={formData.durationMinutes}
                  onChange={handleChange}
                  required
                />
              </div>

              <div className="schedule-interview-form__field schedule-interview-form__field--full">
                <label htmlFor="meetingLink">Meeting link</label>

                <input
                  id="meetingLink"
                  type="url"
                  name="meetingLink"
                  value={formData.meetingLink}
                  onChange={handleChange}
                  placeholder="https://meet.google.com/..."
                  maxLength={500}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="location">Location</label>

                <input
                  id="location"
                  name="location"
                  value={formData.location}
                  onChange={handleChange}
                  placeholder="Office location"
                  maxLength={255}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="interviewerName">Interviewer name</label>

                <input
                  id="interviewerName"
                  name="interviewerName"
                  value={formData.interviewerName}
                  onChange={handleChange}
                  placeholder="Interviewer name"
                  maxLength={150}
                />
              </div>

              <div className="schedule-interview-form__field schedule-interview-form__field--full">
                <label htmlFor="notes">Notes</label>

                <textarea
                  id="notes"
                  name="notes"
                  value={formData.notes}
                  onChange={handleChange}
                  placeholder="Add preparation notes or other details..."
                  rows={3}
                />
              </div>
            </div>

            {errorMessage && (
              <div className="schedule-interview-modal__error" role="alert">
                <AlertCircle size={17} />
                <span>{errorMessage}</span>
              </div>
            )}
          </div>

          <footer className="schedule-interview-modal__footer">
            <button
              type="button"
              className="schedule-interview-modal__cancel"
              onClick={onClose}
              disabled={createInterview.isPending}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="schedule-interview-modal__submit"
              disabled={createInterview.isPending}
            >
              {createInterview.isPending ? (
                <>
                  <LoaderCircle size={17} className="dashboard-spin" />
                  Scheduling...
                </>
              ) : (
                <>
                  <CalendarPlus size={17} />
                  Schedule Interview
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

export default ScheduleInterviewModal;