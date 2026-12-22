import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: "XSRF-TOKEN",
  xsrfHeaderName: "X-XSRF-TOKEN",
});

let csrfPromise = null;

api.interceptors.request.use(async (config) => {
  const method = config.method?.toLowerCase();

  const requiresCsrf = ["post", "put", "patch", "delete"].includes(method);

  if (requiresCsrf && !config.url?.includes("/auth/csrf")) {
    if (!csrfPromise) {
      csrfPromise = api.get("/auth/csrf").finally(() => {
        csrfPromise = null;
      });
    }

    await csrfPromise;
  }

  return config;
});

export default api;
