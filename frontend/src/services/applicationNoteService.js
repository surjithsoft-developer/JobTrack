import api from "./api";

const applicationNoteService = {
  createNote: async (userId, noteData) => {
    const response = await api.post(`/notes/user/${userId}`, noteData);

    return response.data;
  },

  getNotesByApplication: async (applicationId, userId) => {
    const response = await api.get(
      `/notes/application/${applicationId}/user/${userId}`,
    );

    return response.data;
  },

  getNoteById: async (noteId, userId) => {
    const response = await api.get(`/notes/${noteId}/user/${userId}`);

    return response.data;
  },

  updateNote: async (noteId, userId, noteData) => {
    const response = await api.put(`/notes/${noteId}/user/${userId}`, noteData);

    return response.data;
  },

  deleteNote: async (noteId, userId) => {
    await api.delete(`/notes/${noteId}/user/${userId}`);
  },
};

export default applicationNoteService;
