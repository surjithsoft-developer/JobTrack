import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import applicationNoteService from "../services/applicationNoteService";

export function useDeleteApplicationNote() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ noteId }) =>
      applicationNoteService.deleteNote(noteId, user.id),

    onSuccess: (_, variables) => {
      // Refresh application notes.
      queryClient.invalidateQueries({
        queryKey: [
          "applicationNotes",
          Number(variables.applicationId),
          user.id,
        ],
      });

      // Refresh activity timeline.
      queryClient.invalidateQueries({
        queryKey: ["activityLogs", user.id],
      });
    },
  });
}
