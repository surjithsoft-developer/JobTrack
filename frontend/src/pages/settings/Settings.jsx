import { useState } from "react";
import {
  Sun,
  Moon,
  Check,
  Palette,
  UserRound,
  Mail,
  ShieldCheck,
  CalendarDays,
  CircleCheck,
  LockKeyhole,
  Eye,
  EyeOff,
  LoaderCircle,
  CheckCircle2,
  AlertCircle,
  KeyRound,
} from "lucide-react";

import DashboardLayout from "../../components/dashboard/DashboardLayout";
import { useTheme } from "../../context/ThemeContext";
import { useAuth } from "../../context/AuthContext";
import userService from "../../services/userService";

import "./Settings.css";

function Settings() {
  const { theme, setTheme } = useTheme();
  const { user } = useAuth();

  const [passwordData, setPasswordData] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });

  const [showPasswords, setShowPasswords] = useState({
    current: false,
    new: false,
    confirm: false,
  });

  const [passwordLoading, setPasswordLoading] = useState(false);
  const [passwordMessage, setPasswordMessage] = useState(null);

  const memberSince = user?.createdAt
    ? new Date(user.createdAt).toLocaleDateString("en-IN", {
        day: "numeric",
        month: "long",
        year: "numeric",
      })
    : "Not available";

  const profileItems = [
    {
      label: "Full name",
      value: user?.fullName || "Not available",
      icon: UserRound,
    },
    {
      label: "Email address",
      value: user?.email || "Not available",
      icon: Mail,
    },
    {
      label: "Account role",
      value: user?.role || "Not available",
      icon: ShieldCheck,
    },
    {
      label: "Member since",
      value: memberSince,
      icon: CalendarDays,
    },
  ];

  const handlePasswordChange = (event) => {
    const { name, value } = event.target;

    setPasswordData((previous) => ({
      ...previous,
      [name]: value,
    }));

    setPasswordMessage(null);
  };

  const togglePasswordVisibility = (field) => {
    setShowPasswords((previous) => ({
      ...previous,
      [field]: !previous[field],
    }));
  };

  const handleChangePassword = async (event) => {
    event.preventDefault();
    setPasswordMessage(null);

    if (
      !passwordData.currentPassword ||
      !passwordData.newPassword ||
      !passwordData.confirmPassword
    ) {
      setPasswordMessage({
        type: "error",
        text: "Please fill in all password fields.",
      });
      return;
    }

    if (passwordData.newPassword.length < 8) {
      setPasswordMessage({
        type: "error",
        text: "New password must contain at least 8 characters.",
      });
      return;
    }

    if (passwordData.newPassword === passwordData.currentPassword) {
      setPasswordMessage({
        type: "error",
        text: "Your new password must be different from your current password.",
      });
      return;
    }

    if (passwordData.newPassword !== passwordData.confirmPassword) {
      setPasswordMessage({
        type: "error",
        text: "New password and confirmation do not match.",
      });
      return;
    }

    try {
      setPasswordLoading(true);

      const response = await userService.changePassword({
        currentPassword: passwordData.currentPassword,
        newPassword: passwordData.newPassword,
      });

      setPasswordData({
        currentPassword: "",
        newPassword: "",
        confirmPassword: "",
      });

      setShowPasswords({
        current: false,
        new: false,
        confirm: false,
      });

      setPasswordMessage({
        type: "success",
        text: response?.message || "Password changed successfully.",
      });
    } catch (error) {
      setPasswordMessage({
        type: "error",
        text:
          error.response?.data?.message ||
          "Unable to change password. Please try again.",
      });
    } finally {
      setPasswordLoading(false);
    }
  };

  const renderPasswordField = (label, name, visibilityKey, placeholder) => {
    const visible = showPasswords[visibilityKey];

    return (
      <div className="settings-password-field" key={name}>
        <label htmlFor={name}>{label}</label>

        <div className="settings-password-input-wrapper">
          <LockKeyhole size={17} />

          <input
            id={name}
            name={name}
            type={visible ? "text" : "password"}
            value={passwordData[name]}
            onChange={handlePasswordChange}
            placeholder={placeholder}
            autoComplete={
              name === "currentPassword" ? "current-password" : "new-password"
            }
            disabled={passwordLoading}
          />

          <button
            type="button"
            className="settings-password-visibility"
            onClick={() => togglePasswordVisibility(visibilityKey)}
            aria-label={visible ? "Hide password" : "Show password"}
          >
            {visible ? <EyeOff size={17} /> : <Eye size={17} />}
          </button>
        </div>
      </div>
    );
  };

  return (
    <DashboardLayout>
      <main className="settings-page">
        <header className="settings-header">
          <div>
            <span className="settings-eyebrow">ACCOUNT PREFERENCES</span>
            <h1>Settings</h1>
            <p>Manage your account and personalize your JobTrack experience.</p>
          </div>
        </header>

        {/* Profile */}
        <section className="settings-section">
          <div className="settings-section__heading">
            <div className="settings-section__icon">
              <UserRound size={20} />
            </div>

            <div>
              <h2>Profile information</h2>
              <p>View your account information.</p>
            </div>
          </div>

          <div className="settings-card">
            <div className="settings-profile-header">
              <div className="settings-profile-avatar">
                {user?.fullName?.charAt(0)?.toUpperCase() || "U"}
              </div>

              <div className="settings-profile-identity">
                <h3>{user?.fullName || "User"}</h3>
                <p className="settings-profile-email">
                  {user?.email || "Email unavailable"}
                </p>
              </div>

              <span
                className={`settings-account-status ${
                  user?.active
                    ? "settings-account-status--active"
                    : "settings-account-status--inactive"
                }`}
              >
                <CircleCheck size={13} />
                {user?.active ? "Active account" : "Inactive account"}
              </span>
            </div>

            <div className="settings-profile-grid">
              {profileItems.map((item) => {
                const Icon = item.icon;

                return (
                  <div className="settings-profile-item" key={item.label}>
                    <div className="settings-profile-item__icon">
                      <Icon size={17} />
                    </div>

                    <div className="settings-profile-item__content">
                      <span>{item.label}</span>
                      <strong>{item.value}</strong>
                    </div>
                  </div>
                );
              })}
            </div>

            <p className="settings-profile-note">
              Your profile information is currently read-only.
            </p>
          </div>
        </section>

        {/* Appearance */}
        <section className="settings-section settings-appearance-section">
          <div className="settings-section__heading">
            <div className="settings-section__icon">
              <Palette size={20} />
            </div>

            <div>
              <h2>Appearance</h2>
              <p>Customize how JobTrack looks on your device.</p>
            </div>
          </div>

          <div className="settings-card">
            <div className="settings-card__header">
              <div>
                <h3>Theme preference</h3>
                <p>Choose your preferred appearance.</p>
              </div>

              <span className="settings-current-theme">
                {theme === "dark" ? "Dark mode" : "Light mode"}
              </span>
            </div>

            <div className="settings-theme-options">
              <button
                type="button"
                className={`settings-theme-option ${
                  theme === "light" ? "settings-theme-option--active" : ""
                }`}
                onClick={() => setTheme("light")}
                aria-pressed={theme === "light"}
              >
                <div className="settings-theme-preview settings-theme-preview--light">
                  <div className="settings-theme-preview__sidebar" />
                  <div className="settings-theme-preview__content">
                    <span />
                    <span />
                    <span />
                    <div />
                  </div>
                </div>

                <div className="settings-theme-option__footer">
                  <div className="settings-theme-option__label">
                    <Sun size={17} />
                    <span>Light</span>
                  </div>

                  {theme === "light" && (
                    <span className="settings-theme-check">
                      <Check size={14} />
                    </span>
                  )}
                </div>
              </button>

              <button
                type="button"
                className={`settings-theme-option ${
                  theme === "dark" ? "settings-theme-option--active" : ""
                }`}
                onClick={() => setTheme("dark")}
                aria-pressed={theme === "dark"}
              >
                <div className="settings-theme-preview settings-theme-preview--dark">
                  <div className="settings-theme-preview__sidebar" />
                  <div className="settings-theme-preview__content">
                    <span />
                    <span />
                    <span />
                    <div />
                  </div>
                </div>

                <div className="settings-theme-option__footer">
                  <div className="settings-theme-option__label">
                    <Moon size={17} />
                    <span>Dark</span>
                  </div>

                  {theme === "dark" && (
                    <span className="settings-theme-check">
                      <Check size={14} />
                    </span>
                  )}
                </div>
              </button>
            </div>

            <p className="settings-theme-note">
              Your preference is saved automatically and will be remembered when
              you return to JobTrack.
            </p>
          </div>
        </section>

        {/* Security */}
        <section className="settings-section settings-security-section">
          <div className="settings-section__heading">
            <div className="settings-section__icon">
              <ShieldCheck size={20} />
            </div>

            <div>
              <h2>Security</h2>
              <p>Keep your account and personal information secure.</p>
            </div>
          </div>

          <div className="settings-card">
            <div className="settings-card__header">
              <div className="settings-security-title">
                <div className="settings-security-icon">
                  <KeyRound size={19} />
                </div>

                <div>
                  <h3>Change password</h3>
                  <p>Choose a strong password to protect your account.</p>
                </div>
              </div>
            </div>

            <form
              className="settings-password-form"
              onSubmit={handleChangePassword}
            >
              {renderPasswordField(
                "Current password",
                "currentPassword",
                "current",
                "Enter your current password",
              )}

              {renderPasswordField(
                "New password",
                "newPassword",
                "new",
                "Enter your new password",
              )}

              {renderPasswordField(
                "Confirm new password",
                "confirmPassword",
                "confirm",
                "Re-enter your new password",
              )}

              <p className="settings-password-hint">
                Your new password must contain at least 8 characters and should
                be different from your current password.
              </p>

              {passwordMessage && (
                <div
                  className={`settings-password-message settings-password-message--${passwordMessage.type}`}
                  role="alert"
                >
                  {passwordMessage.type === "success" ? (
                    <CheckCircle2 size={17} />
                  ) : (
                    <AlertCircle size={17} />
                  )}

                  <span>{passwordMessage.text}</span>
                </div>
              )}

              <div className="settings-password-actions">
                <button
                  type="submit"
                  className="settings-password-submit"
                  disabled={passwordLoading}
                >
                  {passwordLoading ? (
                    <>
                      <LoaderCircle size={17} className="settings-spin" />
                      Updating password...
                    </>
                  ) : (
                    <>
                      <LockKeyhole size={17} />
                      Update password
                    </>
                  )}
                </button>
              </div>
            </form>

            <div className="settings-security-note">
              <ShieldCheck size={17} />
              <p>
                Changing your password revokes existing refresh tokens. Other
                sessions will need to sign in again.
              </p>
            </div>
          </div>
        </section>
      </main>
    </DashboardLayout>
  );
}

export default Settings;
