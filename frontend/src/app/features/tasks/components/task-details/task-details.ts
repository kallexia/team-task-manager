import {
  AfterViewInit,
  Component,
  ElementRef,
  input,
  output,
  viewChild
} from '@angular/core';

import { DatePipe } from '@angular/common';

import { TaskResponse } from '../../models/task-response';

@Component({
  selector: 'app-task-details',
  imports: [DatePipe],
  templateUrl: './task-details.html',
  styleUrl: './task-details.css'
})
export class TaskDetails implements AfterViewInit {

  readonly task = input.required<TaskResponse>();

  readonly closed = output<void>();

  private readonly dialog =
    viewChild.required<ElementRef<HTMLDialogElement>>(
      'detailsDialog'
    );

  ngAfterViewInit(): void {
    this.dialog().nativeElement.showModal();
  }

  close(): void {
    this.dialog().nativeElement.close();
  }

  onClosed(): void {
    this.closed.emit();
  }
}