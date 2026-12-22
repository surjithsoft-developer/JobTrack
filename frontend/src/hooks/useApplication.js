import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import applicationService from "../services/applicationService";

export function useApplication(applicationId) {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["application", applicationId, user?.id],

    queryFn: () =>
      applicationService.getApplicationById(applicationId, user.id),

    enabled: Boolean(applicationId && user?.id),
  });
}
