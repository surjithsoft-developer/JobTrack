import api from "./api";

const reminderService = {
  createReminder: async (userId, reminderData) =>
    (await api.post(`/reminders/user/${userId}`, reminderData)).data,

  getAllReminders: async (userId) =>
    (await api.get(`/reminders/user/${userId}`)).data,

  getReminderById: async (reminderId, userId) =>
    (await api.get(`/reminders/${reminderId}/user/${userId}`)).data,

  getRemindersByApplication: async (applicationId, userId) =>
    (await api.get(`/reminders/application/${applicationId}/user/${userId}`))
      .data,

  updateReminder: async (reminderId, userId, reminderData) =>
    (await api.put(`/reminders/${reminderId}/user/${userId}`, reminderData))
      .data,

  updateReminderCompletion: async (reminderId, userId, completed) =>
    (
      await api.patch(
        `/reminders/${reminderId}/user/${userId}/completion`,
        null,
        { params: { completed } },
      )
    ).data,

  deleteReminder: async (reminderId, userId) => {
    await api.delete(`/reminders/${reminderId}/user/${userId}`);
  },
};

export default reminderService;
