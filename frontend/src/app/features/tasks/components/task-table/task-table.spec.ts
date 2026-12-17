import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { TaskTable } from './task-table';
import { TaskResponse } from '../../models/task-response';

describe('TaskTable', () => {

  let component: TaskTable;
  let fixture: ComponentFixture<TaskTable>;

  const mockTask: TaskResponse = {
    id: 1,
    title: 'Test Task',
    description: 'Test description',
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

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [TaskTable]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskTable);
    component = fixture.componentInstance;

    fixture.componentRef.setInput('tasks', []);

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display an empty state when no tasks exist', () => {

    expect(fixture.nativeElement.textContent)
      .toContain('No tasks found.');

  });

  it('should render task information', () => {

    fixture.componentRef.setInput('tasks', [mockTask]);
    fixture.detectChanges();

    const content = fixture.nativeElement.textContent;

    expect(content).toContain('Test Task');
    expect(content).toContain('To Do');
    expect(content).toContain('Medium');
    expect(content).toContain('Test Assignee');
    expect(content).toContain('Test Assigner');

  });

  it('should preserve the order provided by the backend', () => {

    const newerTask: TaskResponse = {
      ...mockTask,
      id: 2,
      title: 'Newer Task',
      createdAt: '2026-12-17T12:00:00Z'
    };

    fixture.componentRef.setInput(
      'tasks',
      [newerTask, mockTask]
    );

    fixture.detectChanges();

    const rows = fixture.nativeElement
      .querySelectorAll('tbody tr');

    expect(rows.length).toBe(2);

    expect(rows[0].textContent)
      .toContain('Newer Task');

    expect(rows[1].textContent)
      .toContain('Test Task');

  });

  it('should display the correct status indicator', () => {

    fixture.componentRef.setInput('tasks', [
      {
        ...mockTask,
        status: 'IN_PROGRESS'
      }
    ]);

    fixture.detectChanges();

    const indicator = fixture.nativeElement
      .querySelector('.status-in_progress');

    expect(indicator).not.toBeNull();
    expect(indicator.textContent).toContain('In Progress');

  });

  it('should display the correct priority indicator', () => {

    fixture.componentRef.setInput('tasks', [
      {
        ...mockTask,
        priority: 'HIGH'
      }
    ]);

    fixture.detectChanges();

    const indicator = fixture.nativeElement
      .querySelector('.priority-high');

    expect(indicator).not.toBeNull();
    expect(indicator.textContent).toContain('High');

  });

  it('should display an overdue indicator for overdue tasks', () => {

    fixture.componentRef.setInput('tasks', [
      {
        ...mockTask,
        overdue: true
      }
    ]);

    fixture.detectChanges();

    const indicator = fixture.nativeElement
      .querySelector('.overdue-label');

    expect(indicator).not.toBeNull();
    expect(indicator.textContent).toContain('Overdue');

    expect(
      fixture.nativeElement.querySelector(
        '.deadline-container.overdue'
      )
    ).not.toBeNull();

  });

  it('should not display an overdue indicator for non-overdue tasks', () => {

    fixture.componentRef.setInput('tasks', [
      {
        ...mockTask,
        overdue: false
      }
    ]);

    fixture.detectChanges();

    expect(
      fixture.nativeElement.querySelector('.overdue-label')
    ).toBeNull();

  });

  it('should emit the task ID when View is clicked', () => {

    fixture.componentRef.setInput('tasks', [mockTask]);

    fixture.detectChanges();

    const listener = vi.fn();

    component.viewTask.subscribe(listener);

    const button = fixture.nativeElement
      .querySelector('.action-button');

    button.click();

    expect(listener).toHaveBeenCalledWith(mockTask.id);

  });


  function showAssignerTasks(): void {
    fixture.componentRef.setInput('tasks', [mockTask]);
    fixture.componentRef.setInput('isAssigner', true);
    fixture.detectChanges();
  }

  it('should hide edit and delete actions from an assignee', () => {
    fixture.componentRef.setInput('tasks', [mockTask]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.action-button')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.edit-button')).toBeNull();
    expect(fixture.nativeElement.querySelector('.delete-button')).toBeNull();
  });

  it('should show edit and delete actions to an assigner', () => {
    showAssignerTasks();
    expect(fixture.nativeElement.querySelector('.edit-button')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.delete-button')).not.toBeNull();
  });

  it('should emit the selected task when Edit is clicked', () => {
    showAssignerTasks();
    const listener = vi.fn();
    component.editTask.subscribe(listener);
    fixture.nativeElement.querySelector('.edit-button').click();
    expect(listener).toHaveBeenCalledExactlyOnceWith(mockTask);
  });

  it('should emit the selected task when Delete is clicked', () => {
    showAssignerTasks();
    const listener = vi.fn();
    component.deleteTask.subscribe(listener);
    fixture.nativeElement.querySelector('.delete-button').click();
    expect(listener).toHaveBeenCalledExactlyOnceWith(mockTask);
  });

  it('should disable Edit when editing is blocked', () => {
    showAssignerTasks();
    fixture.componentRef.setInput('actionsDisabled', true);
    fixture.detectChanges();
    const listener = vi.fn();
    component.editTask.subscribe(listener);
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('.edit-button');
    expect(button.disabled).toBe(true);
    button.click();
    expect(listener).not.toHaveBeenCalled();
  });

  it('should disable Delete when deletion is blocked', () => {
    showAssignerTasks();
    fixture.componentRef.setInput('deleteDisabled', true);
    fixture.detectChanges();
    const listener = vi.fn();
    component.deleteTask.subscribe(listener);
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('.delete-button');
    expect(button.disabled).toBe(true);
    button.click();
    expect(listener).not.toHaveBeenCalled();
  });

  it('should disable View when viewing is blocked', () => {
    showAssignerTasks();
    fixture.componentRef.setInput('viewDisabled', true);
    fixture.detectChanges();
    const listener = vi.fn();
    component.viewTask.subscribe(listener);
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('.action-button');
    expect(button.disabled).toBe(true);
    button.click();
    expect(listener).not.toHaveBeenCalled();
  });

});
