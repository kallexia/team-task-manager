import { TaskStatus } from './task-status';

export interface UpdateTaskStatusRequest {
  status: TaskStatus;
}