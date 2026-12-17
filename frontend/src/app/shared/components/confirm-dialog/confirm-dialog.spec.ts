import {
  ComponentFixture,
  TestBed
} from '@angular/core/testing';

import { vi } from 'vitest';

import { ConfirmDialog } from './confirm-dialog';

describe('ConfirmDialog', () => {

  let component: ConfirmDialog;
  let fixture: ComponentFixture<ConfirmDialog>;

  const showModalMock = vi.fn();

  let originalShowModal: PropertyDescriptor | undefined;

  beforeAll(() => {

    originalShowModal = Object.getOwnPropertyDescriptor(
      HTMLDialogElement.prototype,
      'showModal'
    );

    Object.defineProperty(
      HTMLDialogElement.prototype,
      'showModal',
      {
        configurable: true,
        writable: true,
        value: showModalMock
      }
    );

  });

  afterAll(() => {

    if (originalShowModal) {

      Object.defineProperty(
        HTMLDialogElement.prototype,
        'showModal',
        originalShowModal
      );

    } else {

      Reflect.deleteProperty(
        HTMLDialogElement.prototype,
        'showModal'
      );

    }

  });

  beforeEach(async () => {

    showModalMock.mockClear();

    await TestBed.configureTestingModule({
      imports: [ConfirmDialog]
    }).compileComponents();

    fixture = TestBed.createComponent(ConfirmDialog);

    component = fixture.componentInstance;

    fixture.componentRef.setInput(
      'title',
      'Delete Task'
    );

    fixture.componentRef.setInput(
      'message',
      'Are you sure?'
    );

    fixture.detectChanges();

  });

  it('should create', () => {

    expect(component).toBeTruthy();

  });

  it('should open the native dialog', () => {

    expect(showModalMock).toHaveBeenCalledTimes(1);

  });

  it('should emit the confirmation event', () => {

    const confirmedSpy = vi.spyOn(
      component.confirmed,
      'emit'
    );

    component.confirm();

    expect(confirmedSpy).toHaveBeenCalledTimes(1);

  });

  it('should prevent confirmation while processing', () => {

    fixture.componentRef.setInput(
      'processing',
      true
    );

    fixture.detectChanges();

    const confirmedSpy = vi.spyOn(
      component.confirmed,
      'emit'
    );

    component.confirm();

    expect(confirmedSpy).not.toHaveBeenCalled();

  });


  it('should close the native dialog when idle', () => {
    const dialog = fixture.nativeElement.querySelector('dialog');
    const closeMock = vi.fn();
    Object.defineProperty(dialog, 'close', { configurable: true, value: closeMock });
    component.close();
    expect(closeMock).toHaveBeenCalledTimes(1);
  });

  it('should prevent closing the dialog while processing', () => {
    const dialog = fixture.nativeElement.querySelector('dialog');
    const closeMock = vi.fn();
    Object.defineProperty(dialog, 'close', { configurable: true, value: closeMock });
    fixture.componentRef.setInput('processing', true);
    component.close();
    expect(closeMock).not.toHaveBeenCalled();
  });

  it('should prevent native cancellation while processing', () => {
    fixture.componentRef.setInput('processing', true);
    const event = new Event('cancel', { cancelable: true });
    component.onCancel(event);
    expect(event.defaultPrevented).toBe(true);
  });

  it('should allow native cancellation while idle', () => {
    const event = new Event('cancel', { cancelable: true });
    component.onCancel(event);
    expect(event.defaultPrevented).toBe(false);
  });

  it('should emit the closed event when the dialog closes', () => {
    const listener = vi.fn();
    component.closed.subscribe(listener);
    component.onClosed();
    expect(listener).toHaveBeenCalledTimes(1);
  });

});
