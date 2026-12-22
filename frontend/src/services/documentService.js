import api from "./api";

const documentService = {
  uploadDocument: async (userId, file, applicationId = null) => {
    const formData = new FormData();

    formData.append("file", file);

    if (applicationId !== null) {
      formData.append("applicationId", applicationId);
    }

    const response = await api.post(
      `/documents/user/${userId}/upload`,
      formData,
    );

    return response.data;
  },

  getAllDocuments: async (userId) => {
    const response = await api.get(`/documents/user/${userId}`);

    return response.data;
  },

  getDocumentsByApplication: async (applicationId, userId) => {
    const response = await api.get(
      `/documents/application/${applicationId}/user/${userId}`,
    );

    return response.data;
  },

  getDocumentById: async (documentId, userId) => {
    const response = await api.get(`/documents/${documentId}/user/${userId}`);

    return response.data;
  },

  downloadDocument: async (documentId, userId) => {
    const response = await api.get(
      `/documents/${documentId}/user/${userId}/download`,
      {
        responseType: "blob",
      },
    );

    return response.data;
  },

  deleteDocument: async (documentId, userId) => {
    await api.delete(`/documents/${documentId}/user/${userId}`);
  },
};

export default documentService;
