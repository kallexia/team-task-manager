import {
  Component,
  DestroyRef,
  OnInit,
  computed,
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
import { TaskForm } from '../../components/task-form/task-form';
import { CreateTaskRequest } from '../../models/create-task-request';
import { UpdateTaskRequest } from '../../models/update-task-request';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import {
  UpdateTaskStatusRequest
} from '../../models/update-task-status-request';

import {
  TASK_STATUS_TRANSITIONS
} from '../../models/task-status-transitions';
import {
  getApiErrorMessage
} from '../../../../core/errors/api-error-handler';

@Component({
  selector: 'app-task-list',
  imports: [Header, TaskTable, TaskDetails, TaskFilters, TaskForm, ConfirmDialog],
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
  readonly searchDraft = signal('');
  readonly searchTerm = signal('');
  readonly assigneesLoading = signal(false);
  readonly assigneesError = signal<string | null>(null);
  readonly formOpen = signal(false);
  readonly saving = signal(false);
  readonly formError = signal<string | null>(null);
  readonly editingTask = signal<TaskResponse | null>(null);
  readonly taskToDelete = signal<TaskResponse | null>(null);
  readonly deleting = signal(false);
  readonly deleteError = signal<string | null>(null);
  readonly updatingStatus = signal(false);
  readonly statusError = signal<string | null>(null);
  readonly isAssignee = this.authService.isAssignee();

  readonly mutationInProgress = computed(() =>
    this.saving() ||
    this.deleting() ||
    this.updatingStatus()
  );

  readonly dialogOpen = computed(() =>
    this.formOpen() ||
    this.selectedTask() !== null ||
    this.taskToDelete() !== null ||
    this.detailsLoading()
  );

  readonly actionsBlocked = computed(() =>
    this.loading() ||
    this.mutationInProgress() ||
    this.dialogOpen()
  );

  readonly assigneesUnavailable = computed(() =>
    this.assigneesLoading() ||
    this.assigneesError() !== null ||
    this.assignees().length === 0
  );

  readonly canManageTasks = computed(() =>
    this.isAssigner &&
    !this.actionsBlocked()
  );

  readonly canCreateOrEdit = computed(() =>
    this.canManageTasks() &&
    !this.assigneesUnavailable()
  );

  readonly canUpdateStatus = computed(() =>
    (this.isAssigner || this.isAssignee) &&
    this.selectedTask() !== null
  );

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

    this.taskService.getTasks(
      status,
      assigneeId,
      this.searchTerm() || undefined
    )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({

        next: tasks => {
          this.tasks.set(tasks);
        },

        error: error => {
          this.error.set(
            getApiErrorMessage(
              error,
              'Unable to load tasks. Please try again.'
            )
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

        error: error => {
          this.assigneesError.set(
            getApiErrorMessage(
              error,
              'Unable to load assignees. Please try again.'
            )
          );
        }

      });
  }

  openTaskDetails(id: number): void {

    if (this.actionsBlocked()) {
      return;
    }

    this.selectedTask.set(null);
    this.detailsError.set(null);
    this.statusError.set(null);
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

        error: error => {
          this.detailsError.set(
            getApiErrorMessage(
              error,
              'Unable to load task details. Please try again.'
            )
          );
        }

      });
  }

  closeTaskDetails(): void {

    if (this.updatingStatus()) {
      return;
    }

    this.selectedTask.set(null);
    this.statusError.set(null);

  }

  onSearchSubmitted(event: Event): void {

    event.preventDefault();

    if (this.actionsBlocked()) {
      return;
    }

    const search = this.searchDraft().trim();

    this.searchDraft.set(search);
    this.searchTerm.set(search);

    this.loadTasks();
  }

  clearSearch(): void {

    if (this.actionsBlocked()) {
      return;
    }

    this.searchDraft.set('');
    this.searchTerm.set('');

    this.loadTasks();
  }

  onStatusChanged(status: TaskStatus | ''): void {

    if (!this.isAssigner || this.actionsBlocked()) {
      return;
    }

    this.selectedStatus.set(status);

    this.loadTasks();
  }

  onAssigneeChanged(assigneeId: string): void {

    if (!this.isAssigner || this.actionsBlocked()) {
      return;
    }

    this.selectedAssignee.set(assigneeId);

    this.loadTasks();
  }

  clearFilters(): void {

    if (!this.isAssigner || this.actionsBlocked()) {
      return;
    }

    this.selectedStatus.set('');

    this.selectedAssignee.set('');

    this.loadTasks();
  }

  openCreateForm(): void {

    if (!this.canCreateOrEdit()) {
      return;
    }

    this.editingTask.set(null);

    this.formError.set(null);

    this.formOpen.set(true);
  }

  closeTaskForm(): void {

    if (this.saving()) {
      return;
    }

    this.formOpen.set(false);

    this.editingTask.set(null);

    this.formError.set(null);
  }

  createTask(request: CreateTaskRequest): void {

    if (
      this.editingTask() !== null ||
      !this.isAssigner ||
      !this.formOpen() ||
      this.mutationInProgress() ||
      this.loading()
    ) {
      return;
    }

    this.saving.set(true);

    this.formError.set(null);

    this.taskService.createTask(request)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: () => {

          this.formOpen.set(false);

          this.loadTasks();

        },

        error: error => {
          this.formError.set(
            getApiErrorMessage(
              error,
              'Unable to create task. Please try again.'
            )
          );
        }

      });
  }

  openEditForm(task: TaskResponse): void {

    if (!this.canCreateOrEdit()) {
      return;
    }

    this.editingTask.set(task);

    this.formError.set(null);

    this.formOpen.set(true);
  }

  submitTaskForm(request: CreateTaskRequest): void {

    const task = this.editingTask();

    if (task) {

      this.updateTask(task.id, request);

    } else {

      this.createTask(request);

    }
  }

  updateTask(
    taskId: number,
    request: UpdateTaskRequest
  ): void {

    if (
      !this.isAssigner ||
      !this.formOpen() ||
      this.editingTask()?.id !== taskId ||
      this.mutationInProgress() ||
      this.loading()
    ) {
      return;
    }

    this.saving.set(true);

    this.formError.set(null);

    this.taskService.updateTask(taskId, request)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: () => {

          this.formOpen.set(false);

          this.editingTask.set(null);

          this.loadTasks();

        },

        error: error => {
          this.formError.set(
            getApiErrorMessage(
              error,
              'Unable to update task. Please try again.'
            )
          );
        }

      });
  }  

  openDeleteConfirmation(task: TaskResponse): void {

    if (!this.canManageTasks()) {
      return;
    }

    this.deleteError.set(null);

    this.taskToDelete.set(task);
  }

  closeDeleteConfirmation(): void {

    if (this.deleting()) {
      return;
    }

    this.taskToDelete.set(null);

    this.deleteError.set(null);
  }

  confirmDelete(): void {

    const task = this.taskToDelete();

    if (
      !this.isAssigner ||
      !task ||
      this.mutationInProgress() ||
      this.loading()
    ) {
      return;
    }

    this.deleting.set(true);

    this.deleteError.set(null);

    this.taskService.deleteTask(task.id)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.deleting.set(false))
      )
      .subscribe({

        next: () => {

          this.taskToDelete.set(null);

          this.loadTasks();

        },

        error: error => {
          this.deleteError.set(
            getApiErrorMessage(
              error,
              'Unable to delete task. Please try again.'
            )
          );
        }

      });
  }

  updateTaskStatus(nextStatus: TaskStatus): void {

    const task = this.selectedTask();

    if (
      !this.canUpdateStatus() ||
      !task ||
      this.mutationInProgress() ||
      this.loading() ||
      !TASK_STATUS_TRANSITIONS[task.status].includes(nextStatus)
    ) {
      return;
    }

    const request: UpdateTaskStatusRequest = {
      status: nextStatus
    };

    this.updatingStatus.set(true);
    this.statusError.set(null);

    this.taskService.updateTaskStatus(task.id, request)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.updatingStatus.set(false))
      )
      .subscribe({

        next: updatedTask => {

          this.selectedTask.set(updatedTask);

          this.loadTasks();

        },

        error: error => {
          this.statusError.set(
            getApiErrorMessage(
              error,
              'Unable to update task status. Please try again.'
            )
          );
        }

      });
  }
}