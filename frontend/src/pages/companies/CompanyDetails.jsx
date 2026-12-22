import { useEffect, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";

import DashboardLayout from "../../components/dashboard/DashboardLayout";
import companyService from "../../services/companyService";
import { useCompanyApplications } from "../../hooks/useCompanyApplications";

import "../../styles/companies/CompanyDetails.css";

/* =========================================
   COUNT UP ANIMATION
========================================= */

function CountUp({ value, duration = 1200 }) {
  const [count, setCount] = useState(0);
  const elementRef = useRef(null);

  useEffect(() => {
    const target = Number(value) || 0;

    if (
      window.matchMedia("(prefers-reduced-motion: reduce)").matches ||
      !("IntersectionObserver" in window)
    ) {
      setCount(target);
      return;
    }

    let frameId;
    let startTime;
    let hasStarted = false;

    const observer = new IntersectionObserver(
      ([entry]) => {
        if (!entry.isIntersecting || hasStarted) return;

        hasStarted = true;
        observer.disconnect();

        function animate(timestamp) {
          if (!startTime) startTime = timestamp;

          const progress = Math.min((timestamp - startTime) / duration, 1);

          const easedProgress = 1 - Math.pow(1 - progress, 3);

          setCount(Math.round(easedProgress * target));

          if (progress < 1) {
            frameId = requestAnimationFrame(animate);
          }
        }

        frameId = requestAnimationFrame(animate);
      },
      { threshold: 0.3 },
    );

    if (elementRef.current) {
      observer.observe(elementRef.current);
    }

    return () => {
      observer.disconnect();
      cancelAnimationFrame(frameId);
    };
  }, [value, duration]);

  return <strong ref={elementRef}>{count}</strong>;
}

/* =========================================
   COMPANY DETAILS PAGE
========================================= */

function CompanyDetails() {
  const { companyId } = useParams();

  const {
    data: company,
    isLoading: companyLoading,
    isError: companyError,
  } = useQuery({
    queryKey: ["company", companyId],
    queryFn: () => companyService.getCompanyById(companyId),
    enabled: Boolean(companyId),
  });

  const {
    data: applications = [],
    isLoading: applicationsLoading,
    isError: applicationsError,
  } = useCompanyApplications(companyId);

  if (companyLoading) {
    return (
      <DashboardLayout>
        <div className="company-details-page">Loading company details...</div>
      </DashboardLayout>
    );
  }

  if (companyError || !company) {
    return (
      <DashboardLayout>
        <div className="company-details-page">
          <h2>Unable to load company</h2>
          <Link to="/companies" className="company-back-link">
            <span className="company-back-arrow">←</span>
            <span>Back to companies</span>
          </Link>
        </div>
      </DashboardLayout>
    );
  }

  const statusCounts = applications.reduce((counts, application) => {
    const status = application.status || "UNKNOWN";
    counts[status] = (counts[status] || 0) + 1;
    return counts;
  }, {});

  const statistics = [
    {
      label: "Total Applications",
      value: applications.length,
    },
    {
      label: "Interviews",
      value: (statusCounts.INTERVIEW || 0) + (statusCounts.INTERVIEWING || 0),
    },
    {
      label: "Offers",
      value: statusCounts.OFFER || 0,
    },
    {
      label: "Rejected",
      value: statusCounts.REJECTED || 0,
    },
  ];

  return (
    <DashboardLayout>
      <main className="company-details-page">
        {/* Back button */}
        <Link to="/companies" className="company-back-link">
          <span className="company-back-arrow">←</span>
          <span>Back to companies</span>
        </Link>

        {/* Company hero */}
        <section className="company-details-hero" data-reveal>
          <div className="company-details-identity">
            <div className="company-details-avatar">
              {company.name?.charAt(0).toUpperCase()}
            </div>

            <div>
              <span className="companies-eyebrow">COMPANY PROFILE</span>

              <h1>{company.name}</h1>

              <p>
                {company.industry || "Industry not specified"}
                {company.location ? ` · ${company.location}` : ""}
              </p>
            </div>
          </div>

          {company.website && (
            <a
              className="company-website-btn"
              href={
                /^https?:\/\//i.test(company.website)
                  ? company.website
                  : `https://${company.website}`
              }
              target="_blank"
              rel="noopener noreferrer"
            >
              Visit Website ↗
            </a>
          )}
        </section>

        {/* Statistics */}
        <section className="company-details-stats" data-reveal-stagger>
          {statistics.map((statistic, index) => (
            <article
              key={statistic.label}
              style={{ "--company-stat-index": index }}
            >
              <span>{statistic.label}</span>
              <CountUp value={statistic.value} />
            </article>
          ))}
        </section>

        {/* About company */}
        <section className="company-details-section" data-reveal>
          <div className="company-details-section-header">
            <div>
              <h2>About Company</h2>
              <p>Company information and overview.</p>
            </div>
          </div>

          <div className="company-about-card">
            <div>
              <span>Industry</span>
              <strong>{company.industry || "Not specified"}</strong>
            </div>

            <div>
              <span>Location</span>
              <strong>{company.location || "Not specified"}</strong>
            </div>

            <div>
              <span>Website</span>
              <strong>{company.website || "Not provided"}</strong>
            </div>

            <div>
              <span>Added</span>
              <strong>
                {company.createdAt
                  ? new Date(company.createdAt).toLocaleDateString()
                  : "Not available"}
              </strong>
            </div>

            {company.description && (
              <div className="company-about-description">
                <span>Description</span>
                <p>{company.description}</p>
              </div>
            )}
          </div>
        </section>

        {/* Job applications */}
        <section className="company-details-section" data-reveal>
          <div className="company-details-section-header">
            <div>
              <h2>My Job Applications</h2>
              <p>Applications you've tracked for {company.name}.</p>
            </div>

            <span className="company-application-count">
              {applications.length} applications
            </span>
          </div>

          {applicationsLoading && (
            <div className="company-details-state">Loading applications...</div>
          )}

          {applicationsError && (
            <div className="company-details-state company-details-error">
              Unable to load applications.
            </div>
          )}

          {!applicationsLoading &&
            !applicationsError &&
            applications.length === 0 && (
              <div className="company-details-empty">
                <h3>No applications yet</h3>
                <p>You haven't added any job applications for this company.</p>

                <Link to="/applications" className="company-view-applications">
                  View applications
                </Link>
              </div>
            )}

          {!applicationsLoading &&
            !applicationsError &&
            applications.length > 0 && (
              <div className="company-applications-list" data-reveal-stagger>
                {applications.map((application, index) => (
                  <article
                    className="company-application-card"
                    key={application.id}
                    style={{ "--company-card-index": index }}
                  >
                    <div>
                      <h3>{application.jobTitle}</h3>

                      <p>{application.location || "Location not specified"}</p>

                      <span>
                        Applied{" "}
                        {application.appliedAt
                          ? new Date(application.appliedAt).toLocaleDateString()
                          : "Date not available"}
                      </span>
                    </div>

                    <div className="company-application-actions">
                      <span
                        className={`company-application-status status-${(
                          application.status || "unknown"
                        ).toLowerCase()}`}
                      >
                        {application.status || "Unknown"}
                      </span>

                      <Link
                        to={`/applications/${application.id}`}
                        className="company-view-application"
                      >
                        View application
                      </Link>
                    </div>
                  </article>
                ))}
              </div>
            )}
        </section>
      </main>
    </DashboardLayout>
  );
}

export default CompanyDetails;
