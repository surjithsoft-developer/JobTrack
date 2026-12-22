import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import applicationNoteService from "../services/applicationNoteService";

export function useCreateApplicationNote() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: (noteData) =>
      applicationNoteService.createNote(user.id, {
        ...noteData,
        applicationId: Number(noteData.applicationId),
      }),

    onSuccess: (_, noteData) => {
      // Refresh application notes.
      queryClient.invalidateQueries({
        queryKey: ["applicationNotes", Number(noteData.applicationId), user.id],
      });

      // Refresh activity timeline.
      queryClient.invalidateQueries({
        queryKey: ["activityLogs", user.id],
      });
    },
  });
}
