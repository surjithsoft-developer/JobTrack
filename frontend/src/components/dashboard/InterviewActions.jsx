import { useEffect, useRef, useState } from "react";
import { CalendarPlus, CalendarDays, ChevronDown } from "lucide-react";

function InterviewActions({ onSchedule, onView, disabled = false }) {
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

  const handleAction = (callback) => {
    setIsOpen(false);
    callback?.();
  };

  return (
    <div
      className={`interview-actions ${isOpen ? "interview-actions--open" : ""}`}
      ref={dropdownRef}
    >
      <button
        type="button"
        className="interview-actions__trigger"
        onClick={() => setIsOpen((previous) => !previous)}
        disabled={disabled}
        aria-haspopup="menu"
        aria-expanded={isOpen}
      >
        <CalendarDays size={16} />
        <span>Interviews</span>
        <ChevronDown
          size={15}
          className={isOpen ? "interview-actions__chevron--open" : ""}
        />
      </button>

      {isOpen && (
        <div className="interview-actions__menu" role="menu">
          <button
            type="button"
            role="menuitem"
            onClick={() => handleAction(onSchedule)}
          >
            <CalendarPlus size={17} />
            <span>
              <strong>Schedule Interview</strong>
              <small>Create a new interview</small>
            </span>
          </button>

          <button
            type="button"
            role="menuitem"
            onClick={() => handleAction(onView)}
          >
            <CalendarDays size={17} />
            <span>
              <strong>View Interviews</strong>
              <small>See interview history</small>
            </span>
          </button>
        </div>
      )}
    </div>
  );
}

export default InterviewActions;
