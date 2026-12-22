import { useQuery } from "@tanstack/react-query";
import applicationService from "../services/applicationService";
import { useAuth } from "../context/AuthContext";

export function useApplications() {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["applications", user?.id],
    queryFn: () => applicationService.getAllApplications(user.id),
    enabled: Boolean(user?.id),
  });
}
