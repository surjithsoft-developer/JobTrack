import { useMutation, useQueryClient } from "@tanstack/react-query";

import { useAuth } from "../context/AuthContext";
import interviewService from "../services/interviewService";

export function useCreateInterview() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: (interviewData) =>
      interviewService.createInterview(interviewData),

    onSuccess: (_, interviewData) => {
      const applicationId = Number(interviewData.applicationId);

      queryClient.invalidateQueries({
        queryKey: ["upcomingInterviews", user.id],
      });

      queryClient.invalidateQueries({
        queryKey: ["applicationInterviews", applicationId, user.id],
      });

      queryClient.invalidateQueries({
        queryKey: ["applications"],
      });

      queryClient.invalidateQueries({
        queryKey: ["application", applicationId],
      });

      queryClient.invalidateQueries({
        queryKey: ["dashboard"],
      });

      queryClient.invalidateQueries({
        queryKey: ["activityLogs", user.id],
      });
    },
  });
}
