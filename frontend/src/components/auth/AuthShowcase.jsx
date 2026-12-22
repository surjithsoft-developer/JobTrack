import { ArrowUpRight } from "lucide-react";

function AuthShowcase() {
  return (
    <section className="auth-showcase">
      <div className="auth-showcase__image" />

      <div className="auth-showcase__overlay" />

      <div className="auth-showcase__content">
        <div className="auth-showcase__brand">
          <span className="auth-showcase__brand-mark">J</span>
          <span>JobTrack</span>
        </div>

        <div className="auth-showcase__message">
          <span className="auth-showcase__eyebrow">YOUR CAREER, IN MOTION</span>

          <h1>
            Turn your
            <br />
            ambitions into
            <br />
            <span>achievements.</span>
          </h1>

          <p>
            A clearer path to your next opportunity. Organize your applications,
            track your progress, and take control of your career journey.
          </p>

          <div className="auth-showcase__tagline">
            <span>Plan</span>
            <span className="auth-showcase__dot">·</span>
            <span>Apply</span>
            <span className="auth-showcase__dot">·</span>
            <span>Grow</span>
          </div>
        </div>

        <div className="auth-showcase__footer">
          <span>MAKE YOUR NEXT MOVE COUNT.</span>

          <ArrowUpRight size={20} strokeWidth={1.5} />
        </div>
      </div>
    </section>
  );
}

export default AuthShowcase;
