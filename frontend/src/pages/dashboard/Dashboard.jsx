import { useEffect, useState } from "react";
import {
  BriefcaseBusiness,
  Send,
  CalendarCheck,
  Trophy,
  XCircle,
  CalendarClock,
  BellRing,
  RefreshCw,
  AlertCircle,
  Plus,
  X,
} from "lucide-react";

import { createPortal } from "react-dom";

import { useAuth } from "../../context/AuthContext";
import { useDashboard } from "../../hooks/useDashboard";
import { useActivityLogs } from "../../hooks/useActivityLogs";
import { useCompanies } from "../../hooks/useCompanies";
import { useCreateCompany } from "../../hooks/useCreateCompany";
import { useCreateApplication } from "../../hooks/useCreateApplication";

import ApplicationDatePicker from "../../components/common/ApplicationDatePicker";

import RecentApplications from "../../components/dashboard/RecentApplications";
import UpcomingInterviews from "../../components/dashboard/UpcomingInterviews";
import ActivityTimeline from "../../components/dashboard/ActivityTimeline";
import DashboardLayout from "../../components/dashboard/DashboardLayout";

import "../../styles/dashboard/Dashboard.css";
import "../../styles/dashboard/UpcomingInterviews.css";
import "../../styles/dashboard/ActivityTimeline.css";

const statisticsConfig = [
  {
    title: "Total Applications",
    key: "totalApplications",
    icon: BriefcaseBusiness,
    color: "orange",
  },
  {
    title: "Applied",
    key: "appliedCount",
    icon: Send,
    color: "blue",
  },
  {
    title: "Interviews",
    key: "interviewCount",
    icon: CalendarCheck,
    color: "purple",
  },
  {
    title: "Offers",
    key: "offerCount",
    icon: Trophy,
    color: "green",
  },
  {
    title: "Rejected",
    key: "rejectedCount",
    icon: XCircle,
    color: "red",
  },
  {
    title: "Upcoming Interviews",
    key: "upcomingInterviews",
    icon: CalendarClock,
    color: "purple",
  },
  {
    title: "Pending Reminders",
    key: "pendingReminders",
    icon: BellRing,
    color: "blue",
  },
];

const initialFormData = {
  jobTitle: "",
  companyName: "",
  jobType: "",
  location: "",
  jobUrl: "",
  salaryMin: "",
  salaryMax: "",
  appliedAt: "",
  description: "",
};

function CountUp({ value, delay = 0 }) {
  const [count, setCount] = useState(0);

  useEffect(() => {
    const target = Number(value) || 0;
    let animationFrame;
    let timeout;

    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      setCount(target);
      return;
    }

    setCount(0);

    const duration = 1200;
    let startTime;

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

    timeout = setTimeout(() => {
      animationFrame = requestAnimationFrame(animate);
    }, delay);

    return () => {
      clearTimeout(timeout);
      cancelAnimationFrame(animationFrame);
    };
  }, [value, delay]);

  return <>{count.toLocaleString("en-IN")}</>;
}

function DashboardSkeleton() {
  return (
    <div
      className="dashboard-stats-grid"
      aria-label="Loading dashboard statistics"
      aria-busy="true"
    >
      {statisticsConfig.map((stat) => (
        <div className="dashboard-stat-skeleton" key={stat.key}>
          <div className="dashboard-skeleton dashboard-skeleton--title" />
          <div className="dashboard-skeleton dashboard-skeleton--value" />
          <div className="dashboard-skeleton dashboard-skeleton--caption" />
        </div>
      ))}
    </div>
  );
}

