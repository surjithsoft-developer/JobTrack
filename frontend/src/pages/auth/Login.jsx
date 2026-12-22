import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { Eye, EyeOff, ArrowRight, Mail, Lock } from "lucide-react";

import { useAuth } from "../../context/AuthContext";

const loginSchema = z.object({
  email: z
    .string()
    .trim()
    .min(1, "Email address is required")
    .email("Enter a valid email address"),
  password: z.string().min(1, "Password is required"),
});

function Login() {
  const navigate = useNavigate();
  const { login } = useAuth();

  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState("");

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: "",
      password: "",
    },
  });

  const onSubmit = async (data) => {
    setServerError("");

    try {
      await login({
        email: data.email,
        password: data.password,
      });

      navigate("/dashboard", { replace: true });
    } catch (error) {
      setServerError(
        error.response?.data?.message ||
          "Unable to sign in. Please check your credentials.",
      );
    }
  };

  return (
    <div className="auth-form auth-form--login">
      <span className="auth-form__eyebrow">WELCOME BACK</span>

      <h2 className="auth-form__title">Sign in to JobTrack.</h2>

      <p className="auth-form__description">
        Your next opportunity is one login away.
      </p>

      <form
        className="auth-form__fields"
        onSubmit={handleSubmit(onSubmit)}
        noValidate
      >
        <div className="auth-field">
          <label htmlFor="login-email">Email address</label>

          <div className="auth-field__control">
            <Mail size={18} />

            <input
              id="login-email"
              className="auth-field__input"
              type="email"
              placeholder="you@example.com"
              autoComplete="email"
              {...register("email")}
            />
          </div>

          {errors.email && (
            <p className="auth-field__error">{errors.email.message}</p>
          )}
        </div>

        <div className="auth-field">
          <label htmlFor="login-password">Password</label>

          <div className="auth-field__control">
            <Lock size={18} />

            <input
              id="login-password"
              className="auth-field__input"
              type={showPassword ? "text" : "password"}
              placeholder="Enter your password"
              autoComplete="current-password"
              {...register("password")}
            />

            <button
              type="button"
              className="auth-password-toggle"
              onClick={() => setShowPassword((value) => !value)}
              aria-label={showPassword ? "Hide password" : "Show password"}
            >
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>

          {errors.password && (
            <p className="auth-field__error">{errors.password.message}</p>
          )}
        </div>

        <div className="auth-form__options">
          <label className="auth-checkbox">
            <input type="checkbox" />
            <span>Remember me</span>
          </label>

          <Link to="/forgot-password">Forgot password?</Link>
        </div>

        {serverError && (
          <p className="auth-form__server-error" role="alert">
            {serverError}
          </p>
        )}

        <button type="submit" className="auth-submit" disabled={isSubmitting}>
          <span>{isSubmitting ? "Signing in..." : "Sign in"}</span>

          {!isSubmitting && <ArrowRight size={18} />}
        </button>
      </form>

      <div className="auth-form__divider">
        <span>or</span>
      </div>

      <p className="auth-form__register">
        Don't have an account? <Link to="/register">Create an account</Link>
      </p>
    </div>
  );
}

export default Login;
