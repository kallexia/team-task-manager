import { TaskPriority } from './task-priority';

export interface UpdateTaskRequest {
  title: string;
  description: string | null;
  priority: TaskPriority;
  deadline: string;
  assigneeId: string;
}