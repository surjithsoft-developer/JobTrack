import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import documentService from "../services/documentService";

export function useApplicationDocuments(applicationId) {
  const { user } = useAuth();

  const normalizedApplicationId = Number(applicationId);

  return useQuery({
    queryKey: [
      "applicationDocuments",
      normalizedApplicationId,
      user?.id,
    ],
    queryFn: () =>
      documentService.getDocumentsByApplication(
        normalizedApplicationId,
        user.id,
      ),
    enabled: Boolean(
      normalizedApplicationId && user?.id,
    ),
  });
}