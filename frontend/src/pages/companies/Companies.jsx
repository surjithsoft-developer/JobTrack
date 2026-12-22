import { useMemo, useState, useEffect, useRef } from "react";
import { createPortal } from "react-dom";
import { Link } from "react-router-dom";
import { useMutation, useQueryClient } from "@tanstack/react-query";

import { useCompanies } from "../../hooks/useCompanies";
import { useCreateCompany } from "../../hooks/useCreateCompany";
import companyService from "../../services/companyService";
import DashboardLayout from "../../components/dashboard/DashboardLayout";

import "./companies.css";

const emptyForm = {
  name: "",
  website: "",
  industry: "",
  location: "",
  description: "",
};

const PAGE_SIZE = 6;

/* =========================================
   CUSTOM FILTER DROPDOWN
========================================= */

function CustomFilterDropdown({ value, options, placeholder, onChange }) {
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    function handleOutsideClick(event) {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsOpen(false);
      }
    }

    function handleEscape(event) {
      if (event.key === "Escape") {
        setIsOpen(false);
      }
    }

    document.addEventListener("mousedown", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, []);

  const selectedOption = options.find((option) => option.value === value);

  return (
    <div className="custom-filter-dropdown" ref={dropdownRef}>
      <button
        type="button"
        className={`custom-filter-trigger ${isOpen ? "open" : ""}`}
        onClick={() => setIsOpen((previous) => !previous)}
        aria-haspopup="listbox"
        aria-expanded={isOpen}
      >
        <span>{selectedOption?.label || placeholder}</span>

        <svg
          className="custom-filter-chevron"
          width="16"
          height="16"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
          aria-hidden="true"
        >
          <path d="m6 9 6 6 6-6" />
        </svg>
      </button>

      {isOpen && (
        <div className="custom-filter-menu" role="listbox">
          {options.map((option) => (
            <button
              type="button"
              role="option"
              aria-selected={value === option.value}
              key={option.value}
              className={`custom-filter-option ${
                value === option.value ? "selected" : ""
              }`}
              onClick={() => {
                onChange(option.value);
                setIsOpen(false);
              }}
            >
              <span>{option.label}</span>

              {value === option.value && (
                <span className="custom-filter-check">✓</span>
              )}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function CountUp({ value, duration = 1200 }) {
  const [count, setCount] = useState(0);
  const countRef = useRef(null);

  useEffect(() => {
    const target = Number(value) || 0;

    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      setCount(target);
      return;
    }

    let frameId;
    let startTime;

    setCount(0);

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

    return () => cancelAnimationFrame(frameId);
  }, [value, duration]);

  return <strong ref={countRef}>{count}</strong>;
}

/* =========================================
   COMPANIES PAGE
========================================= */

function Companies() {
  const queryClient = useQueryClient();

  const { data: companies = [], isLoading, isError, error } = useCompanies();

  const createCompany = useCreateCompany();

  const [search, setSearch] = useState("");
  const [industryFilter, setIndustryFilter] = useState("");
  const [locationFilter, setLocationFilter] = useState("");
  const [sortBy, setSortBy] = useState("newest");
  const [currentPage, setCurrentPage] = useState(1);

  const [showModal, setShowModal] = useState(false);
  const [editingCompany, setEditingCompany] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [formError, setFormError] = useState("");

  // Lock background scrolling while the modal is open.
  useEffect(() => {
    if (!showModal) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    function handleEscape(event) {
      if (event.key === "Escape") {
        closeModal();
      }
    }

    document.addEventListener("keydown", handleEscape);

    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", handleEscape);
    };
  }, [showModal]);

  const updateCompany = useMutation({
    mutationFn: ({ id, data }) => companyService.updateCompany(id, data),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["companies"] });
      closeModal();
    },

    onError: (err) => {
      setFormError(err.response?.data?.message || "Unable to update company.");
    },
  });

  // Unique filter options
  const industries = useMemo(
    () =>
      [
        ...new Set(
          companies.map((company) => company.industry).filter(Boolean),
        ),
      ].sort((a, b) => a.localeCompare(b)),
    [companies],
  );

  const locations = useMemo(
    () =>
      [
        ...new Set(
          companies.map((company) => company.location).filter(Boolean),
        ),
      ].sort((a, b) => a.localeCompare(b)),
    [companies],
  );

  // Overview statistics
  const industryCount = industries.length;
  const locationCount = locations.length;

  // Search, filtering and sorting
  const filteredCompanies = useMemo(() => {
    const keyword = search.toLowerCase().trim();

    const result = companies.filter((company) => {
      const matchesSearch =
        !keyword ||
        [company.name, company.industry, company.location]
          .filter(Boolean)
          .some((value) => value.toLowerCase().includes(keyword));

      const matchesIndustry =
        !industryFilter || company.industry === industryFilter;

      const matchesLocation =
        !locationFilter || company.location === locationFilter;

      return matchesSearch && matchesIndustry && matchesLocation;
    });

    return [...result].sort((a, b) => {
      switch (sortBy) {
        case "name-asc":
          return (a.name || "").localeCompare(b.name || "");

        case "name-desc":
          return (b.name || "").localeCompare(a.name || "");

        case "oldest":
          return new Date(a.createdAt || 0) - new Date(b.createdAt || 0);

        case "newest":
        default:
          return new Date(b.createdAt || 0) - new Date(a.createdAt || 0);
      }
    });
  }, [companies, search, industryFilter, locationFilter, sortBy]);

  // Pagination
  const totalPages = Math.ceil(filteredCompanies.length / PAGE_SIZE);

  const paginatedCompanies = useMemo(() => {
    const startIndex = (currentPage - 1) * PAGE_SIZE;

    return filteredCompanies.slice(startIndex, startIndex + PAGE_SIZE);
  }, [filteredCompanies, currentPage]);

  const startItem =
    filteredCompanies.length === 0 ? 0 : (currentPage - 1) * PAGE_SIZE + 1;

  const endItem = Math.min(currentPage * PAGE_SIZE, filteredCompanies.length);

  // Reset page when filters change
  useEffect(() => {
    setCurrentPage(1);
  }, [search, industryFilter, locationFilter, sortBy]);

  // Keep page valid after data changes
  useEffect(() => {
    if (totalPages > 0 && currentPage > totalPages) {
      setCurrentPage(totalPages);
    }
  }, [currentPage, totalPages]);

  function clearFilters() {
    setSearch("");
    setIndustryFilter("");
    setLocationFilter("");
    setSortBy("newest");
    setCurrentPage(1);
  }

  function openCreateModal() {
    setEditingCompany(null);
    setForm(emptyForm);
    setFormError("");
    setShowModal(true);
  }

  function openEditModal(company) {
    setEditingCompany(company);

    setForm({
      name: company.name || "",
      website: company.website || "",
      industry: company.industry || "",
      location: company.location || "",
      description: company.description || "",
    });

    setFormError("");
    setShowModal(true);
  }

  function closeModal() {
    setShowModal(false);
    setEditingCompany(null);
    setForm(emptyForm);
    setFormError("");
  }

  function handleChange(event) {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  function handleSubmit(event) {
    event.preventDefault();
    setFormError("");

    const payload = {
      name: form.name.trim(),
      website: form.website.trim(),
      industry: form.industry.trim(),
      location: form.location.trim(),
      description: form.description.trim(),
    };

    if (!payload.name) {
      setFormError("Company name is required.");
      return;
    }

    if (editingCompany) {
      updateCompany.mutate({
        id: editingCompany.id,
        data: payload,
      });
    } else {
      createCompany.mutate(payload, {
        onSuccess: closeModal,

        onError: (err) => {
          setFormError(
            err.response?.data?.message || "Unable to create company.",
          );
        },
      });
    }
  }

  const isSaving = createCompany.isPending || updateCompany.isPending;

  return (
    <DashboardLayout>
      <div className="companies-page">
        {/* Page Header */}
        <header className="companies-header">
          <div>
            <span className="companies-eyebrow">ORGANIZATION DIRECTORY</span>

            <h1>Companies</h1>

            <p>Manage the companies connected to your job applications.</p>
          </div>

          <button
            type="button"
            className="company-primary-btn"
            onClick={openCreateModal}
          >
            <span>+</span> Add Company
          </button>
        </header>

        {/* Overview */}
        <section className="companies-overview">
          <div className="company-overview-card">
            <span className="company-overview-label">Total Companies</span>

            <CountUp value={companies.length} />

            <span className="company-overview-caption">
              Companies in your directory
            </span>
          </div>

          <div className="company-overview-card">
            <span className="company-overview-label">Industries</span>

            <CountUp value={industryCount} />

            <span className="company-overview-caption">
              Different industries
            </span>
          </div>

          <div className="company-overview-card">
            <span className="company-overview-label">Locations</span>

            <CountUp value={locationCount} />

            <span className="company-overview-caption">
              Unique company locations
            </span>
          </div>
        </section>

        {/* Company Directory */}
        <section className="companies-content">
          <div className="companies-toolbar">
            <div>
              <h2>Company Directory</h2>

              <p>{filteredCompanies.length} companies found</p>
            </div>

            <input
              className="company-search"
              type="search"
              placeholder="Search name, industry or location..."
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>

          {/* Filters */}
          <div className="companies-filters">
            <CustomFilterDropdown
              placeholder="All Industries"
              value={industryFilter}
              onChange={setIndustryFilter}
              options={[
                { value: "", label: "All Industries" },
                ...industries.map((industry) => ({
                  value: industry,
                  label: industry,
                })),
              ]}
            />

            <CustomFilterDropdown
              placeholder="All Locations"
              value={locationFilter}
              onChange={setLocationFilter}
              options={[
                { value: "", label: "All Locations" },
                ...locations.map((location) => ({
                  value: location,
                  label: location,
                })),
              ]}
            />

            <CustomFilterDropdown
              placeholder="Newest First"
              value={sortBy}
              onChange={setSortBy}
              options={[
                { value: "newest", label: "Newest First" },
                { value: "oldest", label: "Oldest First" },
                { value: "name-asc", label: "Name: A–Z" },
                { value: "name-desc", label: "Name: Z–A" },
              ]}
            />

            <button
              type="button"
              className="company-clear-filters"
              onClick={clearFilters}
              disabled={
                !search &&
                !industryFilter &&
                !locationFilter &&
                sortBy === "newest"
              }
            >
              Clear Filters
            </button>
          </div>

          {/* Loading */}
          {isLoading && (
            <div className="companies-state">Loading companies...</div>
          )}

          {/* Error */}
          {isError && (
            <div className="companies-state companies-error">
              {error?.response?.data?.message ||
                "Unable to load companies. Please try again."}
            </div>
          )}

          {/* Empty */}
          {!isLoading && !isError && filteredCompanies.length === 0 && (
            <div className="companies-empty">
              <div className="companies-empty-icon">⌂</div>

              <h3>
                {companies.length === 0
                  ? "No companies yet"
                  : "No matching companies"}
              </h3>

              <p>
                {companies.length === 0
                  ? "Add your first company to start building your directory."
                  : "Try changing your search or filters."}
              </p>

              {companies.length === 0 ? (
                <button
                  type="button"
                  className="company-primary-btn"
                  onClick={openCreateModal}
                >
                  + Add Company
                </button>
              ) : (
                <button
                  type="button"
                  className="company-primary-btn"
                  onClick={clearFilters}
                >
                  Clear Filters
                </button>
              )}
            </div>
          )}

          {/* Company Cards */}
          {!isLoading && !isError && paginatedCompanies.length > 0 && (
            <>
              <div
                className="companies-grid"
                key={`companies-page-${currentPage}`}
              >
                {paginatedCompanies.map((company, index) => (
                  <article
                    className="company-card"
                    key={company.id}
                    style={{ "--company-index": index }}
                  >
                    <div className="company-card-top">
                      <div className="company-avatar">
                        {company.name?.charAt(0).toUpperCase()}
                      </div>

                      <button
                        type="button"
                        className="company-edit-btn"
                        onClick={() => openEditModal(company)}
                        aria-label={`Edit ${company.name}`}
                      >
                        Edit
                      </button>
                    </div>

                    <h3>{company.name}</h3>

                    <span className="company-industry">
                      {company.industry || "Industry not specified"}
                    </span>

                    <div className="company-card-details">
                      <p>
                        <span>Location</span>

                        <strong>{company.location || "Not specified"}</strong>
                      </p>

                      <p>
                        <span>Website</span>

                        {company.website ? (
                          <a
                            href={
                              /^https?:\/\//i.test(company.website)
                                ? company.website
                                : `https://${company.website}`
                            }
                            target="_blank"
                            rel="noopener noreferrer"
                          >
                            Visit website ↗
                          </a>
                        ) : (
                          <strong>Not provided</strong>
                        )}
                      </p>
                    </div>

                    {company.description && (
                      <p className="company-description">
                        {company.description}
                      </p>
                    )}

                    {/* Card Footer */}
                    <div className="company-card-footer">
                      <span>
                        Added{" "}
                        {company.createdAt
                          ? new Date(company.createdAt).toLocaleDateString()
                          : "recently"}
                      </span>

                      <span>#{company.id}</span>

                      <Link
                        to={`/companies/${company.id}`}
                        className="company-view-details"
                      >
                        View Details →
                      </Link>
                    </div>
                  </article>
                ))}
              </div>

              {/* Pagination */}
              {totalPages > 1 && (
                <div className="companies-pagination">
                  <span className="companies-pagination-info">
                    Showing {startItem}–{endItem} of {filteredCompanies.length}{" "}
                    companies
                  </span>

                  <div className="companies-pagination-controls">
                    <button
                      type="button"
                      className="company-page-btn"
                      onClick={() => setCurrentPage((page) => page - 1)}
                      disabled={currentPage === 1}
                    >
                      ← Previous
                    </button>

                    {Array.from(
                      { length: totalPages },
                      (_, index) => index + 1,
                    ).map((page) => (
                      <button
                        type="button"
                        key={page}
                        className={`company-page-btn ${
                          currentPage === page ? "active" : ""
                        }`}
                        onClick={() => setCurrentPage(page)}
                        aria-current={currentPage === page ? "page" : undefined}
                      >
                        {page}
                      </button>
                    ))}

                    <button
                      type="button"
                      className="company-page-btn"
                      onClick={() => setCurrentPage((page) => page + 1)}
                      disabled={currentPage === totalPages}
                    >
                      Next →
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </section>
      </div>

      {/* Create / Edit Modal - Rendered directly under document.body */}
      {showModal &&
        createPortal(
          <div
            className="company-modal-overlay"
            onMouseDown={(event) => {
              if (event.target === event.currentTarget) {
                closeModal();
              }
            }}
          >
            <div
              className="company-modal"
              role="dialog"
              aria-modal="true"
              aria-labelledby="company-modal-title"
            >
              <div className="company-modal-header">
                <div>
                  <span className="companies-eyebrow">COMPANY DETAILS</span>

                  <h2 id="company-modal-title">
                    {editingCompany ? "Edit Company" : "Add Company"}
                  </h2>
                </div>

                <button
                  type="button"
                  className="company-modal-close"
                  onClick={closeModal}
                  aria-label="Close"
                >
                  ×
                </button>
              </div>

              <form onSubmit={handleSubmit}>
                <div className="company-form-grid">
                  <label className="company-form-field full">
                    Company Name *
                    <input
                      name="name"
                      value={form.name}
                      onChange={handleChange}
                      placeholder="e.g. Google"
                      maxLength={150}
                      required
                    />
                  </label>

                  <label className="company-form-field">
                    Industry
                    <input
                      name="industry"
                      value={form.industry}
                      onChange={handleChange}
                      placeholder="e.g. Information Technology"
                      maxLength={100}
                    />
                  </label>

                  <label className="company-form-field">
                    Location
                    <input
                      name="location"
                      value={form.location}
                      onChange={handleChange}
                      placeholder="e.g. Bengaluru"
                      maxLength={150}
                    />
                  </label>

                  <label className="company-form-field full">
                    Website
                    <input
                      name="website"
                      value={form.website}
                      onChange={handleChange}
                      placeholder="https://example.com"
                      maxLength={255}
                    />
                  </label>

                  <label className="company-form-field full">
                    Description
                    <textarea
                      name="description"
                      value={form.description}
                      onChange={handleChange}
                      placeholder="Write a short company description..."
                      rows={4}
                    />
                  </label>
                </div>

                {formError && <p className="company-form-error">{formError}</p>}

                <div className="company-modal-actions">
                  <button
                    type="button"
                    className="company-cancel-btn"
                    onClick={closeModal}
                    disabled={isSaving}
                  >
                    Cancel
                  </button>

                  <button
                    type="submit"
                    className="company-primary-btn"
                    disabled={isSaving}
                  >
                    {isSaving
                      ? "Saving..."
                      : editingCompany
                        ? "Save Changes"
                        : "Create Company"}
                  </button>
                </div>
              </form>
            </div>
          </div>,
          document.body,
        )}
    </DashboardLayout>
  );
}

export default Companies;
