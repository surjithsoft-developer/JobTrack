import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";

import {
  X,
  Pencil,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  LoaderCircle,
  AlertCircle,
  Check,
} from "lucide-react";

import { useUpdateInterview } from "../../hooks/useUpdateInterview";

/* =========================================
   JOBTRACK - CUSTOM DATE TIME PICKER
========================================= */

function InterviewDateTimePicker({ value, onChange, disabled }) {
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

  const [currentMonth, setCurrentMonth] = useState(
    initialDate ? new Date(`${initialDate}T12:00:00`) : new Date(),
  );

  const triggerRef = useRef(null);
  const pickerRef = useRef(null);

  const hours = Array.from({ length: 24 }, (_, index) =>
    String(index).padStart(2, "0"),
  );

  const minutes = Array.from({ length: 60 }, (_, index) =>
    String(index).padStart(2, "0"),
  );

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

  useEffect(() => {
    const nextDate = value ? value.split("T")[0] : "";
    const nextTime = value ? value.split("T")[1] : "";

    setSelectedDate(nextDate);
    setSelectedTime(nextTime);
    setSelectedHour(nextTime ? nextTime.slice(0, 2) : "");
    setSelectedMinute(nextTime ? nextTime.slice(3, 5) : "");

    if (nextDate) {
      setCurrentMonth(new Date(`${nextDate}T12:00:00`));
    }
  }, [value]);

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
        disabled={disabled}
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
                  disabled={date < todayString || disabled}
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
                      disabled={disabled}
                    >
                      {hour}
                      {selectedHour === hour && <Check size={13} />}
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
                      disabled={!selectedHour || disabled}
                      aria-pressed={selectedMinute === minute}
                      className={`jt-datetime__time-option ${
                        selectedMinute === minute
                          ? "jt-datetime__time-option--selected"
                          : ""
                      }`}
                      onClick={() => selectMinute(minute)}
                    >
                      {minute}
                      {selectedMinute === minute && <Check size={13} />}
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
   JOBTRACK - EDIT INTERVIEW MODAL
========================================= */

function EditInterviewModal({ interview, applicationId, onClose }) {
  const updateInterview = useUpdateInterview();

  const originalScheduledAt = interview.scheduledAt
    ? interview.scheduledAt.slice(0, 16)
    : "";

  const [formData, setFormData] = useState({
    interviewType: interview.interviewType || "TECHNICAL",
    interviewRound: interview.interviewRound || "",
    scheduledAt: originalScheduledAt,
    durationMinutes: interview.durationMinutes ?? 60,
    meetingLink: interview.meetingLink || "",
    location: interview.location || "",
    interviewerName: interview.interviewerName || "",
    notes: interview.notes || "",
  });

  const [errorMessage, setErrorMessage] = useState("");

  useEffect(() => {
    const handleKeyDown = (event) => {
      if (event.key === "Escape" && !updateInterview.isPending) {
        onClose();
      }
    };

    document.addEventListener("keydown", handleKeyDown);

    return () => {
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [onClose, updateInterview.isPending]);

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

    const selectedDate = new Date(formData.scheduledAt);

    if (Number.isNaN(selectedDate.getTime())) {
      setErrorMessage("Please select a valid interview date and time.");
      return;
    }

    if (
      formData.scheduledAt !== originalScheduledAt &&
      selectedDate <= new Date()
    ) {
      setErrorMessage("A new interview date and time must be in the future.");
      return;
    }

    const duration = Number(formData.durationMinutes);

    if (!Number.isInteger(duration) || duration < 1) {
      setErrorMessage("Duration must be at least 1 minute.");
      return;
    }

    const interviewData = {
      applicationId,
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
      await updateInterview.mutateAsync({
        interviewId: interview.id,
        applicationId,
        interviewData,
      });

      onClose();
    } catch (error) {
      setErrorMessage(
        error.response?.data?.message ||
          "Unable to update the interview. Please try again.",
      );
    }
  };

  return createPortal(
    <div
      className="schedule-interview-overlay"
      onMouseDown={(event) => {
        if (
          event.target === event.currentTarget &&
          !updateInterview.isPending
        ) {
          onClose();
        }
      }}
    >
      <section
        className="schedule-interview-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="edit-interview-title"
      >
        <header className="schedule-interview-modal__header">
          <div>
            <div className="schedule-interview-modal__icon">
              <Pencil size={21} />
            </div>

            <h2 id="edit-interview-title">Edit Interview</h2>

            <p>
              Update interview details for <strong>{interview.jobTitle}</strong>
            </p>
          </div>

          <button
            type="button"
            className="schedule-interview-modal__close"
            onClick={onClose}
            disabled={updateInterview.isPending}
            aria-label="Close modal"
          >
            <X size={20} />
          </button>
        </header>

        <form onSubmit={handleSubmit}>
          <div className="schedule-interview-modal__body">
            <div className="schedule-interview-form__grid">
              <div className="schedule-interview-form__field">
                <label htmlFor="editInterviewType">Interview type</label>

                <select
                  id="editInterviewType"
                  name="interviewType"
                  value={formData.interviewType}
                  onChange={handleChange}
                  disabled={updateInterview.isPending}
                >
                  <option value="TECHNICAL">Technical</option>
                  <option value="HR">HR</option>
                  <option value="MANAGERIAL">Managerial</option>
                  <option value="BEHAVIORAL">Behavioral</option>
                  <option value="OTHER">Other</option>
                </select>
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="editInterviewRound">Interview round</label>

                <input
                  id="editInterviewRound"
                  name="interviewRound"
                  value={formData.interviewRound}
                  onChange={handleChange}
                  placeholder="e.g. Technical Round 1"
                  maxLength={100}
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field schedule-interview-form__field--full">
                <label>Date and time *</label>

                <InterviewDateTimePicker
                  value={formData.scheduledAt}
                  onChange={(newValue) => {
                    setFormData((previous) => ({
                      ...previous,
                      scheduledAt: newValue,
                    }));
                  }}
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="editDurationMinutes">
                  Duration (minutes) *
                </label>

                <input
                  id="editDurationMinutes"
                  type="number"
                  name="durationMinutes"
                  min="1"
                  step="1"
                  value={formData.durationMinutes}
                  onChange={handleChange}
                  required
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field schedule-interview-form__field--full">
                <label htmlFor="editMeetingLink">Meeting link</label>

                <input
                  id="editMeetingLink"
                  type="url"
                  name="meetingLink"
                  value={formData.meetingLink}
                  onChange={handleChange}
                  placeholder="https://meet.google.com/..."
                  maxLength={500}
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="editLocation">Location</label>

                <input
                  id="editLocation"
                  name="location"
                  value={formData.location}
                  onChange={handleChange}
                  placeholder="Office location"
                  maxLength={255}
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field">
                <label htmlFor="editInterviewerName">Interviewer name</label>

                <input
                  id="editInterviewerName"
                  name="interviewerName"
                  value={formData.interviewerName}
                  onChange={handleChange}
                  placeholder="Interviewer name"
                  maxLength={150}
                  disabled={updateInterview.isPending}
                />
              </div>

              <div className="schedule-interview-form__field schedule-interview-form__field--full">
                <label htmlFor="editInterviewNotes">Notes</label>

                <textarea
                  id="editInterviewNotes"
                  name="notes"
                  value={formData.notes}
                  onChange={handleChange}
                  placeholder="Add preparation notes or other details..."
                  rows={3}
                  disabled={updateInterview.isPending}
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
              disabled={updateInterview.isPending}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="schedule-interview-modal__submit"
              disabled={updateInterview.isPending}
            >
              {updateInterview.isPending ? (
                <>
                  <LoaderCircle size={17} className="dashboard-spin" />
                  Updating...
                </>
              ) : (
                <>
                  <Pencil size={17} />
                  Save Changes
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

export default EditInterviewModal;
