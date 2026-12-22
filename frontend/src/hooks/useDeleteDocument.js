import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import documentService from "../services/documentService";

export function useDeleteDocument() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ documentId }) =>
      documentService.deleteDocument(documentId, user.id),

    onSuccess: (_, variables) => {
      const applicationId =
        variables.applicationId === null ||
        variables.applicationId === undefined ||
        variables.applicationId === ""
          ? null
          : Number(variables.applicationId);

      if (applicationId !== null && Number.isFinite(applicationId)) {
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
