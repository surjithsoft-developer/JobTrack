
import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import activityLogService from "../services/activityLogService";

export function useApplicationActivityLogs(applicationId) {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["applicationActivityLogs", user?.id, applicationId],

    queryFn: () =>
      activityLogService.getApplicationActivities(
        user.id,
        applicationId,
      ),

    enabled: Boolean(user?.id && applicationId),
  });
}
