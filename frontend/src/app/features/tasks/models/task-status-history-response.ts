import { TaskStatus } from './task-status';

export interface TaskStatusHistoryResponse {

  id: number;
  taskId: number;
  previousStatus: TaskStatus;
  newStatus: TaskStatus;
  changedById: string;
  changedByDisplayName: string;
  changedAt: string;

}