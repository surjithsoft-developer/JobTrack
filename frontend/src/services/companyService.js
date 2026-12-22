import api from "./api";

const companyService = {
  getAllCompanies: async () => {
    const response = await api.get("/companies");
    return response.data;
  },

  getCompanyById: async (companyId) => {
    const response = await api.get(`/companies/${companyId}`);
    return response.data;
  },

  createCompany: async (companyData) => {
    const response = await api.post("/companies", companyData);
    return response.data;
  },

  updateCompany: async (companyId, companyData) => {
    const response = await api.put(`/companies/${companyId}`, companyData);
    return response.data;
  },
};

export default companyService;
