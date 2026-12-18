import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  signal
} from '@angular/core';

import { DatePipe } from '@angular/common';

import {
  takeUntilDestroyed
} from '@angular/core/rxjs-interop';

import { finalize } from 'rxjs';

import {
  TaskCommentService
} from '../../services/task-comment.service';

import {
  TaskCommentResponse
} from '../../models/task-comment-response';

import {
  getApiErrorMessage
} from '../../../../core/errors/api-error-handler';

@Component({
  selector: 'app-task-comments',
  imports: [DatePipe],
  templateUrl: './task-comments.html',
  styleUrl: './task-comments.css'
})
export class TaskComments implements OnInit {

  private readonly commentService =
    inject(TaskCommentService);

  private readonly destroyRef = inject(DestroyRef);

  readonly taskId = input.required<number>();

  readonly disabled = input(false);

  readonly comments = signal<TaskCommentResponse[]>([]);

  readonly content = signal('');

  readonly loading = signal(false);

  readonly saving = signal(false);

  readonly loadError = signal<string | null>(null);

  readonly submitError = signal<string | null>(null);

  readonly maxLength = 2000;

  readonly canSubmit = computed(() =>

    !this.disabled() &&
    !this.loading() &&
    !this.saving() &&
    this.loadError() === null &&
    this.content().trim().length > 0 &&
    this.content().length <= this.maxLength

  );

  ngOnInit(): void {

    this.loadComments();

  }

  loadComments(): void {

    if (this.loading() || this.saving()) {
      return;
    }

    this.loading.set(true);
    this.loadError.set(null);

    this.commentService.getComments(this.taskId())
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false))
      )
      .subscribe({

        next: comments => {
          this.comments.set(comments);
        },

        error: error => {

          this.loadError.set(
            getApiErrorMessage(
              error,
              'Unable to load comments. Please try again.'
            )
          );

        }

      });
  }

  submitComment(event: Event): void {

    event.preventDefault();

    if (!this.canSubmit()) {
      return;
    }

    this.saving.set(true);
    this.submitError.set(null);

    const request = {
      content: this.content().trim()
    };

    this.commentService.createComment(
      this.taskId(),
      request
    )
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: comment => {

          this.comments.update(
            current => [...current, comment]
          );

          this.content.set('');

        },

        error: error => {

          this.submitError.set(
            getApiErrorMessage(
              error,
              'Unable to post comment. Please try again.'
            )
          );

        }

      });
  }
}