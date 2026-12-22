import api from "./api";

const applicationService = {
  createApplication: async (userId, applicationData) => {
    const response = await api.post(
      `/applications/user/${userId}`,
      applicationData,
    );

    return response.data;
  },

  getAllApplications: async (userId) => {
    const response = await api.get(`/applications/user/${userId}`);

    return response.data;
  },

  getApplicationById: async (applicationId, userId) => {
    const response = await api.get(
      `/applications/${applicationId}/user/${userId}`,
    );

    return response.data;
  },

  getApplicationsByCompany: async (companyId, userId) => {
    const response = await api.get(
      `/applications/company/${companyId}/user/${userId}`,
    );

    return response.data;
  },

  updateApplication: async (applicationId, userId, applicationData) => {
    const response = await api.put(
      `/applications/${applicationId}/user/${userId}`,
      applicationData,
    );

    return response.data;
  },

  updateApplicationStatus: async (applicationId, userId, status) =>
    (
      await api.patch(`/applications/${applicationId}/user/${userId}/status`, {
        status,
      })
    ).data,

  deleteApplication: async (applicationId, userId) => {
    await api.delete(`/applications/${applicationId}/user/${userId}`);
  },
};

export default applicationService;
