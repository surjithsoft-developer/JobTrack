import { useEffect, useRef, useState } from "react";
import { CalendarDays, ChevronLeft, ChevronRight, X } from "lucide-react";

import "../../styles/shared/ApplicationDatePicker.css";

const WEEK_DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

function parseDate(value) {
  if (!value) return null;

  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);

  if (!match) return null;

  const [, year, month, day] = match;

  return new Date(Number(year), Number(month) - 1, Number(day));
}

function formatDate(date) {
  if (!date) return "";

  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function formatDisplayDate(value) {
  const date = parseDate(value);

  if (!date) return "Select application date";

  return date.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "long",
    year: "numeric",
  });
}

function ApplicationDatePicker({ value, onChange, id = "appliedAt" }) {
  const containerRef = useRef(null);

  const selectedDate = parseDate(value);

  const [isOpen, setIsOpen] = useState(false);
  const [visibleMonth, setVisibleMonth] = useState(() => {
    const initialDate = selectedDate || new Date();

    return new Date(initialDate.getFullYear(), initialDate.getMonth(), 1);
  });

  useEffect(() => {
    if (!isOpen) return;

    const handleOutsideClick = (event) => {
      if (
        containerRef.current &&
        !containerRef.current.contains(event.target)
      ) {
        setIsOpen(false);
      }
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    };

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("touchstart", handleOutsideClick);
    window.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("touchstart", handleOutsideClick);
      window.removeEventListener("keydown", handleEscape);
    };
  }, [isOpen]);

  useEffect(() => {
    if (!value) return;

    const date = parseDate(value);

    if (date) {
      setVisibleMonth(new Date(date.getFullYear(), date.getMonth(), 1));
    }
  }, [value]);

  const changeMonth = (direction) => {
    setVisibleMonth(
      (previous) =>
        new Date(previous.getFullYear(), previous.getMonth() + direction, 1),
    );
  };

  const selectDate = (date) => {
    onChange(formatDate(date));
    setIsOpen(false);
  };

  const clearDate = () => {
    onChange("");
    setIsOpen(false);
  };

  const year = visibleMonth.getFullYear();
  const month = visibleMonth.getMonth();

  const firstDay = new Date(year, month, 1).getDay();
  const mondayOffset = (firstDay + 6) % 7;

  const daysInMonth = new Date(year, month + 1, 0).getDate();

  const calendarDays = [
    ...Array(mondayOffset).fill(null),
    ...Array.from({ length: daysInMonth }, (_, index) => index + 1),
  ];

  while (calendarDays.length % 7 !== 0) {
    calendarDays.push(null);
  }

  const today = formatDate(new Date());

  return (
    <div className="application-date-picker" ref={containerRef}>
      <button
        type="button"
        id={id}
        className={`application-date-picker__trigger ${
          isOpen ? "application-date-picker__trigger--open" : ""
        }`}
        onClick={() => setIsOpen((previous) => !previous)}
        aria-expanded={isOpen}
        aria-haspopup="dialog"
      >
        <span
          className={`application-date-picker__value ${
            value ? "" : "application-date-picker__placeholder"
          }`}
        >
          <CalendarDays size={18} />
          {formatDisplayDate(value)}
        </span>

        <ChevronRight
          size={17}
          className={`application-date-picker__trigger-arrow ${
            isOpen ? "application-date-picker__trigger-arrow--open" : ""
          }`}
        />
      </button>

      {isOpen && (
        <div
          className="application-date-picker__panel"
          role="dialog"
          aria-label="Choose application date"
        >
          <div className="application-date-picker__header">
            <div>
              <span className="application-date-picker__eyebrow">
                SELECT DATE
              </span>

              <h3>
                {visibleMonth.toLocaleDateString("en-IN", {
                  month: "long",
                  year: "numeric",
                })}
              </h3>
            </div>

            <div className="application-date-picker__navigation">
              <button
                type="button"
                onClick={() => changeMonth(-1)}
                aria-label="Previous month"
              >
                <ChevronLeft size={18} />
              </button>

              <button
                type="button"
                onClick={() => changeMonth(1)}
                aria-label="Next month"
              >
                <ChevronRight size={18} />
              </button>
            </div>
          </div>

          <div className="application-date-picker__calendar">
            {WEEK_DAYS.map((day) => (
              <span className="application-date-picker__weekday" key={day}>
                {day}
              </span>
            ))}

            {calendarDays.map((day, index) => {
              if (!day) {
                return (
                  <span
                    className="application-date-picker__empty"
                    key={`empty-${index}`}
                  />
                );
              }

              const currentDate = new Date(year, month, day);
              const dateValue = formatDate(currentDate);

              const isSelected = dateValue === value;
              const isToday = dateValue === today;

              return (
                <button
                  type="button"
                  key={dateValue}
                  className={[
                    "application-date-picker__day",
                    isSelected ? "application-date-picker__day--selected" : "",
                    isToday ? "application-date-picker__day--today" : "",
                  ]
                    .filter(Boolean)
                    .join(" ")}
                  onClick={() => selectDate(currentDate)}
                  aria-pressed={isSelected}
                  aria-label={currentDate.toLocaleDateString("en-IN", {
                    day: "numeric",
                    month: "long",
                    year: "numeric",
                  })}
                >
                  {day}
                </button>
              );
            })}
          </div>

          <div className="application-date-picker__footer">
            <button
              type="button"
              className="application-date-picker__today"
              onClick={() => selectDate(new Date())}
            >
              Today
            </button>

            {value && (
              <button
                type="button"
                className="application-date-picker__clear"
                onClick={clearDate}
              >
                <X size={14} />
                Clear date
              </button>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default ApplicationDatePicker;
