import { useMutation, useQueryClient } from "@tanstack/react-query";

import applicationService from "../services/applicationService";

export function useDeleteApplication() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ applicationId, userId }) =>
      applicationService.deleteApplication(applicationId, userId),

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

      // Remove deleted application's cached details.
      queryClient.removeQueries({
        queryKey: ["application", applicationId],
      });

      // Refresh activity timeline.
      queryClient.invalidateQueries({
        queryKey: ["activityLogs", variables.userId],
      });
    },
  });
}