import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { TaskForm } from './task-form';
import { TaskResponse } from '../../models/task-response';

describe('TaskForm', () => {

  let component: TaskForm;
  let fixture: ComponentFixture<TaskForm>;


  const eligibleAssignees = [
    { id: 'user-1', username: 'assignee1', displayName: 'First User' },
    { id: 'user-2', username: 'assignee2', displayName: 'Second User' }
  ];

  const validRequest = {
    title: 'New task',
    description: 'Task description',
    priority: 'HIGH' as const,
    deadline: '2026-12-20',
    assigneeId: 'user-1'
  };

  const existingTask: TaskResponse = {
    ...validRequest,
    id: 1,
    status: 'TODO',
    assigneeDisplayName: 'First User',
    createdById: 'assigner-1',
    createdByDisplayName: 'Test Assigner',
    createdAt: '2026-12-17T10:00:00Z',
    overdue: false
  };

  function mountEdit(task: TaskResponse): void {
    fixture.destroy();
    fixture = TestBed.createComponent(TaskForm);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('assignees', eligibleAssignees);
    fixture.componentRef.setInput('task', task);
    fixture.detectChanges();
  }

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
        value: vi.fn()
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

    await TestBed.configureTestingModule({
      imports: [TaskForm]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskForm);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('assignees', eligibleAssignees);

    fixture.detectChanges();

  });

  it('should create', () => {

    expect(component).toBeTruthy();

  });

  it('should initialize with medium priority', () => {

    expect(component.form.controls.priority.value)
      .toBe('MEDIUM');

  });

  it('should initialize with an invalid empty form', () => {

    expect(component.form.invalid).toBe(true);

  });


  it('should reject a whitespace-only title', () => {
    component.form.patchValue({ ...validRequest, title: '   ' });
    expect(component.form.controls.title.hasError('pattern')).toBe(true);
    expect(component.form.invalid).toBe(true);
  });

  it('should reject titles longer than 255 characters', () => {
    component.form.patchValue({ ...validRequest, title: 'a'.repeat(256) });
    expect(component.form.controls.title.hasError('maxlength')).toBe(true);
    expect(component.form.invalid).toBe(true);
  });

  it('should require a deadline and an assignee', () => {
    component.form.patchValue({ ...validRequest, deadline: '', assigneeId: '' });
    expect(component.form.controls.deadline.hasError('required')).toBe(true);
    expect(component.form.controls.assigneeId.hasError('required')).toBe(true);
    expect(component.form.invalid).toBe(true);
  });

  it('should mark an invalid form as touched without submitting', () => {
    const listener = vi.fn();
    component.submitted.subscribe(listener);
    component.submit();
    expect(component.form.controls.title.touched).toBe(true);
    expect(component.form.controls.deadline.touched).toBe(true);
    expect(component.form.controls.assigneeId.touched).toBe(true);
    expect(listener).not.toHaveBeenCalled();
  });

  it('should submit a valid request with trimmed text', () => {
    const listener = vi.fn();
    component.submitted.subscribe(listener);
    component.form.setValue({
      ...validRequest,
      title: '  New task  ',
      description: '  Task description  '
    });
    expect(component.form.valid).toBe(true);
    component.submit();
    expect(listener).toHaveBeenCalledExactlyOnceWith(validRequest);
  });

  it('should submit null for a blank description', () => {
    const listener = vi.fn();
    component.submitted.subscribe(listener);
    component.form.setValue({ ...validRequest, description: '   ' });
    component.submit();
    expect(listener).toHaveBeenCalledExactlyOnceWith({
      ...validRequest, description: null
    });
  });

  it('should populate the edit form with the existing task', () => {
    mountEdit(existingTask);
    expect(component.form.getRawValue()).toEqual(validRequest);
    expect(component.form.valid).toBe(true);
  });

  it('should require reassignment if the existing assignee is no longer eligible', () => {
    mountEdit({ ...existingTask, assigneeId: 'unavailable-user' });
    expect(component.form.controls.assigneeId.value).toBe('');
    expect(component.form.invalid).toBe(true);
    component.form.controls.assigneeId.setValue('user-2');
    expect(component.form.valid).toBe(true);
  });

  it('should prevent duplicate submission while saving', () => {
    const listener = vi.fn();
    component.submitted.subscribe(listener);
    component.form.setValue(validRequest);
    fixture.componentRef.setInput('saving', true);
    expect(component.form.valid).toBe(true);
    component.submit();
    expect(listener).not.toHaveBeenCalled();
  });

});
