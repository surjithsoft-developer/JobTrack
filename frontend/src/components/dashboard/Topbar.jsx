import { useEffect, useMemo, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { flushSync } from "react-dom";
import { useQuery } from "@tanstack/react-query";

import {
  Menu,
  Search,
  Bell,
  ChevronDown,
  Sun,
  Moon,
  UserRound,
  LogOut,
  CalendarClock,
  Clock3,
  AlertCircle,
  CheckCheck,
  BellRing,
  Building2,
  BriefcaseBusiness,
  FileText,
  X,
  ArrowUpRight,
  Command,
} from "lucide-react";

import { useAuth } from "../../context/AuthContext";
import { useTheme } from "../../context/ThemeContext";
import { useReminders } from "../../hooks/useReminders";
import { useUpcomingInterviews } from "../../hooks/useUpcomingInterviews";

import applicationService from "../../services/applicationService";
import companyService from "../../services/companyService";
import reminderService from "../../services/reminderService";
import documentService from "../../services/documentService";
import interviewService from "../../services/interviewService";

import "../../styles/dashboard/Topbar.css";

const INTERVIEW_STATUSES = ["SCHEDULED", "COMPLETED", "CANCELLED"];

function getPageDetails(pathname) {
  if (pathname.startsWith("/applications/")) {
    return { breadcrumb: "Applications", title: "Application Details" };
  }

  if (pathname === "/applications") {
    return { breadcrumb: "Workspace", title: "Applications" };
  }

  if (pathname.startsWith("/companies/")) {
    return { breadcrumb: "Companies", title: "Company Details" };
  }

  if (pathname === "/companies") {
    return { breadcrumb: "Workspace", title: "Companies" };
  }

  const pages = {
    "/dashboard": { breadcrumb: "Workspace", title: "Overview" },
    "/interviews": { breadcrumb: "Workspace", title: "Interviews" },
    "/documents": { breadcrumb: "Workspace", title: "Documents" },
    "/reminders": { breadcrumb: "Workspace", title: "Reminders" },
    "/settings": { breadcrumb: "Account", title: "Settings" },
    "/analytics": { breadcrumb: "Workspace", title: "Analytics" },
  };

  return (
    pages[pathname] || {
      breadcrumb: "Workspace",
      title: "JobTrack",
    }
  );
}

function getArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  return [];
}

function getText(value) {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : "";
}

function getInterviewCompany(interview) {
  return (
    interview.companyName ||
    interview.company?.name ||
    interview.application?.companyName ||
    interview.application?.company?.name ||
    ""
  );
}

function getApplicationCompany(application) {
  return (
    application.companyName ||
    application.company?.name ||
    application.company?.companyName ||
    ""
  );
}

function formatNotificationDate(value) {
  if (!value) return "Date not available";

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) return "Date not available";

  return date.toLocaleString("en-IN", {
    day: "numeric",
    month: "short",
    hour: "numeric",
    minute: "2-digit",
  });
}

function getNotificationStorageKey(user) {
  const identifier = user?.id || user?.email || "guest";
  return `jobtrack-read-notifications-${identifier}`;
}

function getSearchIcon(type) {
  switch (type) {
    case "Application":
      return <BriefcaseBusiness size={18} />;

    case "Company":
      return <Building2 size={18} />;

    case "Interview":
      return <CalendarClock size={18} />;

    case "Document":
      return <FileText size={18} />;

    case "Reminder":
      return <BellRing size={18} />;

    default:
      return <Search size={18} />;
  }
}

