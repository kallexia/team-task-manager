import {
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal
} from '@angular/core';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { Header } from '../../../../shared/components/header/header';
import { AuthService } from '../../../../core/auth/auth.service';
import { TaskTable } from '../../components/task-table/task-table';
import { TaskDetails } from '../../components/task-details/task-details';

import { TaskService } from '../../services/task.service';
import { TaskResponse } from '../../models/task-response';
import { TaskFilters } from '../../components/task-filters/task-filters';
import { UserService } from '../../services/user.service';
import { UserResponse } from '../../models/user-response';
import { TaskStatus } from '../../models/task-status';

@Component({
  selector: 'app-task-list',
  imports: [Header, TaskTable, TaskDetails, TaskFilters],
  templateUrl: './task-list.html',
  styleUrl: './task-list.css'
})
export class TaskList implements OnInit {

  private readonly taskService = inject(TaskService);
  private readonly userService = inject(UserService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly tasks = signal<TaskResponse[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  readonly isAssigner = this.authService.isAssigner();

  readonly selectedTask = signal<TaskResponse | null>(null);

  readonly detailsLoading = signal(false);

  readonly detailsError = signal<string | null>(null);
  readonly assignees = signal<UserResponse[]>([]);

  readonly selectedStatus = signal<TaskStatus | ''>('');

  readonly selectedAssignee = signal('');

  readonly assigneesLoading = signal(false);

  readonly assigneesError = signal<string | null>(null);

  ngOnInit(): void {

    this.loadTasks();

    if (this.isAssigner) {
      this.loadAssignees();
    }
  }

  loadTasks(): void {

    if (this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set(null);

    const status = this.isAssigner
      ? this.selectedStatus() || undefined
      : undefined;

    const assigneeId = this.isAssigner
      ? this.selectedAssignee() || undefined
      : undefined;

    this.taskService.getTasks(status, assigneeId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({

        next: tasks => {
          this.tasks.set(tasks);
        },

        error: () => {
          this.error.set(
            'Unable to load tasks. Please try again.'
          );
        }

      });
  }

  loadAssignees(): void {

    if (!this.isAssigner || this.assigneesLoading()) {
      return;
    }

    this.assigneesLoading.set(true);
    this.assigneesError.set(null);

    this.userService.getAssignees()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.assigneesLoading.set(false))
      )
      .subscribe({

        next: assignees => {
          this.assignees.set(assignees);
        },

        error: () => {
          this.assigneesError.set(
            'Unable to load assignees. Please try again.'
          );
        }

      });
  }

  openTaskDetails(id: number): void {

    if (this.detailsLoading()) {
      return;
    }

    this.selectedTask.set(null);
    this.detailsError.set(null);
    this.detailsLoading.set(true);

    this.taskService.getTaskById(id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.detailsLoading.set(false))
      )
      .subscribe({

        next: task => {
          this.selectedTask.set(task);
        },

        error: () => {
          this.detailsError.set(
            'Unable to load task details. Please try again.'
          );
        }

      });
  }

  closeTaskDetails(): void {
    this.selectedTask.set(null);
  }

  onStatusChanged(status: TaskStatus | ''): void {

    if (!this.isAssigner || this.loading()) {
      return;
    }

    this.selectedStatus.set(status);

    this.loadTasks();
  }

  onAssigneeChanged(assigneeId: string): void {

    if (!this.isAssigner || this.loading()) {
      return;
    }

    this.selectedAssignee.set(assigneeId);

    this.loadTasks();
  }

  clearFilters(): void {

    if (!this.isAssigner || this.loading()) {
      return;
    }

    this.selectedStatus.set('');
    this.selectedAssignee.set('');

    this.loadTasks();
  }
}