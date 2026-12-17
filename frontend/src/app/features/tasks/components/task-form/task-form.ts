import {
  AfterViewInit,
  Component,
  ElementRef,
  OnInit,
  inject,
  input,
  output,
  viewChild
} from '@angular/core';

import {
  FormBuilder,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';

import { TaskResponse } from '../../models/task-response';
import { TaskPriority } from '../../models/task-priority';
import { UserResponse } from '../../models/user-response';
import { CreateTaskRequest } from '../../models/create-task-request';

@Component({
  selector: 'app-task-form',
  imports: [ReactiveFormsModule],
  templateUrl: './task-form.html',
  styleUrl: './task-form.css'
})
export class TaskForm implements OnInit, AfterViewInit {

  private readonly fb = inject(FormBuilder);

  readonly task = input<TaskResponse | null>(null);

  readonly assignees = input.required<UserResponse[]>();

  readonly saving = input(false);

  readonly serverError = input<string | null>(null);

  readonly submitted = output<CreateTaskRequest>();

  readonly closed = output<void>();

  private readonly dialog =
    viewChild.required<ElementRef<HTMLDialogElement>>(
      'formDialog'
    );

  readonly form = this.fb.nonNullable.group({

    title: [
      '',
      [
        Validators.required,
        Validators.maxLength(255),
        Validators.pattern(/\S/)
      ]
    ],

    description: [''],

    priority: this.fb.nonNullable.control<TaskPriority>(
      'MEDIUM',
      Validators.required
    ),

    deadline: ['', Validators.required],

    assigneeId: ['', Validators.required]

  });

  ngOnInit(): void {

    const task = this.task();

    if (task) {

      this.form.patchValue({
        title: task.title,
        description: task.description ?? '',
        priority: task.priority,
        deadline: task.deadline,
        assigneeId: this.assignees().some(
          assignee => assignee.id === task.assigneeId
        ) ? task.assigneeId : ''
      });

    }
  }

  ngAfterViewInit(): void {

    this.dialog().nativeElement.showModal();

  }

  submit(): void {

    if (this.saving()) {
      return;
    }

    if (this.form.invalid) {

      this.form.markAllAsTouched();

      return;
    }

    const value = this.form.getRawValue();

    this.submitted.emit({

      title: value.title.trim(),

      description: value.description.trim() || null,

      priority: value.priority,

      deadline: value.deadline,

      assigneeId: value.assigneeId

    });
  }

  close(): void {

    if (!this.saving()) {
      this.dialog().nativeElement.close();
    }

  }

  onCancel(event: Event): void {

    if (this.saving()) {
      event.preventDefault();
    }

  }

  onClosed(): void {

    this.closed.emit();

  }
}