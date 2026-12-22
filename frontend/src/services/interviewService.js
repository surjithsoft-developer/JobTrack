import api from "./api";

const interviewService = {
  getScheduledInterviews: async () => {
    const response = await api.get("/interviews/status/SCHEDULED");
    return response.data;
  },

  getInterviewsByStatus: async (status) => {
    const response = await api.get(`/interviews/status/${status}`);
    return response.data;
  },

  createInterview: async (interviewData) => {
    const response = await api.post("/interviews", interviewData);
    return response.data;
  },

  getApplicationInterviews: async (applicationId) => {
    const response = await api.get(`/interviews/application/${applicationId}`);
    return response.data;
  },

  updateInterview: async (interviewId, interviewData) => {
    const response = await api.put(`/interviews/${interviewId}`, interviewData);
    return response.data;
  },

  updateInterviewStatus: async (interviewId, status) => {
    const response = await api.patch(`/interviews/${interviewId}/status`, {
      status,
    });
    return response.data;
  },

  deleteInterview: async (interviewId) => {
    await api.delete(`/interviews/${interviewId}`);
  },
};

export default interviewService;
