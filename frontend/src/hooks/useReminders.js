import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { useAuth } from "../context/AuthContext";
import reminderService from "../services/reminderService";

export function useReminders() {
  const { user } = useAuth();

  return useQuery({
    queryKey: ["reminders", user?.id],
    queryFn: () => reminderService.getAllReminders(user.id),
    enabled: Boolean(user?.id),
  });
}

export function useCreateReminder() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: (reminderData) =>
      reminderService.createReminder(user.id, reminderData),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["reminders", user?.id] });
      queryClient.invalidateQueries({ queryKey: ["dashboard", user?.id] });
    },
  });
}

export function useUpdateReminder() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ reminderId, reminderData }) =>
      reminderService.updateReminder(reminderId, user.id, reminderData),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["reminders", user?.id] });
      queryClient.invalidateQueries({ queryKey: ["dashboard", user?.id] });
    },
  });
}

export function useUpdateReminderCompletion() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: ({ reminderId, completed }) =>
      reminderService.updateReminderCompletion(reminderId, user.id, completed),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["reminders", user?.id] });
      queryClient.invalidateQueries({ queryKey: ["dashboard", user?.id] });
    },
  });
}

export function useDeleteReminder() {
  const queryClient = useQueryClient();
  const { user } = useAuth();

  return useMutation({
    mutationFn: (reminderId) =>
      reminderService.deleteReminder(reminderId, user.id),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["reminders", user?.id] });
      queryClient.invalidateQueries({ queryKey: ["dashboard", user?.id] });
    },
  });
}
