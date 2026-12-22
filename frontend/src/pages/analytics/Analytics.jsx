import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
  BriefcaseBusiness,
  CalendarDays,
  Trophy,
  TrendingUp,
  ArrowUpRight,
  Activity,
} from "lucide-react";

import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  BarChart,
  Bar,
} from "recharts";

import { useAnalytics } from "../../hooks/analyticsQuery";
import DashboardLayout from "../../components/dashboard/DashboardLayout";

import "./Analytics.css";

const STATUS_COLORS = {
  Applied: "#F59E0B",
  Interview: "#3B82F6",
  Offer: "#10B981",
  Rejected: "#EF4444",
  Scheduled: "#3B82F6",
  Completed: "#10B981",
  Cancelled: "#EF4444",
};

/* SCROLL REVEAL HOOK */

const useScrollReveal = () => {
  const elementRef = useRef(null);
  const [isVisible, setIsVisible] = useState(false);

  useEffect(() => {
    const element = elementRef.current;
    if (!element) return;

    if (!("IntersectionObserver" in window)) {
      setIsVisible(true);
      return;
    }

    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setIsVisible(true);
          observer.disconnect();
        }
      },
      {
        threshold: 0,
        rootMargin: "0px 0px 150px 0px",
      },
    );

    observer.observe(element);

    const fallback = window.setTimeout(() => {
      setIsVisible(true);
      observer.disconnect();
    }, 1200);

    return () => {
      observer.disconnect();
      window.clearTimeout(fallback);
    };
  }, []);

  return [elementRef, isVisible];
};

/* ANIMATED NUMBER */

const AnimatedNumber = ({ value, suffix = "" }) => {
  const [displayValue, setDisplayValue] = useState(0);

  useEffect(() => {
    const target = Number(value) || 0;
    const duration = 900;
    const startTime = performance.now();

    let animationFrame;

    const animate = (currentTime) => {
      const progress = Math.min((currentTime - startTime) / duration, 1);
      const easedProgress = 1 - Math.pow(1 - progress, 3);

      setDisplayValue(Math.round(target * easedProgress * 10) / 10);

      if (progress < 1) {
        animationFrame = requestAnimationFrame(animate);
      }
    };

    animationFrame = requestAnimationFrame(animate);

    return () => cancelAnimationFrame(animationFrame);
  }, [value]);

  return (
    <>
      {displayValue}
      {suffix}
    </>
  );
};

/* CHART TOOLTIP */

const CustomTooltip = ({ active, payload, label }) => {
  if (!active || !payload?.length) return null;

  return (
    <div className="analytics-custom-tooltip">
      <span className="analytics-tooltip-label">
        {label || payload[0].name}
      </span>

      <div className="analytics-tooltip-value">
        <span
          className="analytics-tooltip-dot"
          style={{
            background: payload[0].color || payload[0].fill || "#F58B45",
          }}
        />
        <strong>{payload[0].value}</strong>
        <span>records</span>
      </div>
    </div>
  );
};