function Topbar({ onMenuClick }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();

  const navigate = useNavigate();
  const location = useLocation();

  const { data: remindersData, isLoading: remindersLoading } = useReminders();

  const { data: upcomingInterviewsData, isLoading: interviewsLoading } =
    useUpcomingInterviews();

  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const [isNotificationsOpen, setIsNotificationsOpen] = useState(false);
  const [isSearchOpen, setIsSearchOpen] = useState(false);

  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [readNotifications, setReadNotifications] = useState([]);
  const [readStateLoaded, setReadStateLoaded] = useState(false);

  const [searchQuery, setSearchQuery] = useState("");
  const [activeSearchIndex, setActiveSearchIndex] = useState(0);

  const profileRef = useRef(null);
  const notificationsRef = useRef(null);
  const searchInputRef = useRef(null);

  const fullName = user?.fullName || "My Account";
  const firstLetter = fullName.charAt(0).toUpperCase();
  const pageDetails = getPageDetails(location.pathname);

  const storageKey = getNotificationStorageKey(user);

  const reminders = getArray(remindersData);
  const upcomingInterviews = getArray(upcomingInterviewsData);

  /*
   * GLOBAL SEARCH QUERIES
   *
   * These use the same query keys and query functions as the existing pages.
   * Queries are enabled only while the search modal is open.
   */

  const applicationsQuery = useQuery({
    queryKey: ["applications", user?.id],
    queryFn: () => applicationService.getAllApplications(user.id),
    enabled: isSearchOpen && Boolean(user?.id),
  });

  const companiesQuery = useQuery({
    queryKey: ["companies"],
    queryFn: companyService.getAllCompanies,
    enabled: isSearchOpen,
  });

  const remindersQuery = useQuery({
    queryKey: ["reminders", user?.id],
    queryFn: () => reminderService.getAllReminders(user.id),
    enabled: isSearchOpen && Boolean(user?.id),
  });

  const documentsQuery = useQuery({
    queryKey: ["documents", user?.id],
    queryFn: () => documentService.getAllDocuments(user.id),
    enabled: isSearchOpen && Boolean(user?.id),
  });

  const interviewsQuery = useQuery({
    queryKey: ["allInterviews", user?.id],
    queryFn: async () => {
      const results = await Promise.all(
        INTERVIEW_STATUSES.map((status) =>
          interviewService.getInterviewsByStatus(status),
        ),
      );

      const uniqueInterviews = new Map();

      results.flat().forEach((interview) => {
        uniqueInterviews.set(interview.id, interview);
      });

      return Array.from(uniqueInterviews.values());
    },
    enabled: isSearchOpen && Boolean(user?.id),
  });

  const applications = getArray(applicationsQuery.data);
  const companies = getArray(companiesQuery.data);
  const searchReminders = getArray(remindersQuery.data);
  const documents = getArray(documentsQuery.data);
  const allInterviews = getArray(interviewsQuery.data);

  const isSearchLoading = [
    applicationsQuery,
    companiesQuery,
    remindersQuery,
    documentsQuery,
    interviewsQuery,
  ].some((query) => query.isLoading);

  const normalizedSearch = searchQuery.trim().toLowerCase();

  /*
   * BUILD SEARCH RESULTS
   */

  const searchGroups = useMemo(() => {
    if (!normalizedSearch) return [];

    const matches = (values) =>
      values.some((value) =>
        getText(value).toLowerCase().includes(normalizedSearch),
      );

    const groups = [
      {
        title: "Applications",
        type: "Application",
        items: applications
          .filter((application) =>
            matches([
              application.jobTitle,
              getApplicationCompany(application),
              application.location,
            ]),
          )
          .map((application) => ({
            key: `application-${application.id}`,
            type: "Application",
            title: application.jobTitle || "Untitled application",
            subtitle: [getApplicationCompany(application), application.location]
              .filter(Boolean)
              .join(" · "),
            destination: `/applications/${application.id}`,
          }))
          .slice(0, 5),
      },

      {
        title: "Companies",
        type: "Company",
        items: companies
          .filter((company) =>
            matches([company.name, company.industry, company.location]),
          )
          .map((company) => ({
            key: `company-${company.id}`,
            type: "Company",
            title: company.name || "Untitled company",
            subtitle: [company.industry, company.location]
              .filter(Boolean)
              .join(" · "),
            destination: `/companies/${company.id}`,
          }))
          .slice(0, 5),
      },

      {
        title: "Interviews",
        type: "Interview",
        items: allInterviews
          .filter((interview) =>
            matches([
              interview.jobTitle,
              getInterviewCompany(interview),
              interview.interviewRound,
              interview.interviewType,
              interview.interviewerName,
            ]),
          )
          .map((interview) => ({
            key: `interview-${interview.id}`,
            type: "Interview",
            title:
              interview.jobTitle ||
              interview.application?.jobTitle ||
              "Job interview",
            subtitle: [
              getInterviewCompany(interview),
              interview.interviewRound,
              interview.interviewType,
            ]
              .filter(Boolean)
              .join(" · "),
            destination: "/interviews",
          }))
          .slice(0, 5),
      },

      {
        title: "Documents",
        type: "Document",
        items: documents
          .filter((document) =>
            matches([
              document.fileName,
              document.application?.jobTitle,
              document.application?.companyName,
              document.application?.company?.name,
            ]),
          )
          .map((document) => ({
            key: `document-${document.id}`,
            type: "Document",
            title: document.fileName || "Untitled document",
            subtitle:
              document.application?.jobTitle ||
              document.application?.companyName ||
              "Your documents",
            destination: document.applicationId
              ? `/applications/${document.applicationId}`
              : "/documents",
          }))
          .slice(0, 5),
      },

      {
        title: "Reminders",
        type: "Reminder",
        items: searchReminders
          .filter((reminder) =>
            matches([
              reminder.title,
              reminder.description,
              reminder.application?.jobTitle,
              reminder.application?.companyName,
              reminder.application?.company?.name,
            ]),
          )
          .map((reminder) => ({
            key: `reminder-${reminder.id}`,
            type: "Reminder",
            title: reminder.title || "Untitled reminder",
            subtitle:
              reminder.description ||
              reminder.application?.jobTitle ||
              "Your reminder",
            destination: reminder.applicationId
              ? `/applications/${reminder.applicationId}`
              : "/reminders",
          }))
          .slice(0, 5),
      },
    ];

    return groups.filter((group) => group.items.length > 0);
  }, [
    normalizedSearch,
    applications,
    companies,
    allInterviews,
    documents,
    searchReminders,
  ]);

  const flatSearchResults = useMemo(
    () => searchGroups.flatMap((group) => group.items),
    [searchGroups],
  );

  const hasSearchErrors = [
    applicationsQuery,
    companiesQuery,
    remindersQuery,
    documentsQuery,
    interviewsQuery,
  ].some((query) => query.isError);

  /*
   * NOTIFICATION READ STATE
   */

  useEffect(() => {
    try {
      const storedValue = localStorage.getItem(storageKey);
      const parsedValue = storedValue ? JSON.parse(storedValue) : [];

      setReadNotifications(Array.isArray(parsedValue) ? parsedValue : []);
    } catch {
      setReadNotifications([]);
    }

    setReadStateLoaded(true);
  }, [storageKey]);

  useEffect(() => {
    if (!readStateLoaded) return;

    try {
      localStorage.setItem(storageKey, JSON.stringify(readNotifications));
    } catch (error) {
      console.error("Unable to save notification read status:", error);
    }
  }, [readNotifications, readStateLoaded, storageKey]);

  const notifications = useMemo(() => {
    const now = new Date();

    const reminderNotifications = reminders
      .filter((reminder) => !reminder.completed)
      .map((reminder) => {
        const reminderDate = new Date(reminder.reminderAt);
        const isOverdue =
          !Number.isNaN(reminderDate.getTime()) && reminderDate < now;

        return {
          id: `reminder-${reminder.id}`,
          type: "reminder",
          title: reminder.title || "Reminder",
          description:
            reminder.description ||
            "You have a pending job application reminder.",
          date: reminder.reminderAt,
          applicationId: reminder.applicationId,
          isOverdue,
          destination: reminder.applicationId
            ? `/applications/${reminder.applicationId}`
            : "/reminders",
        };
      });

    const interviewNotifications = upcomingInterviews.map((interview) => {
      const companyName =
        interview.companyName ||
        interview.company?.name ||
        interview.application?.companyName ||
        interview.application?.company?.name;

      const jobTitle =
        interview.jobTitle ||
        interview.application?.jobTitle ||
        "Job interview";

      return {
        id: `interview-${interview.id}`,
        type: "interview",
        title: "Upcoming interview",
        description: `${jobTitle}${companyName ? ` at ${companyName}` : ""}`,
        date: interview.scheduledAt,
        applicationId: interview.applicationId,
        isOverdue: false,
        destination: interview.applicationId
          ? `/applications/${interview.applicationId}`
          : "/interviews",
      };
    });

    return [...reminderNotifications, ...interviewNotifications].sort(
      (a, b) => {
        const dateA = new Date(a.date).getTime();
        const dateB = new Date(b.date).getTime();

        if (Number.isNaN(dateA)) return 1;
        if (Number.isNaN(dateB)) return -1;

        return dateA - dateB;
      },
    );
  }, [reminders, upcomingInterviews]);

  const unreadCount = notifications.filter(
    (notification) => !readNotifications.includes(notification.id),
  ).length;

  const isNotificationsLoading = remindersLoading || interviewsLoading;

  /*
   * SEARCH MODAL CONTROLS
   */

  const openSearch = () => {
    setIsSearchOpen(true);
    setIsProfileOpen(false);
    setIsNotificationsOpen(false);
    setSearchQuery("");
    setActiveSearchIndex(0);
  };

  const closeSearch = () => {
    setIsSearchOpen(false);
    setSearchQuery("");
    setActiveSearchIndex(0);
  };

  useEffect(() => {
    if (!isSearchOpen) return;

    const focusTimer = window.requestAnimationFrame(() => {
      searchInputRef.current?.focus();
    });

    return () => window.cancelAnimationFrame(focusTimer);
  }, [isSearchOpen]);

  useEffect(() => {
    setActiveSearchIndex(0);
  }, [searchQuery]);

  useEffect(() => {
    if (activeSearchIndex >= flatSearchResults.length) {
      setActiveSearchIndex(0);
    }
  }, [activeSearchIndex, flatSearchResults.length]);

  const handleSearchKeyDown = (event) => {
    if (event.key === "ArrowDown") {
      event.preventDefault();

      setActiveSearchIndex((current) =>
        flatSearchResults.length ? (current + 1) % flatSearchResults.length : 0,
      );
    }

    if (event.key === "ArrowUp") {
      event.preventDefault();

      setActiveSearchIndex((current) =>
        flatSearchResults.length
          ? (current - 1 + flatSearchResults.length) % flatSearchResults.length
          : 0,
      );
    }

    if (event.key === "Enter" && flatSearchResults.length > 0) {
      event.preventDefault();

      const selectedResult = flatSearchResults[activeSearchIndex];

      if (selectedResult) {
        closeSearch();
        navigate(selectedResult.destination);
      }
    }
  };

  const handleSearchResultClick = (result) => {
    closeSearch();
    navigate(result.destination);
  };

  /*
   * GLOBAL KEYBOARD SHORTCUTS
   */

  useEffect(() => {
    const handleKeyDown = (event) => {
      const isSearchShortcut =
        (event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k";

      if (isSearchShortcut) {
        event.preventDefault();

        if (isSearchOpen) {
          searchInputRef.current?.focus();
        } else {
          openSearch();
        }

        return;
      }

      if (event.key === "Escape") {
        setIsProfileOpen(false);
        setIsNotificationsOpen(false);

        if (isSearchOpen) {
          closeSearch();
        }
      }
    };

    window.addEventListener("keydown", handleKeyDown);

    return () => {
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [isSearchOpen]);

  /*
   * CLOSE DROPDOWNS ON NAVIGATION
   */

  useEffect(() => {
    setIsProfileOpen(false);
    setIsNotificationsOpen(false);
    closeSearch();
  }, [location.pathname]);

  /*
   * CLOSE DROPDOWNS WHEN CLICKING OUTSIDE
   */

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (profileRef.current && !profileRef.current.contains(event.target)) {
        setIsProfileOpen(false);
      }

      if (
        notificationsRef.current &&
        !notificationsRef.current.contains(event.target)
      ) {
        setIsNotificationsOpen(false);
      }
    };

    document.addEventListener("pointerdown", handleOutsideClick);

    return () => {
      document.removeEventListener("pointerdown", handleOutsideClick);
    };
  }, []);

  /*
   * THEME
   */

  const handleThemeToggle = (event) => {
    const buttonRect = event.currentTarget.getBoundingClientRect();

    const x = buttonRect.left + buttonRect.width / 2;
    const y = buttonRect.top + buttonRect.height / 2;

    document.documentElement.style.setProperty("--theme-x", `${x}px`);
    document.documentElement.style.setProperty("--theme-y", `${y}px`);

    const prefersReducedMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;

    if (document.startViewTransition && !prefersReducedMotion) {
      document.startViewTransition(() => {
        flushSync(() => {
          toggleTheme();
        });
      });
    } else {
      toggleTheme();
    }
  };

  /*
   * PROFILE + LOGOUT
   */

  const handleLogout = async () => {
    if (isLoggingOut) return;

    setIsLoggingOut(true);

    try {
      await logout();
      setIsProfileOpen(false);
      navigate("/login", { replace: true });
    } catch (error) {
      console.error("Logout failed:", error);
    } finally {
      setIsLoggingOut(false);
    }
  };

  const handleProfileNavigation = () => {
    setIsProfileOpen(false);
    navigate("/settings");
  };

  /*
   * NOTIFICATIONS
   */

  const handleNotificationClick = (notification) => {
    setReadNotifications((current) =>
      current.includes(notification.id)
        ? current
        : [...current, notification.id],
    );

    setIsNotificationsOpen(false);
    navigate(notification.destination);
  };

  const handleMarkAllRead = () => {
    setReadNotifications((current) => {
      const updated = new Set(current);

      notifications.forEach((notification) => {
        updated.add(notification.id);
      });

      return [...updated];
    });
  };

  return (
    <>
      <header className="dashboard-topbar">
        <div className="topbar-left">
          <button
            className="topbar-menu-btn"
            type="button"
            onClick={onMenuClick}
            aria-label="Open navigation"
          >
            <Menu size={22} />
          </button>

          <div className="topbar-heading">
            <p className="topbar-breadcrumb">
              {pageDetails.breadcrumb} / {pageDetails.title}
            </p>

            <h2>{pageDetails.title}</h2>
          </div>
        </div>

        <div className="topbar-right">
          <button
            className="topbar-search"
            type="button"
            onClick={openSearch}
            aria-label="Open global search"
            title="Search anything (Ctrl + K)"
          >
            <Search size={18} />
            <span>Search anything...</span>
            <kbd>Ctrl K</kbd>
          </button>

          <div className="topbar-notification-wrapper" ref={notificationsRef}>
            <button
              className="topbar-notification"
              type="button"
              onClick={() => {
                setIsNotificationsOpen((current) => !current);
                setIsProfileOpen(false);
              }}
              aria-label={`Notifications${unreadCount ? `, ${unreadCount} unread` : ""}`}
              aria-expanded={isNotificationsOpen}
              aria-haspopup="true"
              aria-controls="topbar-notification-dropdown"
              title="Notifications"
            >
              <Bell size={20} />

              {unreadCount > 0 && (
                <span className="notification-count">
                  {unreadCount > 9 ? "9+" : unreadCount}
                </span>
              )}
            </button>

            {isNotificationsOpen && (
              <div
                className="topbar-notification-dropdown"
                id="topbar-notification-dropdown"
              >
                <div className="notification-dropdown-header">
                  <div>
                    <h3>Notifications</h3>
                    <p>
                      {unreadCount > 0
                        ? `${unreadCount} unread notification${unreadCount === 1 ? "" : "s"}`
                        : "You're all caught up"}
                    </p>
                  </div>

                  {unreadCount > 0 && (
                    <button
                      type="button"
                      className="notification-mark-read"
                      onClick={handleMarkAllRead}
                    >
                      <CheckCheck size={15} />
                      <span>Mark all read</span>
                    </button>
                  )}
                </div>

                <div className="notification-dropdown-content">
                  {isNotificationsLoading ? (
                    <div className="notification-empty">
                      <span className="notification-empty-icon">
                        <BellRing size={21} />
                      </span>
                      <strong>Loading notifications</strong>
                      <p>Checking your reminders and interviews...</p>
                    </div>
                  ) : notifications.length === 0 ? (
                    <div className="notification-empty">
                      <span className="notification-empty-icon">
                        <CheckCheck size={22} />
                      </span>
                      <strong>No notifications</strong>
                      <p>
                        Your upcoming interviews and pending reminders will
                        appear here.
                      </p>
                    </div>
                  ) : (
                    notifications.map((notification) => {
                      const isRead = readNotifications.includes(
                        notification.id,
                      );

                      return (
                        <button
                          type="button"
                          key={notification.id}
                          className={`notification-item ${
                            isRead
                              ? "notification-item-read"
                              : "notification-item-unread"
                          } ${
                            notification.isOverdue
                              ? "notification-item-overdue"
                              : ""
                          }`}
                          onClick={() => handleNotificationClick(notification)}
                        >
                          <span
                            className={`notification-item-icon ${
                              notification.type === "interview"
                                ? "notification-icon-interview"
                                : notification.isOverdue
                                  ? "notification-icon-overdue"
                                  : "notification-icon-reminder"
                            }`}
                          >
                            {notification.type === "interview" ? (
                              <CalendarClock size={18} />
                            ) : notification.isOverdue ? (
                              <AlertCircle size={18} />
                            ) : (
                              <Clock3 size={18} />
                            )}
                          </span>

                          <span className="notification-item-content">
                            <span className="notification-item-heading">
                              <strong>{notification.title}</strong>
                              {!isRead && (
                                <span className="notification-unread-dot" />
                              )}
                            </span>

                            <span className="notification-item-description">
                              {notification.description}
                            </span>

                            <span className="notification-item-date">
                              {notification.isOverdue ? "Overdue · " : ""}
                              {formatNotificationDate(notification.date)}
                            </span>
                          </span>
                        </button>
                      );
                    })
                  )}
                </div>

                <div className="notification-dropdown-footer">
                  <button
                    type="button"
                    onClick={() => {
                      setIsNotificationsOpen(false);
                      navigate("/reminders");
                    }}
                  >
                    View reminders
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      setIsNotificationsOpen(false);
                      navigate("/interviews");
                    }}
                  >
                    View interviews
                  </button>
                </div>
              </div>
            )}
          </div>

          <button
            className="topbar-theme-toggle"
            type="button"
            onClick={handleThemeToggle}
            aria-label={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
            title={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
          >
            {theme === "light" ? <Moon size={19} /> : <Sun size={19} />}
          </button>

          <div className="topbar-profile-wrapper" ref={profileRef}>
            <button
              className="topbar-profile"
              type="button"
              onClick={() => {
                setIsProfileOpen((current) => !current);
                setIsNotificationsOpen(false);
              }}
              aria-expanded={isProfileOpen}
              aria-haspopup="true"
              aria-controls="topbar-profile-dropdown"
              aria-label="Open profile menu"
            >
              <div className="topbar-avatar">{firstLetter}</div>

              <div className="topbar-profile-info">
                <strong>{fullName}</strong>
                <span>{user?.role || "Job Seeker"}</span>
              </div>

              <ChevronDown
                size={16}
                className={isProfileOpen ? "profile-chevron-open" : ""}
              />
            </button>

            {isProfileOpen && (
              <div
                className="topbar-profile-dropdown"
                id="topbar-profile-dropdown"
              >
                <div className="profile-dropdown-user">
                  <strong>{fullName}</strong>
                  <span>{user?.email || "Account details"}</span>
                </div>

                <div className="profile-dropdown-divider" />

                <button
                  type="button"
                  className="profile-dropdown-item"
                  onClick={handleProfileNavigation}
                >
                  <UserRound size={17} />
                  <span>My Account & Settings</span>
                </button>

                <button
                  type="button"
                  className="profile-dropdown-item profile-dropdown-logout"
                  onClick={handleLogout}
                  disabled={isLoggingOut}
                >
                  <LogOut size={17} />
                  <span>{isLoggingOut ? "Signing out..." : "Logout"}</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* GLOBAL SEARCH MODAL */}

      {isSearchOpen && (
        <div
          className="global-search-overlay"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) {
              closeSearch();
            }
          }}
        >
          <section
            className="global-search-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="global-search-title"
          >
            <div className="global-search-header">
              <div className="global-search-heading">
                <span className="global-search-heading-icon">
                  <Search size={19} />
                </span>

                <div>
                  <h2 id="global-search-title">Search JobTrack</h2>
                  <p>Find anything across your workspace.</p>
                </div>
              </div>

              <button
                type="button"
                className="global-search-close"
                onClick={closeSearch}
                aria-label="Close search"
              >
                <X size={19} />
              </button>
            </div>

            <div className="global-search-input-wrap">
              <Search size={20} />

              <input
                ref={searchInputRef}
                type="text"
                value={searchQuery}
                onChange={(event) => setSearchQuery(event.target.value)}
                onKeyDown={handleSearchKeyDown}
                placeholder="Search applications, companies, interviews..."
                aria-label="Search your JobTrack workspace"
                autoComplete="off"
              />

              <kbd>ESC</kbd>
            </div>

            <div className="global-search-results">
              {!normalizedSearch ? (
                <div className="global-search-empty">
                  <span className="global-search-empty-icon">
                    <Command size={25} />
                  </span>

                  <h3>Search your workspace</h3>

                  <p>
                    Start typing to find applications, companies, interviews,
                    documents, and reminders.
                  </p>

                  <div className="global-search-categories">
                    <span>
                      <BriefcaseBusiness size={14} />
                      Applications
                    </span>
                    <span>
                      <Building2 size={14} />
                      Companies
                    </span>
                    <span>
                      <CalendarClock size={14} />
                      Interviews
                    </span>
                    <span>
                      <FileText size={14} />
                      Documents
                    </span>
                    <span>
                      <BellRing size={14} />
                      Reminders
                    </span>
                  </div>
                </div>
              ) : isSearchLoading ? (
                <div className="global-search-status">
                  <span className="global-search-spinner" />
                  <p>Searching your workspace...</p>
                </div>
              ) : flatSearchResults.length === 0 ? (
                <div className="global-search-empty">
                  <span className="global-search-empty-icon">
                    <Search size={24} />
                  </span>

                  <h3>No results found</h3>

                  <p>
                    We couldn't find anything matching "{searchQuery}". Try
                    another keyword.
                  </p>

                  {hasSearchErrors && (
                    <span className="global-search-error-note">
                      Some workspace data could not be loaded. Try again in a
                      moment.
                    </span>
                  )}
                </div>
              ) : (
                <>
                  {hasSearchErrors && (
                    <p className="global-search-error-note global-search-partial-error">
                      Some categories could not be loaded. Showing available
                      results.
                    </p>
                  )}

                  {searchGroups.map((group) => (
                    <div className="global-search-group" key={group.type}>
                      <div className="global-search-group-heading">
                        <span>{group.title}</span>
                        <span>{group.items.length}</span>
                      </div>

                      {group.items.map((result) => {
                        const resultIndex = flatSearchResults.findIndex(
                          (item) => item.key === result.key,
                        );

                        const isActive = resultIndex === activeSearchIndex;

                        return (
                          <button
                            type="button"
                            key={result.key}
                            className={`global-search-result ${
                              isActive ? "global-search-result-active" : ""
                            }`}
                            onMouseEnter={() =>
                              setActiveSearchIndex(resultIndex)
                            }
                            onClick={() => handleSearchResultClick(result)}
                          >
                            <span
                              className={`global-search-result-icon global-search-icon-${result.type.toLowerCase()}`}
                            >
                              {getSearchIcon(result.type)}
                            </span>

                            <span className="global-search-result-copy">
                              <strong>{result.title}</strong>
                              <span>{result.subtitle || result.type}</span>
                            </span>

                            <span className="global-search-result-type">
                              {result.type}
                            </span>

                            <ArrowUpRight
                              size={16}
                              className="global-search-result-arrow"
                            />
                          </button>
                        );
                      })}
                    </div>
                  ))}
                </>
              )}
            </div>

            <div className="global-search-footer">
              <div>
                <kbd>↑</kbd>
                <kbd>↓</kbd>
                <span>Navigate</span>
              </div>

              <div>
                <kbd>↵</kbd>
                <span>Open result</span>
              </div>

              <div>
                <kbd>ESC</kbd>
                <span>Close</span>
              </div>
            </div>
          </section>
        </div>
      )}
    </>
  );
}

export default Topbar;
