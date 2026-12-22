import { NavLink } from "react-router-dom";

import {
  BriefcaseBusiness,
  LayoutDashboard,
  Briefcase,
  Building2,
  CalendarDays,
  Bell,
  FileText,
  Settings,
  X,
  ChartNoAxesCombined,
} from "lucide-react";

import "../../styles/dashboard/Sidebar.css";

const navigationItems = [
  { label: "Dashboard", icon: LayoutDashboard, path: "/dashboard" },
  {
    label: "Analytics",
    icon: ChartNoAxesCombined,
    path: "/analytics",
  },
  { label: "Applications", icon: Briefcase, path: "/applications" },
  { label: "Companies", icon: Building2, path: "/companies" },
  { label: "Interviews", icon: CalendarDays, path: "/interviews" },
  { label: "Reminders", icon: Bell, path: "/reminders" },
  { label: "Documents", icon: FileText, path: "/documents" },
];

function Sidebar({ isMobileOpen, onClose }) {
  return (
    <>
      {isMobileOpen && (
        <button
          type="button"
          className="sidebar-overlay"
          onClick={onClose}
          aria-label="Close navigation"
          tabIndex={0}
        />
      )}

      <aside
        className={`dashboard-sidebar ${
          isMobileOpen ? "dashboard-sidebar--mobile-open" : ""
        }`}
        aria-label="Main navigation"
        aria-hidden={!isMobileOpen && undefined}
      >
        <div className="sidebar-brand">
          <div className="sidebar-brand__logo">
            <BriefcaseBusiness size={25} />
          </div>

          <span className="sidebar-brand__name">JobTrack</span>

          <button
            type="button"
            className="sidebar-mobile-close"
            onClick={onClose}
            aria-label="Close sidebar"
            aria-expanded={isMobileOpen}
          >
            <X size={21} />
          </button>
        </div>

        <nav className="sidebar-navigation">
          <div className="sidebar-navigation__items">
            {navigationItems.map((item) => {
              const Icon = item.icon;

              return (
                <NavLink
                  key={item.label}
                  to={item.path}
                  end
                  onClick={onClose}
                  className={({ isActive }) =>
                    `sidebar-nav-item ${
                      isActive ? "sidebar-nav-item--active" : ""
                    }`
                  }
                >
                  <Icon size={21} />
                  <span className="sidebar-nav-item__label">{item.label}</span>
                </NavLink>
              );
            })}
          </div>

          <div className="sidebar-navigation__bottom">
            <NavLink
              to="/settings"
              end
              onClick={onClose}
              className={({ isActive }) =>
                `sidebar-nav-item ${isActive ? "sidebar-nav-item--active" : ""}`
              }
            >
              <Settings size={21} />
              <span className="sidebar-nav-item__label">Settings</span>
            </NavLink>
          </div>
        </nav>
      </aside>
    </>
  );
}

export default Sidebar;
