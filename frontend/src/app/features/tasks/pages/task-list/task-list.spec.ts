import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';

import { TaskList } from './task-list';
import { AuthService } from '../../../../core/auth/auth.service';
import { TaskService } from '../../services/task.service';
import { UserService } from '../../services/user.service';
import { TaskResponse } from '../../models/task-response';

describe('TaskList', () => {

  let component: TaskList;
  let fixture: ComponentFixture<TaskList>;

  const taskServiceMock = {
    getTasks: vi.fn(),
    getTaskById: vi.fn(),
    createTask: vi.fn(),
    updateTask: vi.fn(),
    deleteTask: vi.fn()
  };

  const mockUserService = {
    getAssignees: vi.fn()
  };

  const authServiceMock = {
    getDisplayName: () => 'Test User',
    isAssigner: vi.fn(),
    isAssignee: vi.fn(),
    logout: async () => {}
  };

  const assignees = [
    { id: 'user-1', username: 'assignee1', displayName: 'First User' },
    { id: 'user-2', username: 'assignee2', displayName: 'Second User' }
  ];

  const request = {
    title: 'Test Task',
    description: 'Test description',
    priority: 'MEDIUM' as const,
    deadline: '2026-12-20',
    assigneeId: 'user-1'
  };

  const mockTask: TaskResponse = {
    ...request,
    id: 1,
    status: 'TODO',
    assigneeDisplayName: 'First User',
    createdById: 'assigner-1',
    createdByDisplayName: 'Test Assigner',
    createdAt: '2026-12-17T10:00:00Z',
    overdue: false
  };

  beforeEach(async () => {

    vi.resetAllMocks();
    authServiceMock.isAssigner.mockReturnValue(true);
    authServiceMock.isAssignee.mockReturnValue(false);

    taskServiceMock.getTasks.mockReturnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [TaskList],
      providers: [
        {
          provide: AuthService,

          useValue: authServiceMock
        },
        {
          provide: TaskService,
          useValue: taskServiceMock
        },
        {
          provide: UserService,
          useValue: mockUserService
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskList);
    component = fixture.componentInstance;

    mockUserService.getAssignees.mockReset();

    mockUserService.getAssignees.mockReturnValue(of(assignees));

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should load tasks on initialization', () => {
    expect(taskServiceMock.getTasks)
      .toHaveBeenCalledTimes(1);
  });

  it('should initialize with an empty task list', () => {
    expect(component.tasks()).toEqual([]);
  });

  it('should complete loading successfully', () => {
    expect(component.loading()).toBe(false);
    expect(component.error()).toBeNull();
  });
  it('should load assignees for assigner', () => {

    expect(mockUserService.getAssignees)
      .toHaveBeenCalledTimes(1);

  });

  it('should request tasks with selected status', () => {

    component.onStatusChanged('TODO');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith('TODO', undefined);

  });

  it('should request tasks with selected assignee', () => {

    component.onAssigneeChanged('user-1');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(undefined, 'user-1');

  });

  it('should request tasks with combined filters', () => {

    component.onStatusChanged('TODO');

    component.onAssigneeChanged('user-1');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith('TODO', 'user-1');

  });

  it('should clear filters and reload tasks', () => {

    component.onStatusChanged('TODO');

    component.onAssigneeChanged('user-1');

    component.clearFilters();

    expect(component.selectedStatus()).toBe('');

    expect(component.selectedAssignee()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(undefined, undefined);

  });

  it('should display loading state while retrieving tasks', () => {

    const response$ = new Subject<TaskResponse[]>();

    taskServiceMock.getTasks.mockReturnValue(response$);

    component.loadTasks();

    fixture.detectChanges();

    expect(component.loading()).toBe(true);

    expect(fixture.nativeElement.textContent)
      .toContain('Loading tasks...');

    response$.next([]);
    response$.complete();

    fixture.detectChanges();

    expect(component.loading()).toBe(false);

  });

  it('should display an error when task retrieval fails', () => {

    taskServiceMock.getTasks.mockReturnValue(
      throwError(() => new Error('Request failed'))
    );

    component.loadTasks();

    fixture.detectChanges();

    expect(component.loading()).toBe(false);

    expect(component.error()).toBe(
      'Unable to load tasks. Please try again.'
    );

    expect(
      fixture.nativeElement.querySelector('.error-state')
    ).not.toBeNull();

  });

  it('should reload tasks successfully after retry', () => {

    taskServiceMock.getTasks.mockReturnValue(
      throwError(() => new Error('Request failed'))
    );

    component.loadTasks();

    fixture.detectChanges();

    taskServiceMock.getTasks.mockReturnValue(of([]));

    const retryButton = fixture.nativeElement
      .querySelector('.error-state .retry-button');

    retryButton.click();

    fixture.detectChanges();

    expect(component.error()).toBeNull();

    expect(component.loading()).toBe(false);

    expect(component.tasks()).toEqual([]);

    expect(
      fixture.nativeElement.querySelector('.error-state')
    ).toBeNull();

  });

  it('should display empty state when no tasks exist', () => {

    expect(fixture.nativeElement.textContent)
      .toContain('No tasks found');

    expect(fixture.nativeElement.textContent)
      .toContain(
        'There are no tasks available at the moment.'
      );

  });

  it('should display filtered empty state', () => {

    component.onStatusChanged('TODO');

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain(
        'There are no tasks matching your current filters.'
      );

    const clearButton = fixture.nativeElement
      .querySelector('.empty-state .retry-button');

    expect(clearButton).not.toBeNull();

    clearButton.click();

    fixture.detectChanges();

    expect(component.selectedStatus()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(undefined, undefined);

  });


  it('should open a new task form for an assigner', () => {
    component.openCreateForm();
    expect(component.formOpen()).toBe(true);
    expect(component.editingTask()).toBeNull();
    expect(component.formError()).toBeNull();
  });

  it('should block create and edit when no eligible assignees are available', () => {
    component.assignees.set([]);
    component.openCreateForm();
    component.openEditForm(mockTask);
    expect(component.canCreateOrEdit()).toBe(false);
    expect(component.formOpen()).toBe(false);
    expect(component.editingTask()).toBeNull();
  });

  it('should create a task and reload the current filtered list', () => {
    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');
    component.openCreateForm();
    taskServiceMock.createTask.mockReturnValue(of(mockTask));
    taskServiceMock.getTasks.mockReturnValue(of([mockTask]));
    const before = taskServiceMock.getTasks.mock.calls.length;
    component.submitTaskForm(request);
    expect(taskServiceMock.createTask).toHaveBeenCalledExactlyOnceWith(request);
    expect(taskServiceMock.updateTask).not.toHaveBeenCalled();
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(before + 1);
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', 'user-1');
    expect(component.tasks()).toEqual([mockTask]);
    expect(component.formOpen()).toBe(false);
    expect(component.saving()).toBe(false);
  });

  it('should keep the create form open when the request fails', () => {
    component.openCreateForm();
    taskServiceMock.createTask.mockReturnValue(throwError(() => new Error('Failed')));
    component.submitTaskForm(request);
    expect(component.formOpen()).toBe(true);
    expect(component.saving()).toBe(false);
    expect(component.formError()).toBe('Unable to create task. Please try again.');
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(1);
  });

  it('should prevent duplicate creation and closing while saving', () => {
    const response$ = new Subject<TaskResponse>();
    taskServiceMock.createTask.mockReturnValue(response$);
    component.openCreateForm();
    component.submitTaskForm(request);
    expect(component.saving()).toBe(true);
    component.submitTaskForm(request);
    component.closeTaskForm();
    expect(taskServiceMock.createTask).toHaveBeenCalledTimes(1);
    expect(component.formOpen()).toBe(true);
    response$.next(mockTask);
    response$.complete();
    expect(component.saving()).toBe(false);
    expect(component.formOpen()).toBe(false);
  });

  it('should open the edit form for the selected task', () => {
    component.openEditForm(mockTask);
    expect(component.editingTask()).toEqual(mockTask);
    expect(component.formOpen()).toBe(true);
    expect(component.formError()).toBeNull();
  });

  it('should update the selected task and refresh active filters', () => {
    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');
    component.openEditForm(mockTask);
    const changed = { ...request, title: 'Updated', assigneeId: 'user-2' };
    taskServiceMock.updateTask.mockReturnValue(of({ ...mockTask, ...changed }));
    taskServiceMock.getTasks.mockReturnValue(of([]));
    const before = taskServiceMock.getTasks.mock.calls.length;
    component.submitTaskForm(changed);
    expect(taskServiceMock.updateTask).toHaveBeenCalledExactlyOnceWith(mockTask.id, changed);
    expect(taskServiceMock.createTask).not.toHaveBeenCalled();
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(before + 1);
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', 'user-1');
    expect(component.tasks()).toEqual([]);
    expect(component.editingTask()).toBeNull();
    expect(component.formOpen()).toBe(false);
    expect(component.saving()).toBe(false);
  });

  it('should retain the edit form and selected task on update failure', () => {
    component.openEditForm(mockTask);
    taskServiceMock.updateTask.mockReturnValue(throwError(() => new Error('Failed')));
    component.submitTaskForm(request);
    expect(component.formError()).toBe('Unable to update task. Please try again.');
    expect(component.editingTask()).toEqual(mockTask);
    expect(component.formOpen()).toBe(true);
    expect(component.saving()).toBe(false);
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(1);
  });

  it('should reject updates without the matching edit form', () => {
    component.updateTask(mockTask.id, request);
    component.openEditForm(mockTask);
    component.updateTask(mockTask.id + 1, request);
    expect(taskServiceMock.updateTask).not.toHaveBeenCalled();
  });

  it('should reject creation while editing an existing task', () => {
    component.openEditForm(mockTask);
    component.createTask(request);
    expect(taskServiceMock.createTask).not.toHaveBeenCalled();
  });

  it('should prevent duplicate updates and closing while saving', () => {
    const response$ = new Subject<TaskResponse>();
    taskServiceMock.updateTask.mockReturnValue(response$);
    component.openEditForm(mockTask);
    component.submitTaskForm(request);
    expect(component.saving()).toBe(true);
    component.submitTaskForm(request);
    component.closeTaskForm();
    expect(taskServiceMock.updateTask).toHaveBeenCalledTimes(1);
    expect(component.formOpen()).toBe(true);
    response$.next(mockTask);
    response$.complete();
    expect(component.saving()).toBe(false);
    expect(component.editingTask()).toBeNull();
    expect(component.formOpen()).toBe(false);
  });

  it('should allow delete confirmation even without eligible assignees', () => {
    component.assignees.set([]);
    component.openDeleteConfirmation(mockTask);
    expect(component.taskToDelete()).toEqual(mockTask);
    expect(component.deleteError()).toBeNull();
    expect(taskServiceMock.deleteTask).not.toHaveBeenCalled();
  });

  it('should cancel deletion without calling the API', () => {
    component.openDeleteConfirmation(mockTask);
    component.closeDeleteConfirmation();
    expect(component.taskToDelete()).toBeNull();
    expect(taskServiceMock.deleteTask).not.toHaveBeenCalled();
  });

  it('should delete the confirmed task and reload active filters', () => {
    component.onStatusChanged('TODO');
    component.openDeleteConfirmation(mockTask);
    taskServiceMock.deleteTask.mockReturnValue(of(undefined));
    const before = taskServiceMock.getTasks.mock.calls.length;
    component.confirmDelete();
    expect(taskServiceMock.deleteTask).toHaveBeenCalledExactlyOnceWith(mockTask.id);
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(before + 1);
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', undefined);
    expect(component.taskToDelete()).toBeNull();
    expect(component.deleting()).toBe(false);
  });

  it('should keep the confirmation open after a delete failure', () => {
    component.openDeleteConfirmation(mockTask);
    taskServiceMock.deleteTask.mockReturnValue(throwError(() => new Error('Failed')));
    component.confirmDelete();
    expect(component.taskToDelete()).toEqual(mockTask);
    expect(component.deleteError()).toBe('Unable to delete task. Please try again.');
    expect(component.deleting()).toBe(false);
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(1);
  });

  it('should prevent duplicate deletion and closing while deleting', () => {
    const response$ = new Subject<void>();
    taskServiceMock.deleteTask.mockReturnValue(response$);
    component.openDeleteConfirmation(mockTask);
    component.confirmDelete();
    expect(component.deleting()).toBe(true);
    component.confirmDelete();
    component.closeDeleteConfirmation();
    expect(taskServiceMock.deleteTask).toHaveBeenCalledTimes(1);
    expect(component.taskToDelete()).toEqual(mockTask);
    response$.next(undefined);
    response$.complete();
    expect(component.deleting()).toBe(false);
    expect(component.taskToDelete()).toBeNull();
  });

  it('should reject deletion without a confirmed task', () => {
    component.confirmDelete();
    expect(taskServiceMock.deleteTask).not.toHaveBeenCalled();
  });

  it('should block competing dialogs and filter changes while a form is open', () => {
    component.onStatusChanged('TODO');
    const before = taskServiceMock.getTasks.mock.calls.length;
    component.openCreateForm();
    component.openEditForm(mockTask);
    component.openDeleteConfirmation(mockTask);
    component.openTaskDetails(mockTask.id);
    component.onStatusChanged('DONE');
    component.onAssigneeChanged('user-2');
    component.clearFilters();
    expect(component.editingTask()).toBeNull();
    expect(component.taskToDelete()).toBeNull();
    expect(taskServiceMock.getTaskById).not.toHaveBeenCalled();
    expect(component.selectedStatus()).toBe('TODO');
    expect(component.selectedAssignee()).toBe('');
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(before);
  });

  it('should prevent an assignee from filtering or managing tasks', () => {
    fixture.destroy();
    taskServiceMock.getTasks.mockClear();
    mockUserService.getAssignees.mockClear();
    authServiceMock.isAssigner.mockReturnValue(false);
    authServiceMock.isAssignee.mockReturnValue(true);
    fixture = TestBed.createComponent(TaskList);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(component.isAssigner).toBe(false);
    expect(taskServiceMock.getTasks).toHaveBeenCalledExactlyOnceWith(undefined, undefined);
    expect(mockUserService.getAssignees).not.toHaveBeenCalled();

    component.loadAssignees();
    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');
    component.clearFilters();
    component.openCreateForm();
    component.openEditForm(mockTask);
    component.openDeleteConfirmation(mockTask);
    expect(component.selectedStatus()).toBe('');
    expect(component.selectedAssignee()).toBe('');
    expect(component.formOpen()).toBe(false);
    expect(component.taskToDelete()).toBeNull();
    expect(mockUserService.getAssignees).not.toHaveBeenCalled();
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(1);

    // Check mutation guards directly, independently of the UI guards.
    component.formOpen.set(true);
    component.createTask(request);
    component.editingTask.set(mockTask);
    component.updateTask(mockTask.id, request);
    component.taskToDelete.set(mockTask);
    component.confirmDelete();
    expect(taskServiceMock.createTask).not.toHaveBeenCalled();
    expect(taskServiceMock.updateTask).not.toHaveBeenCalled();
    expect(taskServiceMock.deleteTask).not.toHaveBeenCalled();
    component.formOpen.set(false);
    component.editingTask.set(null);
    component.taskToDelete.set(null);
  });

});
