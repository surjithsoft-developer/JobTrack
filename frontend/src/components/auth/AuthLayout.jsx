import AuthShowcase from "./AuthShowcase";
import AuthPanel from "./AuthPanel";
import "../../styles/Auth.css";

function AuthLayout({
  children,
  theme = "light",
  onToggleTheme,
  isFlipped = false,
}) {
  return (
    <main className={`auth-layout auth-layout--${theme}`}>
      <AuthShowcase />

      <div
        className={`auth-layout__right ${
          isFlipped ? "auth-layout__right--flipped" : ""
        }`}
      >
        <AuthPanel theme={theme} onToggleTheme={onToggleTheme}>
          {children}
        </AuthPanel>
      </div>
    </main>
  );
}

export default AuthLayout;
