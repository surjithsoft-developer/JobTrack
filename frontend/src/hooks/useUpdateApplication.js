import { useMutation, useQueryClient } from "@tanstack/react-query";

import applicationService from "../services/applicationService";

export function useUpdateApplication() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ applicationId, userId, applicationData }) =>
      applicationService.updateApplication(
        applicationId,
        userId,
        applicationData,
      ),

    onSuccess: (_, variables) => {
      const applicationId = Number(variables.applicationId);

      // Refresh applications list.
      queryClient.invalidateQueries({
        queryKey: ["applications"],
      });

      // Refresh dashboard data.
      queryClient.invalidateQueries({
        queryKey: ["dashboard"],
      });

      // Refresh individual application details.
      queryClient.invalidateQueries({
        queryKey: ["application", applicationId],
      });

      // Refresh activity timeline.
      queryClient.invalidateQueries({
        queryKey: ["activityLogs", variables.userId],
      });
    },
  });
}