function ApplicationModal({ onClose, userId }) {
  const [formData, setFormData] = useState(initialFormData);
  const [submitError, setSubmitError] = useState("");

  const { data: companies = [], isLoading: companiesLoading } = useCompanies();

  const createCompany = useCreateCompany();
  const createApplication = useCreateApplication();

  const isSubmitting = createCompany.isPending || createApplication.isPending;

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSubmitError("");

    try {
      let companyId = null;
      const enteredCompanyName = formData.companyName.trim();

      if (enteredCompanyName) {
        const existingCompany = companies.find(
          (company) =>
            company.name.trim().toLowerCase() ===
            enteredCompanyName.toLowerCase(),
        );

        if (existingCompany) {
          companyId = existingCompany.id;
        } else {
          const newCompany = await createCompany.mutateAsync({
            name: enteredCompanyName,
          });

          companyId = newCompany.id;
        }
      }

      const applicationData = {
        jobTitle: formData.jobTitle.trim(),
        companyId,
        jobType: formData.jobType.trim() || null,
        location: formData.location.trim() || null,
        jobUrl: formData.jobUrl.trim() || null,
        salaryMin: formData.salaryMin ? Number(formData.salaryMin) : null,
        salaryMax: formData.salaryMax ? Number(formData.salaryMax) : null,
        appliedAt: formData.appliedAt || null,
        description: formData.description.trim() || null,
      };

      await createApplication.mutateAsync({
        userId,
        applicationData,
      });

      onClose();
    } catch (error) {
      setSubmitError(
        error.response?.data?.message ||
          error.message ||
          "Unable to save the application. Please try again.",
      );
    }
  };

  return (
    <div
      className="application-modal-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isSubmitting) {
          onClose();
        }
      }}
    >
      <section
        className="application-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="application-modal-title"
      >
        <header className="application-modal__header">
          <div>
            <p className="dashboard-eyebrow">NEW OPPORTUNITY</p>
            <h2 id="application-modal-title">Add Application</h2>
            <p>Keep track of your next career opportunity.</p>
          </div>

          <button
            type="button"
            className="application-modal__close"
            onClick={onClose}
            disabled={isSubmitting}
            aria-label="Close dialog"
          >
            <X size={20} />
          </button>
        </header>

        <form onSubmit={handleSubmit}>
          <div className="application-modal__body">
            <div className="application-form-field">
              <label htmlFor="jobTitle">
                Job Title <span>*</span>
              </label>
              <input
                id="jobTitle"
                name="jobTitle"
                value={formData.jobTitle}
                onChange={handleChange}
                placeholder="e.g. Java Developer"
                maxLength={150}
                required
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="companyName">Company</label>
              <input
                id="companyName"
                name="companyName"
                value={formData.companyName}
                onChange={handleChange}
                placeholder="Search or enter a company name"
                list="jobtrack-companies"
                autoComplete="off"
              />

              <datalist id="jobtrack-companies">
                {companies.map((company) => (
                  <option key={company.id} value={company.name} />
                ))}
              </datalist>

              <small>
                Select an existing company or enter a new company name.
              </small>
            </div>

            <div className="application-form-row">
              <div className="application-form-field">
                <label htmlFor="jobType">Job Type</label>
                <input
                  id="jobType"
                  name="jobType"
                  value={formData.jobType}
                  onChange={handleChange}
                  placeholder="e.g. Full-time"
                  maxLength={50}
                />
              </div>

              <div className="application-form-field">
                <label htmlFor="location">Location</label>
                <input
                  id="location"
                  name="location"
                  value={formData.location}
                  onChange={handleChange}
                  placeholder="e.g. Bengaluru"
                  maxLength={150}
                />
              </div>
            </div>

            <div className="application-form-field">
              <label htmlFor="jobUrl">Job Posting URL</label>
              <input
                id="jobUrl"
                name="jobUrl"
                type="url"
                value={formData.jobUrl}
                onChange={handleChange}
                placeholder="https://company.com/careers/job"
                maxLength={500}
              />
            </div>

            <div className="application-form-row">
              <div className="application-form-field">
                <label htmlFor="salaryMin">Minimum Salary</label>
                <input
                  id="salaryMin"
                  name="salaryMin"
                  type="number"
                  min="0"
                  step="0.01"
                  value={formData.salaryMin}
                  onChange={handleChange}
                  placeholder="e.g. 400000"
                />
              </div>

              <div className="application-form-field">
                <label htmlFor="salaryMax">Maximum Salary</label>
                <input
                  id="salaryMax"
                  name="salaryMax"
                  type="number"
                  min="0"
                  step="0.01"
                  value={formData.salaryMax}
                  onChange={handleChange}
                  placeholder="e.g. 600000"
                />
              </div>
            </div>

            <div className="application-form-field">
              <label htmlFor="appliedAt">Application Date</label>

              <ApplicationDatePicker
                id="appliedAt"
                value={formData.appliedAt}
                onChange={(value) =>
                  setFormData((previous) => ({
                    ...previous,
                    appliedAt: value,
                  }))
                }
              />
            </div>

            <div className="application-form-field">
              <label htmlFor="description">Description / Notes</label>
              <textarea
                id="description"
                name="description"
                value={formData.description}
                onChange={handleChange}
                placeholder="Add any useful notes about this opportunity..."
                rows={3}
              />
            </div>

            {companiesLoading && (
              <p className="application-modal__hint">
                Loading existing companies...
              </p>
            )}

            {submitError && (
              <p className="application-modal__error" role="alert">
                {submitError}
              </p>
            )}
          </div>

          <footer className="application-modal__footer">
            <button
              type="button"
              className="application-button application-button--secondary"
              onClick={onClose}
              disabled={isSubmitting}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="application-button application-button--primary"
              disabled={isSubmitting || companiesLoading}
            >
              {isSubmitting ? (
                <>
                  <RefreshCw size={16} className="dashboard-spin" />
                  Saving...
                </>
              ) : (
                <>
                  <Plus size={17} />
                  Save Application
                </>
              )}
            </button>
          </footer>
        </form>
      </section>
    </div>
  );
}

