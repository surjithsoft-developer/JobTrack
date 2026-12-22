
import api from "./api";

const userService = {
  getMyProfile: async () => {
    const response = await api.get("/users/me");
    return response.data;
  },

  changePassword: async (passwordData) => {
    const response = await api.patch(
      "/users/me/change-password",
      passwordData
    );

    return response.data;
  },
};

export default userService;
