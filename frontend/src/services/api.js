import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api/v1",
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: "XSRF-TOKEN",
  xsrfHeaderName: "X-XSRF-TOKEN",
});

let csrfPromise = null;

const getCsrfToken = async () => {
  if (!csrfPromise) {
    csrfPromise = api
      .get("/auth/csrf")
      .then((response) => response.data.token)
      .finally(() => {
        csrfPromise = null;
      });
  }

  return csrfPromise;
};

api.interceptors.request.use(async (config) => {
  const method = config.method?.toLowerCase();

  const requiresCsrf = ["post", "put", "patch", "delete"].includes(method);

  if (requiresCsrf && !config.url?.includes("/auth/csrf")) {
    const token = await getCsrfToken();

    config.headers = config.headers || {};
    config.headers["X-XSRF-TOKEN"] = token;
  }

  return config;
});

export default api;
