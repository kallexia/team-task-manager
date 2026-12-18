import {
  AfterViewInit,
  Component,
  ElementRef,
  input,
  output,
  viewChild,
  computed
} from '@angular/core';

import { DatePipe } from '@angular/common';

import { TaskResponse } from '../../models/task-response';
import { TaskStatus } from '../../models/task-status';

import {
  TASK_STATUS_TRANSITIONS
} from '../../models/task-status-transitions';

import {
  TaskComments
} from '../task-comments/task-comments';

import { TaskStatusHistory } from '../task-status-history/task-status-history';

@Component({
  selector: 'app-task-details',
  imports: [DatePipe, TaskComments, TaskStatusHistory],
  templateUrl: './task-details.html',
  styleUrl: './task-details.css'
})
export class TaskDetails implements AfterViewInit {

  readonly task = input.required<TaskResponse>();
  readonly canUpdateStatus = input(false);
  readonly updatingStatus = input(false);
  readonly statusActionsDisabled = input(false);
  readonly statusError = input<string | null>(null);
  readonly statusChanged = output<TaskStatus>();
  readonly closed = output<void>();

  readonly availableStatuses = computed(() =>
    TASK_STATUS_TRANSITIONS[this.task().status]
  );

  private readonly dialog =
    viewChild.required<ElementRef<HTMLDialogElement>>(
      'detailsDialog'
    );

    private readonly commentsComponent =
      viewChild(TaskComments);

    readonly commentsSaving = computed(() =>
      this.commentsComponent()?.saving() ?? false
    );

  ngAfterViewInit(): void {
    this.dialog().nativeElement.showModal();
  }

  changeStatus(nextStatus: TaskStatus): void {

    if (
      !this.canUpdateStatus() ||
      this.updatingStatus() ||
      this.commentsSaving() ||
      this.statusActionsDisabled() ||
      !this.availableStatuses().includes(nextStatus)
    ) {
      return;
    }

    this.statusChanged.emit(nextStatus);
  }

  close(): void {

    if (!this.updatingStatus() && !this.commentsSaving()) {

      this.dialog().nativeElement.close();

    }
  }

  onCancel(event: Event): void {

    if (this.updatingStatus() || this.commentsSaving()) {

      event.preventDefault();

    }
  }

  onClosed(): void {
    this.closed.emit();
  }
}