const Analytics = () => {
  const navigate = useNavigate();

  const { data: analytics, isLoading, isError, refetch } = useAnalytics();

  const [monthlyRef, monthlyVisible] = useScrollReveal();
  const [applicationRef, applicationVisible] = useScrollReveal();
  const [interviewRef, interviewVisible] = useScrollReveal();

  if (isLoading) {
    return (
      <DashboardLayout>
        <main className="analytics-page">
          <div className="analytics-loading">
            <span className="analytics-loading-spinner" />
            <p>Preparing your analytics...</p>
          </div>
        </main>
      </DashboardLayout>
    );
  }

  if (isError) {
    return (
      <DashboardLayout>
        <main className="analytics-page">
          <div className="analytics-error">
            <Activity size={30} />
            <h2>Unable to load analytics</h2>
            <p>Something went wrong while loading your statistics.</p>
            <button
              className="analytics-retry-button"
              onClick={() => refetch()}
            >
              Try again
            </button>
          </div>
        </main>
      </DashboardLayout>
    );
  }

  const stats = [
    {
      label: "Total Applications",
      value: analytics?.totalApplications ?? 0,
      icon: BriefcaseBusiness,
      color: "applications",
      description: "Your complete application activity",
      destination: "/applications",
    },
    {
      label: "Total Interviews",
      value: analytics?.totalInterviews ?? 0,
      icon: CalendarDays,
      color: "interviews",
      description: "Interviews across your applications",
      destination: "/interviews",
    },
    {
      label: "Total Offers",
      value: analytics?.totalOffers ?? 0,
      icon: Trophy,
      color: "offers",
      description: "Offers received so far",
      destination: "/applications",
    },
    {
      label: "Offer Rate",
      value: analytics?.offerRate ?? 0,
      suffix: "%",
      icon: TrendingUp,
      color: "rate",
      description: "Offers compared to applications",
      destination: "/applications",
    },
  ];

  const monthlyData = analytics?.monthlyApplications ?? [];
  const applicationStatuses = analytics?.applicationStatuses ?? [];
  const interviewStatuses = analytics?.interviewStatuses ?? [];

  const hasMonthlyData = monthlyData.some((item) => item.count > 0);
  const hasApplicationData = applicationStatuses.some((item) => item.count > 0);
  const hasInterviewData = interviewStatuses.some((item) => item.count > 0);

  return (
    <DashboardLayout>
      <main className="analytics-page">
        <header className="analytics-header">
          <div>
            <span className="analytics-eyebrow">
              <Activity size={14} />
              PERFORMANCE OVERVIEW
            </span>
            <h1>Analytics</h1>
            <p>Track your job search performance and progress.</p>
          </div>
        </header>

        {/* OVERVIEW CARDS */}

        <section className="analytics-stats">
          {stats.map((stat, index) => {
            const Icon = stat.icon;

            return (
              <button
                type="button"
                className={`analytics-stat-card analytics-stat-card--${stat.color}`}
                style={{ "--card-index": index }}
                key={stat.label}
                onClick={() => navigate(stat.destination)}
              >
                <div className="analytics-stat-top">
                  <div className="analytics-stat-icon">
                    <Icon size={22} />
                  </div>

                  <span className="analytics-stat-arrow">
                    <ArrowUpRight size={19} />
                  </span>
                </div>

                <div className="analytics-stat-content">
                  <p>{stat.label}</p>
                  <h2>
                    <AnimatedNumber value={stat.value} suffix={stat.suffix} />
                  </h2>
                  <span className="analytics-stat-description">
                    {stat.description}
                  </span>
                </div>

                <div className="analytics-stat-decoration" />
              </button>
            );
          })}
        </section>

        {/* MONTHLY APPLICATION TREND */}

        <section
          ref={monthlyRef}
          className={`analytics-section analytics-monthly-section analytics-reveal ${
            monthlyVisible ? "analytics-revealed" : ""
          }`}
        >
          <div className="analytics-section-heading">
            <div>
              <span className="analytics-section-kicker">ACTIVITY</span>
              <h2>Monthly Applications</h2>
              <p>Your application activity over the last 12 months.</p>
            </div>
            <span className="analytics-heading-icon analytics-heading-icon--orange">
              <TrendingUp size={20} />
            </span>
          </div>

          {hasMonthlyData ? (
            <div className="analytics-chart analytics-monthly-chart">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart
                  data={monthlyData}
                  margin={{ top: 15, right: 15, left: -15, bottom: 5 }}
                >
                  <defs>
                    <linearGradient
                      id="applicationGradient"
                      x1="0"
                      y1="0"
                      x2="0"
                      y2="1"
                    >
                      <stop
                        offset="0%"
                        stopColor="#F58B45"
                        stopOpacity={0.32}
                      />
                      <stop
                        offset="100%"
                        stopColor="#F58B45"
                        stopOpacity={0.01}
                      />
                    </linearGradient>
                  </defs>

                  <CartesianGrid
                    strokeDasharray="4 6"
                    vertical={false}
                    stroke="var(--border-color)"
                  />

                  <XAxis
                    dataKey="month"
                    tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
                    axisLine={false}
                    tickLine={false}
                    tickMargin={12}
                  />

                  <YAxis
                    allowDecimals={false}
                    tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
                    axisLine={false}
                    tickLine={false}
                    tickMargin={10}
                  />

                  <Tooltip
                    content={<CustomTooltip />}
                    cursor={{
                      stroke: "#F58B45",
                      strokeDasharray: "4 4",
                      strokeWidth: 1,
                    }}
                  />

                  <Area
                    type="monotone"
                    dataKey="count"
                    stroke="#F58B45"
                    strokeWidth={3}
                    fill="url(#applicationGradient)"
                    activeDot={{
                      r: 6,
                      fill: "#F58B45",
                      stroke: "var(--card-bg)",
                      strokeWidth: 3,
                    }}
                    isAnimationActive={monthlyVisible}
                    animationBegin={100}
                    animationDuration={1400}
                    animationEasing="ease-in-out"
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="analytics-empty-chart">
              No application activity available yet.
            </div>
          )}
        </section>

        {/* APPLICATION STATUS */}

        <section
          ref={applicationRef}
          className={`analytics-section analytics-reveal analytics-application-section ${
            applicationVisible ? "analytics-revealed" : ""
          }`}
        >
          <div className="analytics-section-heading">
            <div>
              <span className="analytics-section-kicker">BREAKDOWN</span>
              <h2>Application Status</h2>
              <p>Distribution of your job applications.</p>
            </div>
            <span className="analytics-heading-icon analytics-heading-icon--blue">
              <BriefcaseBusiness size={20} />
            </span>
          </div>

          {hasApplicationData ? (
            <div className="analytics-status-layout">
              <div
                className={`analytics-donut-chart ${
                  applicationVisible ? "analytics-donut-rotate" : ""
                }`}
              >
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={applicationStatuses}
                      dataKey="count"
                      nameKey="status"
                      innerRadius="66%"
                      outerRadius="90%"
                      paddingAngle={4}
                      stroke="none"
                      cornerRadius={5}
                      isAnimationActive={applicationVisible}
                      animationBegin={200}
                      animationDuration={1300}
                      animationEasing="ease-out"
                    >
                      {applicationStatuses.map((item) => (
                        <Cell
                          key={item.status}
                          fill={STATUS_COLORS[item.status] || "#94A3B8"}
                        />
                      ))}
                    </Pie>
                    <Tooltip content={<CustomTooltip />} cursor={false} />
                  </PieChart>
                </ResponsiveContainer>
              </div>

              <div className="analytics-status-legend">
                {applicationStatuses.map((item, index) => (
                  <div
                    className="analytics-legend-item"
                    key={item.status}
                    style={{ "--legend-index": index }}
                  >
                    <span
                      className="analytics-legend-dot"
                      style={{
                        background: STATUS_COLORS[item.status] || "#94A3B8",
                      }}
                    />

                    <span className="analytics-legend-label">
                      {item.status}
                    </span>

                    <strong>{item.count}</strong>
                  </div>
                ))}
              </div>
            </div>
          ) : (
            <div className="analytics-empty-chart">
              No application status data available yet.
            </div>
          )}
        </section>

        {/* INTERVIEW STATUS */}

        <section
          ref={interviewRef}
          className={`analytics-section analytics-reveal analytics-interview-section ${
            interviewVisible ? "analytics-revealed" : ""
          }`}
        >
          <div className="analytics-section-heading">
            <div>
              <span className="analytics-section-kicker">INTERVIEWS</span>
              <h2>Interview Status</h2>
              <p>Track scheduled, completed and cancelled interviews.</p>
            </div>
            <span className="analytics-heading-icon analytics-heading-icon--green">
              <CalendarDays size={20} />
            </span>
          </div>

          {hasInterviewData ? (
            <div className="analytics-chart analytics-interview-chart">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={interviewStatuses}
                  margin={{ top: 20, right: 15, left: -15, bottom: 5 }}
                  barCategoryGap="38%"
                >
                  <CartesianGrid
                    strokeDasharray="4 6"
                    vertical={false}
                    stroke="var(--border-color)"
                  />

                  <XAxis
                    dataKey="status"
                    tick={{ fill: "var(--text-secondary)", fontSize: 12 }}
                    axisLine={false}
                    tickLine={false}
                    tickMargin={12}
                  />

                  <YAxis
                    allowDecimals={false}
                    tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
                    axisLine={false}
                    tickLine={false}
                    tickMargin={10}
                  />

                  <Tooltip content={<CustomTooltip />} cursor={false} />

                  <Bar
                    dataKey="count"
                    radius={[0, 0, 0, 0]}
                    maxBarSize={72}
                    isAnimationActive={interviewVisible}
                    animationBegin={200}
                    animationDuration={1200}
                    animationEasing="ease-out"
                    activeBar={{
                      stroke: "var(--text-primary)",
                      strokeWidth: 1,
                      fillOpacity: 0.85,
                    }}
                  >
                    {interviewStatuses.map((item) => (
                      <Cell
                        key={item.status}
                        fill={STATUS_COLORS[item.status] || "#94A3B8"}
                      />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <div className="analytics-empty-chart">
              No interview status data available yet.
            </div>
          )}
        </section>
      </main>
    </DashboardLayout>
  );
};

export default Analytics;