function Dashboard() {
  const { user } = useAuth();

  const {
    data: dashboard,
    isLoading,
    isError,
    error,
    refetch,
    isRefetching,
  } = useDashboard();

  const {
    data: activities = [],
    isLoading: activitiesLoading,
    isError: activitiesError,
    error: activitiesErrorDetails,
    refetch: refetchActivities,
  } = useActivityLogs();

  const [isApplicationModalOpen, setIsApplicationModalOpen] = useState(false);

  useEffect(() => {
    if (!isApplicationModalOpen) return;

    const previousOverflow = document.body.style.overflow;

    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [isApplicationModalOpen]);

  const firstName = user?.fullName?.trim().split(/\s+/)[0] || "there";

  return (
    <DashboardLayout>
      <section className="dashboard-overview">
        <header className="dashboard-welcome" data-reveal>
          <div className="dashboard-welcome__content">
            <p className="dashboard-eyebrow">YOUR WORKSPACE</p>

            <h1>Welcome back, {firstName}!</h1>

            <p className="dashboard-description">
              Track your job search journey and stay on top of every
              opportunity.
            </p>
          </div>

          <button
            type="button"
            className="dashboard-add-button"
            onClick={() => setIsApplicationModalOpen(true)}
          >
            <Plus size={19} />
            <span>Add Application</span>
          </button>
        </header>

        {isLoading ? (
          <DashboardSkeleton />
        ) : isError ? (
          <div className="dashboard-error" role="alert" data-reveal>
            <div className="dashboard-error__icon">
              <AlertCircle size={24} />
            </div>

            <div className="dashboard-error__content">
              <h3>Unable to load dashboard</h3>

              <p>
                {error?.message ||
                  "Something went wrong while loading your dashboard."}
              </p>

              <button
                type="button"
                onClick={() => refetch()}
                disabled={isRefetching}
              >
                <RefreshCw
                  size={16}
                  className={isRefetching ? "dashboard-spin" : ""}
                />
                {isRefetching ? "Retrying..." : "Try Again"}
              </button>
            </div>
          </div>
        ) : (
          <>
            <div className="dashboard-section-heading" data-reveal>
              <div>
                <h2>Application Statistics</h2>
                <p>Here's where your job search stands right now.</p>
              </div>
            </div>

            <div className="dashboard-stats-grid" data-reveal-stagger>
              {statisticsConfig.map((stat, index) => {
                const Icon = stat.icon;

                return (
                  <article
                    className={`dashboard-stat-card dashboard-stat-card--${stat.color}`}
                    key={stat.key}
                    style={{ "--jt-index": index }}
                  >
                    <div className="dashboard-stat-card__top">
                      <span className="dashboard-stat-card__title">
                        {stat.title}
                      </span>

                      <div className="dashboard-stat-card__icon">
                        <Icon size={21} strokeWidth={2} />
                      </div>
                    </div>

                    <p className="dashboard-stat-card__value">
                      <CountUp
                        value={dashboard?.[stat.key] ?? 0}
                        delay={index * 100}
                        start={true}
                      />
                    </p>

                    <span className="dashboard-stat-card__caption">
                      Current overview
                    </span>
                  </article>
                );
              })}
            </div>

            <RecentApplications />

            <UpcomingInterviews />

            <ActivityTimeline
              activities={activities}
              isLoading={activitiesLoading}
              isError={activitiesError}
              error={activitiesErrorDetails}
              onRetry={refetchActivities}
              limit={5}
              title="Recent Activity"
              subtitle="Your latest job tracking updates."
            />
          </>
        )}
      </section>

      {isApplicationModalOpen &&
        user?.id &&
        createPortal(
          <ApplicationModal
            userId={user.id}
            onClose={() => setIsApplicationModalOpen(false)}
          />,
          document.body,
        )}
    </DashboardLayout>
  );
}

export default Dashboard;
