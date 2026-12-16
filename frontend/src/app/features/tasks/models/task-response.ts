import { TaskStatus } from './task-status';
import { TaskPriority } from './task-priority';

export interface TaskResponse {
  id: number;
  title: string;
  description: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  deadline: string;
  assigneeId: string;
  assigneeDisplayName: string;
  createdById: string;
  createdByDisplayName: string;
  createdAt: string;
  overdue: boolean;
}