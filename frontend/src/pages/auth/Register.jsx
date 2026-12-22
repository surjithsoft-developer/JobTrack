import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { User, Mail, Lock, Eye, EyeOff, ArrowRight } from "lucide-react";

import { useAuth } from "../../context/AuthContext";

const registerSchema = z
  .object({
    fullName: z.string().trim().min(1, "Full name is required").max(150),
    email: z.string().trim().email("Enter a valid email address"),
    password: z
      .string()
      .min(8, "Password must contain at least 8 characters")
      .max(100, "Password cannot exceed 100 characters"),
    confirmPassword: z.string().min(1, "Please confirm your password"),
    agreeToTerms: z.literal(true, {
      error: "Please accept the Terms and Privacy Policy",
    }),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });

function Register() {
  const navigate = useNavigate();
  const { register: registerUser } = useAuth();

  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [serverError, setServerError] = useState("");

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      fullName: "",
      email: "",
      password: "",
      confirmPassword: "",
      agreeToTerms: false,
    },
  });

  const onSubmit = async (data) => {
    setServerError("");

    try {
      await registerUser({
        fullName: data.fullName,
        email: data.email,
        password: data.password,
      });

      navigate("/login", {
        replace: true,
        state: { registrationSuccess: true },
      });
    } catch (error) {
      setServerError(
        error.response?.data?.message ||
          "Unable to create your account. Please try again.",
      );
    }
  };

  return (
    <div className="auth-form">
      <span className="auth-form__eyebrow">START YOUR JOURNEY</span>

      <h2 className="auth-form__title">Create your account.</h2>

      <p className="auth-form__description">
        Build momentum towards your next career opportunity.
      </p>

      <form
        className="auth-form__fields"
        onSubmit={handleSubmit(onSubmit)}
        noValidate
      >
        <div className="auth-field">
          <label htmlFor="register-name">Full name</label>
          <div className="auth-field__input">
            <User size={18} />
            <input
              id="register-name"
              type="text"
              placeholder="Your full name"
              autoComplete="name"
              {...register("fullName")}
            />
          </div>
          {errors.fullName && (
            <p className="auth-field__error">{errors.fullName.message}</p>
          )}
        </div>

        <div className="auth-field">
          <label htmlFor="register-email">Email address</label>
          <div className="auth-field__input">
            <Mail size={18} />
            <input
              id="register-email"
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
          <label htmlFor="register-password">Password</label>
          <div className="auth-field__input">
            <Lock size={18} />
            <input
              id="register-password"
              type={showPassword ? "text" : "password"}
              placeholder="At least 8 characters"
              autoComplete="new-password"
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

        <div className="auth-field">
          <label htmlFor="register-confirm-password">Confirm password</label>
          <div className="auth-field__input">
            <Lock size={18} />
            <input
              id="register-confirm-password"
              type={showConfirmPassword ? "text" : "password"}
              placeholder="Re-enter your password"
              autoComplete="new-password"
              {...register("confirmPassword")}
            />
            <button
              type="button"
              className="auth-password-toggle"
              onClick={() => setShowConfirmPassword((value) => !value)}
              aria-label={
                showConfirmPassword ? "Hide password" : "Show password"
              }
            >
              {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {errors.confirmPassword && (
            <p className="auth-field__error">
              {errors.confirmPassword.message}
            </p>
          )}
        </div>

        <label className="auth-checkbox auth-checkbox--terms">
          <input type="checkbox" {...register("agreeToTerms")} />
          <span>I agree to the Terms of Service and Privacy Policy.</span>
        </label>

        {errors.agreeToTerms && (
          <p className="auth-field__error">{errors.agreeToTerms.message}</p>
        )}

        {serverError && (
          <p className="auth-form__server-error" role="alert">
            {serverError}
          </p>
        )}

        <button type="submit" className="auth-submit" disabled={isSubmitting}>
          <span>{isSubmitting ? "Creating account..." : "Create account"}</span>
          {!isSubmitting && <ArrowRight size={18} />}
        </button>
      </form>

      <p className="auth-form__register">
        Already have an account? <Link to="/login">Sign in</Link>
      </p>
    </div>
  );
}

export default Register;
