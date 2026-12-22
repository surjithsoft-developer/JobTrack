import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import interviewService from "../services/interviewService";

export function useApplicationInterviews(applicationId) {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["applicationInterviews", applicationId, user?.id],

    queryFn: () => interviewService.getApplicationInterviews(applicationId),

    enabled: Boolean(applicationId && user?.id),
  });
}
