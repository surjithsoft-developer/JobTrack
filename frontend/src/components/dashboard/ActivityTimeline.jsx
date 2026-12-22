import {
  Activity,
  AlertCircle,
  Bell,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  Clock3,
  FileText,
  RefreshCw,
  StickyNote,
} from "lucide-react";

import "../../styles/dashboard/ActivityTimeline.css";

function getActivityIcon(activity) {
  const type = activity.entityType?.toUpperCase() || "";
  const action = activity.action?.toUpperCase() || "";

  if (type.includes("APPLICATION") || action.includes("APPLICATION")) {
    return BriefcaseBusiness;
  }

  if (type.includes("COMPANY") || action.includes("COMPANY")) {
    return Building2;
  }

  if (type.includes("INTERVIEW") || action.includes("INTERVIEW")) {
    return CalendarDays;
  }

  if (type.includes("DOCUMENT") || action.includes("DOCUMENT")) {
    return FileText;
  }

  if (type.includes("NOTE") || action.includes("NOTE")) {
    return StickyNote;
  }

  if (type.includes("REMINDER") || action.includes("REMINDER")) {
    return Bell;
  }

  return Activity;
}

function formatActivityDate(value) {
  if (!value) return "Date unavailable";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "Date unavailable";

  return date.toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

function ActivityTimeline({
  activities = [],
  isLoading = false,
  isError = false,
  error,
  onRetry,
  limit,
  title = "Activity Timeline",
  subtitle = "Stay updated with your recent activity.",
}) {
  const displayedActivities =
    typeof limit === "number" ? activities.slice(0, limit) : activities;

  return (
    <section className="activity-timeline">
      <div className="activity-timeline__header">
        <div>
          <h2>{title}</h2>
          <p>{subtitle}</p>
        </div>

        <span className="activity-timeline__count">
          {activities.length}{" "}
          {activities.length === 1 ? "activity" : "activities"}
        </span>
      </div>

      {isLoading ? (
        <div className="activity-timeline__state">
          <RefreshCw size={19} className="dashboard-spin" />
          <span>Loading activities...</span>
        </div>
      ) : isError ? (
        <div className="activity-timeline__state activity-timeline__state--error">
          <AlertCircle size={19} />
          <span>{error?.message || "Unable to load activities."}</span>

          {onRetry && (
            <button type="button" onClick={onRetry}>
              Try Again
            </button>
          )}
        </div>
      ) : displayedActivities.length === 0 ? (
        <div className="activity-timeline__empty">
          <div className="activity-timeline__empty-icon">
            <Clock3 size={24} />
          </div>
          <h3>No activity yet</h3>
          <p>Your job tracking activities will appear here.</p>
        </div>
      ) : (
        <div className="activity-timeline__list">
          {displayedActivities.map((activity) => {
            const Icon = getActivityIcon(activity);

            return (
              <article className="activity-timeline__item" key={activity.id}>
                <div className="activity-timeline__icon">
                  <Icon size={17} />
                </div>

                <div className="activity-timeline__content">
                  <p className="activity-timeline__description">
                    {activity.description ||
                      activity.action ||
                      "Activity recorded"}
                  </p>

                  <span className="activity-timeline__date">
                    <Clock3 size={13} />
                    {formatActivityDate(activity.createdAt)}
                  </span>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}

export default ActivityTimeline;
