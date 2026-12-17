import {
  AfterViewInit,
  Component,
  ElementRef,
  input,
  output,
  viewChild
} from '@angular/core';

@Component({
  selector: 'app-confirm-dialog',
  imports: [],
  templateUrl: './confirm-dialog.html',
  styleUrl: './confirm-dialog.css'
})
export class ConfirmDialog implements AfterViewInit {

  readonly title = input.required<string>();

  readonly message = input.required<string>();

  readonly confirmLabel = input('Confirm');

  readonly processingLabel = input('Processing...');

  readonly processing = input(false);

  readonly error = input<string | null>(null);

  readonly confirmed = output<void>();

  readonly closed = output<void>();

  private readonly dialog =
    viewChild.required<ElementRef<HTMLDialogElement>>(
      'confirmDialog'
    );

  ngAfterViewInit(): void {

    this.dialog().nativeElement.showModal();

  }

  confirm(): void {

    if (!this.processing()) {
      this.confirmed.emit();
    }

  }

  close(): void {

    if (!this.processing()) {
      this.dialog().nativeElement.close();
    }

  }

  onCancel(event: Event): void {

    if (this.processing()) {
      event.preventDefault();
    }

  }

  onClosed(): void {

    this.closed.emit();

  }
}