import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import documentService from "../services/documentService";

export function useUploadDocument() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ file, applicationId }) => {
      const normalizedApplicationId =
        applicationId === null ||
        applicationId === undefined ||
        applicationId === ""
          ? null
          : Number(applicationId);

      return documentService.uploadDocument(
        user.id,
        file,
        normalizedApplicationId,
      );
    },

    onSuccess: (_, variables) => {
      const applicationId =
        variables.applicationId === null ||
        variables.applicationId === undefined ||
        variables.applicationId === ""
          ? null
          : Number(variables.applicationId);

      if (applicationId !== null) {
        queryClient.invalidateQueries({
          queryKey: ["applicationDocuments", applicationId, user.id],
        });
      }

      queryClient.invalidateQueries({
        queryKey: ["documents", user.id],
      });

      queryClient.invalidateQueries({
        queryKey: ["activityLogs", user.id],
      });
    },
  });
}
