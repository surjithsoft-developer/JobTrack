import { Sun, Moon } from "lucide-react";

function AuthPanel({ children, theme, onToggleTheme }) {
  return (
    <section className={`auth-panel auth-panel--${theme}`}>
      <button
        type="button"
        className="auth-theme-toggle"
        onClick={onToggleTheme}
        aria-label={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
        title={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
      >
        {theme === "light" ? (
          <Moon size={19} strokeWidth={1.8} />
        ) : (
          <Sun size={19} strokeWidth={1.8} />
        )}
      </button>

      <div className="auth-panel__content">{children}</div>
    </section>
  );
}

export default AuthPanel;
