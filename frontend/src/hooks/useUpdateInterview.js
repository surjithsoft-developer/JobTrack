import { useMutation, useQueryClient } from "@tanstack/react-query";

import { useAuth } from "../context/AuthContext";
import interviewService from "../services/interviewService";

export function useUpdateInterview() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ interviewId, interviewData }) =>
      interviewService.updateInterview(interviewId, interviewData),

    onSuccess: async (_, variables) => {
      const applicationId = Number(variables.interviewData.applicationId);

      await Promise.all([
        queryClient.invalidateQueries({
          queryKey: ["allInterviews", user?.id],
        }),
        queryClient.invalidateQueries({
          queryKey: ["applicationInterviews", applicationId, user?.id],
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
