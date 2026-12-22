import {
  CalendarDays,
  Clock3,
  Video,
  MapPin,
  ArrowUpRight,
  AlertCircle,
  RefreshCw,
} from "lucide-react";

import { useUpcomingInterviews } from "../../hooks/useUpcomingInterviews";

function formatDate(dateValue) {
  const date = new Date(dateValue);

  return date.toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

function formatTime(dateValue) {
  const date = new Date(dateValue);

  return date.toLocaleTimeString("en-IN", {
    hour: "numeric",
    minute: "2-digit",
    hour12: true,
  });
}

function getCountdown(dateValue) {
  const now = new Date();
  const interviewDate = new Date(dateValue);

  const difference = interviewDate.getTime() - now.getTime();

  if (difference <= 0) {
    return "Starting now";
  }

  const days = Math.floor(difference / (1000 * 60 * 60 * 24));
  const hours = Math.floor(
    (difference % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60),
  );

  if (days === 0) {
    return hours === 0 ? "In less than an hour" : `In ${hours} hours`;
  }

  if (days === 1) {
    return "Tomorrow";
  }

  return `In ${days} days`;
}

function UpcomingInterviews() {
  const {
    data: interviews = [],
    isLoading,
    isError,
    error,
    refetch,
    isRefetching,
  } = useUpcomingInterviews();

  return (
    <section className="upcoming-interviews">
      <div className="upcoming-interviews__header">
        <div>
          <p className="dashboard-eyebrow">STAY PREPARED</p>
          <h2>Upcoming Interviews</h2>
          <p>Keep an eye on your next interview opportunities.</p>
        </div>

        <div className="upcoming-interviews__count">
          {interviews.length} upcoming
        </div>
      </div>

      {isLoading ? (
        <div className="upcoming-interviews__state">
          <RefreshCw size={20} className="dashboard-spin" />
          <span>Loading upcoming interviews...</span>
        </div>
      ) : isError ? (
        <div className="upcoming-interviews__state upcoming-interviews__state--error">
          <AlertCircle size={20} />
          <span>{error?.message || "Unable to load upcoming interviews."}</span>

          <button
            type="button"
            onClick={() => refetch()}
            disabled={isRefetching}
          >
            Try Again
          </button>
        </div>
      ) : interviews.length === 0 ? (
        <div className="upcoming-interviews__empty">
          <div className="upcoming-interviews__empty-icon">
            <CalendarDays size={25} />
          </div>

          <h3>No upcoming interviews</h3>

          <p>
            Your scheduled interviews will appear here. Stay ready for your next
            opportunity!
          </p>
        </div>
      ) : (
        <div className="upcoming-interviews__list">
          {interviews.map((interview, index) => (
            <article
              className={`upcoming-interview-card ${
                index === 0 ? "upcoming-interview-card--next" : ""
              }`}
              key={interview.id}
            >
              <div className="upcoming-interview-card__date">
                <CalendarDays size={19} />
                <span>{formatDate(interview.scheduledAt)}</span>
              </div>

              <div className="upcoming-interview-card__content">
                <div className="upcoming-interview-card__heading">
                  <div>
                    <h3>{interview.jobTitle}</h3>

                    <p>
                      {interview.interviewRound || "Interview"}
                      {interview.interviewType
                        ? ` · ${interview.interviewType}`
                        : ""}
                    </p>
                  </div>

                  <span className="upcoming-interview-card__countdown">
                    {getCountdown(interview.scheduledAt)}
                  </span>
                </div>

                <div className="upcoming-interview-card__metadata">
                  <span>
                    <Clock3 size={15} />
                    {formatTime(interview.scheduledAt)}
                  </span>

                  {interview.durationMinutes && (
                    <span>{interview.durationMinutes} min</span>
                  )}

                  {interview.meetingLink ? (
                    <a
                      href={interview.meetingLink}
                      target="_blank"
                      rel="noopener noreferrer"
                    >
                      <Video size={15} />
                      Join meeting
                      <ArrowUpRight size={13} />
                    </a>
                  ) : interview.location ? (
                    <span>
                      <MapPin size={15} />
                      {interview.location}
                    </span>
                  ) : null}
                </div>

                {interview.interviewerName && (
                  <p className="upcoming-interview-card__interviewer">
                    Interviewer: {interview.interviewerName}
                  </p>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

export default UpcomingInterviews;
