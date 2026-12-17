import { Component, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';

import { TaskResponse } from '../../models/task-response';
import { TaskStatus } from '../../models/task-status';
import { TaskPriority } from '../../models/task-priority';

@Component({
  selector: 'app-task-table',
  imports: [DatePipe],
  templateUrl: './task-table.html',
  styleUrl: './task-table.css'
})
export class TaskTable {

  readonly tasks = input.required<TaskResponse[]>();
  readonly viewTask = output<number>();

  readonly statusLabels: Record<TaskStatus, string> = {
  TODO: 'To Do',
  IN_PROGRESS: 'In Progress',
  BLOCKED: 'Blocked',
  DONE: 'Done'
};

  readonly priorityLabels: Record<TaskPriority, string> = {
    LOW: 'Low',
    MEDIUM: 'Medium',
    HIGH: 'High'
  };

  readonly isAssigner = input(false);
  readonly actionsDisabled = input(false);
  readonly editTask = output<TaskResponse>();
  readonly deleteTask = output<TaskResponse>();
  readonly deleteDisabled = input(false);
  readonly viewDisabled = input(false);

}