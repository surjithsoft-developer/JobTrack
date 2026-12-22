import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
} from "react";

import api from "../services/api";
import authService from "../services/authService";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [accessToken, setAccessToken] = useState(null);
  const [loading, setLoading] = useState(true);

  const initialized = useRef(false);

  const refreshPromise = useRef(null);

  const applyAccessToken = useCallback((token) => {
    setAccessToken(token);

    if (token) {
      api.defaults.headers.common.Authorization = `Bearer ${token}`;
    } else {
      delete api.defaults.headers.common.Authorization;
    }
  }, []);

  const fetchCurrentUser = useCallback(async () => {
    const response = await api.get("/users/me");
    setUser(response.data);
    return response.data;
  }, []);

  const login = useCallback(
    async (credentials) => {
      const response = await authService.login(credentials);

      applyAccessToken(response.accessToken);

      try {
        await fetchCurrentUser();
      } catch (error) {
        applyAccessToken(null);
        setUser(null);
        throw error;
      }
    },
    [applyAccessToken, fetchCurrentUser],
  );

  const register = useCallback(async (userData) => {
    return await authService.register(userData);
  }, []);

  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } finally {
      applyAccessToken(null);
      setUser(null);
    }
  }, [applyAccessToken]);

  useEffect(() => {
    const interceptorId = api.interceptors.response.use(
      (response) => response,

      async (error) => {
        const originalRequest = error.config;

        if (
          error.response?.status !== 401 ||
          !originalRequest ||
          originalRequest._retry ||
          originalRequest.url?.includes("/auth/")
        ) {
          return Promise.reject(error);
        }

        originalRequest._retry = true;

        try {
          if (!refreshPromise.current) {
            refreshPromise.current = authService
              .refresh()
              .then((response) => {
                applyAccessToken(response.accessToken);
                return response.accessToken;
              })
              .catch((refreshError) => {
                applyAccessToken(null);
                setUser(null);
                throw refreshError;
              })
              .finally(() => {
                refreshPromise.current = null;
              });
          }

          const newToken = await refreshPromise.current;

          originalRequest.headers = originalRequest.headers || {};
          originalRequest.headers.Authorization = `Bearer ${newToken}`;

          return api(originalRequest);
        } catch (refreshError) {
          return Promise.reject(refreshError);
        }
      },
    );

    return () => {
      api.interceptors.response.eject(interceptorId);
    };
  }, [applyAccessToken]);

  useEffect(() => {
    if (initialized.current) return;

    initialized.current = true;

    const restoreSession = async () => {
      try {
        const response = await authService.refresh();

        applyAccessToken(response.accessToken);

        await fetchCurrentUser();
      } catch {
        applyAccessToken(null);
        setUser(null);
      } finally {
        setLoading(false);
      }
    };

    restoreSession();
  }, [applyAccessToken, fetchCurrentUser]);

  const value = {
    user,
    accessToken,
    loading,
    isAuthenticated: Boolean(user && accessToken),
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider");
  }

  return context;
}
