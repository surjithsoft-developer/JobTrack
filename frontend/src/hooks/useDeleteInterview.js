import { useMutation, useQueryClient } from "@tanstack/react-query";

import { useAuth } from "../context/AuthContext";
import interviewService from "../services/interviewService";

export function useDeleteInterview() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ interviewId }) =>
      interviewService.deleteInterview(interviewId),

    onSuccess: async (_, variables) => {
      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["allInterviews", user?.id],
        }),
        queryClient.invalidateQueries({
          queryKey: [
            "applicationInterviews",
            Number(variables.applicationId),
            user?.id,
          ],
        }),
        queryClient.invalidateQueries({
          queryKey: ["upcomingInterviews", user?.id],
        }),
        queryClient.invalidateQueries({
          queryKey: ["dashboard"],
        }),
        queryClient.invalidateQueries({
          queryKey: ["activityLogs", user?.id],
        }),
      ]);
    },
  });
}
