import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import applicationNoteService from "../services/applicationNoteService";

export function useUpdateApplicationNote() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ noteId, noteData }) =>
      applicationNoteService.updateNote(noteId, user.id, noteData),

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
