import { TaskStatus } from './task-status';

export const TASK_STATUS_TRANSITIONS:
  Readonly<Record<TaskStatus, readonly TaskStatus[]>> = {

    TODO: ['IN_PROGRESS'],

    IN_PROGRESS: ['BLOCKED', 'DONE'],

    BLOCKED: ['IN_PROGRESS'],

    DONE: []

  };