import { useMutation, useQueryClient } from "@tanstack/react-query";

import applicationService from "../services/applicationService";

export function useCreateApplication() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ userId, applicationData }) =>
      applicationService.createApplication(userId, applicationData),

    onSuccess: (_, variables) => {
      // Refresh dashboard.
      queryClient.invalidateQueries({
        queryKey: ["dashboard"],
      });

      // Refresh applications list.
      queryClient.invalidateQueries({
        queryKey: ["applications"],
      });

      // Refresh activity timeline.
      queryClient.invalidateQueries({
        queryKey: ["activityLogs", variables.userId],
      });
    },
  });
}
