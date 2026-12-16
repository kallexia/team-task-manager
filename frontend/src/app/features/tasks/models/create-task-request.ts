import { TaskPriority } from './task-priority';

export interface CreateTaskRequest {
  title: string;
  description: string | null;
  priority: TaskPriority;
  deadline: string;
  assigneeId: string;
}