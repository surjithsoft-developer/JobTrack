import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../context/AuthContext";
import interviewService from "../services/interviewService";

export function useUpcomingInterviews() {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["upcomingInterviews", user?.id],

    queryFn: () => interviewService.getScheduledInterviews(),

    enabled: Boolean(user?.id),

    select: (interviews) => {
      const now = new Date();

      return interviews
        .filter((interview) => new Date(interview.scheduledAt) > now)
        .sort((a, b) => new Date(a.scheduledAt) - new Date(b.scheduledAt))
        .slice(0, 3);
    },
  });
}
