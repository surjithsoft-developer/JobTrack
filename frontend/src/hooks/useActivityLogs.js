import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import activityLogService from "../services/activityLogService";

export function useActivityLogs() {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["activityLogs", user?.id],

    queryFn: () => activityLogService.getUserActivities(user.id),

    enabled: Boolean(user?.id),
  });
}
