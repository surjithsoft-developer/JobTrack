import api from "./api";

const dashboardService = {
  getDashboardSummary: async () => {
    const response = await api.get("/dashboard/me");
    return response.data;
  },
};

export default dashboardService;
