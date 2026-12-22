import { useQuery } from "@tanstack/react-query";
import applicationService from "../services/applicationService";
import { useAuth } from "../context/AuthContext";

export function useCompanyApplications(companyId) {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["companyApplications", companyId, user?.id],
    queryFn: () =>
      applicationService.getApplicationsByCompany(companyId, user.id),
    enabled: Boolean(companyId && user?.id),
  });
}
