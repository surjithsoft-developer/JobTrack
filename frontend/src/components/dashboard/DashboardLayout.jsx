import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";

import Sidebar from "./Sidebar";
import Topbar from "./Topbar";

import "../../styles/dashboard/DashboardLayout.css";

function DashboardLayout({ children }) {
  const [isMobileOpen, setIsMobileOpen] = useState(false);
  const location = useLocation();
  const contentRef = useRef(null);

  const openMobileSidebar = useCallback(() => {
    setIsMobileOpen(true);
  }, []);

  const closeMobileSidebar = useCallback(() => {
    setIsMobileOpen(false);
  }, []);

  useEffect(() => {
    const container = contentRef.current;
    if (!container) return;

    if (
      window.matchMedia("(prefers-reduced-motion: reduce)").matches ||
      !("IntersectionObserver" in window)
    ) {
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("jt-revealed");
            observer.unobserve(entry.target);
          }
        });
      },
      {
        threshold: 0.12,
        rootMargin: "0px 0px -40px 0px",
      },
    );

    const observeElements = () => {
      container
        .querySelectorAll("[data-reveal], [data-reveal-stagger]")
        .forEach((element) => {
          if (!element.dataset.jtObserved) {
            element.dataset.jtObserved = "true";
            observer.observe(element);
          }
        });
    };

    observeElements();

    const mutationObserver = new MutationObserver(observeElements);

    mutationObserver.observe(container, {
      childList: true,
      subtree: true,
    });

    return () => {
      observer.disconnect();
      mutationObserver.disconnect();
    };
  }, [location.pathname]);

  return (
    <div className="dashboard-layout">
      <Sidebar isMobileOpen={isMobileOpen} onClose={closeMobileSidebar} />

      <div className="dashboard-layout__main">
        <Topbar onMenuClick={openMobileSidebar} />

        <main className="dashboard-layout__content">
          <div
            className="dashboard-layout__page"
            key={location.pathname}
            ref={contentRef}
          >
            {children}
          </div>
        </main>
      </div>
    </div>
  );
}

export default DashboardLayout;
