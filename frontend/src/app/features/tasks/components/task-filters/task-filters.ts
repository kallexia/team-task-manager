import { Component, input, output } from '@angular/core';

import { TaskStatus } from '../../models/task-status';
import { UserResponse } from '../../models/user-response';

@Component({
  selector: 'app-task-filters',
  imports: [],
  templateUrl: './task-filters.html',
  styleUrl: './task-filters.css'
})
export class TaskFilters {

  readonly assignees = input.required<UserResponse[]>();

  readonly selectedStatus = input<TaskStatus | ''>('');

  readonly selectedAssignee = input('');

  readonly disabled = input(false);

  readonly assigneesLoading = input(false);

  readonly statusChanged = output<TaskStatus | ''>();

  readonly assigneeChanged = output<string>();

  readonly cleared = output<void>();

  onStatusChange(event: Event): void {

    const select = event.target as HTMLSelectElement;

    this.statusChanged.emit(
      select.value as TaskStatus | ''
    );
  }

  onAssigneeChange(event: Event): void {

    const select = event.target as HTMLSelectElement;

    this.assigneeChanged.emit(select.value);
  }
}