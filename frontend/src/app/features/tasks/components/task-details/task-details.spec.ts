import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterAll, beforeAll, vi } from 'vitest';

import { TaskDetails } from './task-details';
import { TaskResponse } from '../../models/task-response';

describe('TaskDetails', () => {

  let component: TaskDetails;
  let fixture: ComponentFixture<TaskDetails>;

  const mockTask: TaskResponse = {
    id: 1,
    title: 'Test Task',
    description: 'Detailed task description',
    status: 'TODO',
    priority: 'MEDIUM',
    deadline: '2026-12-20',
    assigneeId: 'assignee-001',
    assigneeDisplayName: 'Test Assignee',
    createdById: 'assigner-001',
    createdByDisplayName: 'Test Assigner',
    createdAt: '2026-12-17T10:00:00Z',
    overdue: false
  };

  const showModalMock = vi.fn();
  const closeMock = vi.fn();

  let originalShowModal: PropertyDescriptor | undefined;
  let originalClose: PropertyDescriptor | undefined;

  beforeAll(() => {
    originalShowModal = Object.getOwnPropertyDescriptor(
      HTMLDialogElement.prototype, 'showModal'
    );
    originalClose = Object.getOwnPropertyDescriptor(
      HTMLDialogElement.prototype, 'close'
    );

    Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true,
      writable: true,
      value: showModalMock
    });
    Object.defineProperty(HTMLDialogElement.prototype, 'close', {
      configurable: true,
      writable: true,
      value: closeMock
    });
  });

  afterAll(() => {
    if (originalShowModal) {
      Object.defineProperty(HTMLDialogElement.prototype, 'showModal', originalShowModal);
    } else {
      Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal');
    }

    if (originalClose) {
      Object.defineProperty(HTMLDialogElement.prototype, 'close', originalClose);
    } else {
      Reflect.deleteProperty(HTMLDialogElement.prototype, 'close');
    }
  });

  beforeEach(async () => {
    showModalMock.mockClear();
    closeMock.mockClear();

    await TestBed.configureTestingModule({
      imports: [TaskDetails]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskDetails);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('task', mockTask);

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should render task details', () => {

    const content = fixture.nativeElement.textContent;

    expect(content).toContain('Test Task');
    expect(content).toContain('Detailed task description');
    expect(content).toContain('Test Assignee');
    expect(content).toContain('Test Assigner');

  });

  it('should display fallback text when description is missing', () => {

    fixture.componentRef.setInput('task', {
      ...mockTask,
      description: null
    });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('No description provided.');

  });

  it('should display overdue information', () => {

    fixture.componentRef.setInput('task', {
      ...mockTask,
      overdue: true
    });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('Overdue');

  });

  it('should emit closed event when the dialog closes', () => {

    const listener = vi.fn();

    component.closed.subscribe(listener);

    component.onClosed();

    expect(listener).toHaveBeenCalledTimes(1);

  });

  it('should open the dialog after view initialization', () => {
    expect(showModalMock).toHaveBeenCalledTimes(1);
  });

  it('should close the dialog when close is called', () => {
    component.close();
    expect(closeMock).toHaveBeenCalledTimes(1);
  });

});