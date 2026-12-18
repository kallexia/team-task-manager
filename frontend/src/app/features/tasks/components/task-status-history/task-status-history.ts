import {
  Component,
  OnChanges,
  OnDestroy,
  inject,
  input,
  signal
} from '@angular/core';

import { DatePipe } from '@angular/common';
import { Subscription } from 'rxjs';

import { TaskStatus } from '../../models/task-status';

import {
  TaskStatusHistoryResponse
} from '../../models/task-status-history-response';

import {
  TaskStatusHistoryService
} from '../../services/task-status-history.service';

@Component({
  selector: 'app-task-status-history',
  imports: [DatePipe],
  templateUrl: './task-status-history.html',
  styleUrl: './task-status-history.css'
})
export class TaskStatusHistory implements OnChanges, OnDestroy {

  private readonly historyService =
    inject(TaskStatusHistoryService);

  readonly taskId = input.required<number>();

  readonly taskStatus = input.required<TaskStatus>();

  readonly history = signal<TaskStatusHistoryResponse[]>([]);

  readonly loading = signal(false);

  readonly error = signal<string | null>(null);

  private historySubscription?: Subscription;

  readonly statusLabels: Record<TaskStatus, string> = {
    TODO: 'To Do',
    IN_PROGRESS: 'In Progress',
    BLOCKED: 'Blocked',
    DONE: 'Done'
  };

  ngOnChanges(): void {

    this.loadHistory();

  }

  loadHistory(): void {

    this.historySubscription?.unsubscribe();

    this.loading.set(true);

    this.error.set(null);

    this.history.set([]);

    this.historySubscription = this.historyService
      .getHistory(this.taskId())
      .subscribe({

        next: history => {

          this.history.set(history);

          this.loading.set(false);

        },

        error: () => {

          this.error.set(
            'Unable to load status history. Please try again.'
          );

          this.loading.set(false);

        }

      });

  }

  ngOnDestroy(): void {

    this.historySubscription?.unsubscribe();

  }
}