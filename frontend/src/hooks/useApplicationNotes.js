import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import applicationNoteService from "../services/applicationNoteService";

export function useApplicationNotes(applicationId) {
  const { user } = useAuth();

  const normalizedApplicationId = Number(applicationId);

  return useQuery({
    queryKey: [
      "applicationNotes",
      normalizedApplicationId,
      user?.id,
    ],

    queryFn: () =>
      applicationNoteService.getNotesByApplication(
        normalizedApplicationId,
        user.id,
      ),

    enabled: Boolean(normalizedApplicationId && user?.id),
  });
}