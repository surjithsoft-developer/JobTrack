import { useLocation } from "react-router-dom";
import { flushSync } from "react-dom";

import AuthLayout from "../../components/auth/AuthLayout";
import Login from "./Login";
import Register from "./Register";
import { useTheme } from "../../context/ThemeContext";

function AuthPage() {
  const location = useLocation();
  const { theme, toggleTheme } = useTheme();

  const isRegister = location.pathname === "/register";

  const handleThemeToggle = (event) => {
    const buttonRect = event.currentTarget.getBoundingClientRect();

    const panel = event.currentTarget.closest(".auth-panel");
    if (!panel) return;

    const panelRect = panel.getBoundingClientRect();

    const x = buttonRect.left + buttonRect.width / 2 - panelRect.left;
    const y = buttonRect.top + buttonRect.height / 2 - panelRect.top;

    document.documentElement.style.setProperty("--theme-x", `${x}px`);
    document.documentElement.style.setProperty("--theme-y", `${y}px`);

    if (document.startViewTransition) {
      document.startViewTransition(() => {
        flushSync(() => {
          toggleTheme();
        });
      });
    } else {
      toggleTheme();
    }
  };

  return (
    <AuthLayout
      theme={theme}
      onToggleTheme={handleThemeToggle}
      isFlipped={isRegister}
    >
      <div
        className={`auth-flip-card ${
          isRegister ? "auth-flip-card--register" : ""
        }`}
      >
        <div className="auth-flip-card__face auth-flip-card__front">
          <Login />
        </div>

        <div className="auth-flip-card__face auth-flip-card__back">
          <Register />
        </div>
      </div>
    </AuthLayout>
  );
}

export default AuthPage;
