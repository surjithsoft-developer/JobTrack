
import api from "./api";

const activityLogService = {
  // Fetch all activities belonging to a user.
  getUserActivities: async (userId) => {
    const response = await api.get(`/activity-logs/user/${userId}`);

    return response.data;
  },

  // Fetch activities belonging to a specific application.
  getApplicationActivities: async (userId, applicationId) => {
    const response = await api.get(
      `/activity-logs/user/${userId}/application/${applicationId}`,
    );

    return response.data;
  },
};

export default activityLogService;
