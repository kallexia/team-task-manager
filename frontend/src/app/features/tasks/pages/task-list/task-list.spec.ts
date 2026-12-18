import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';

import { TaskList } from './task-list';
import { AuthService } from '../../../../core/auth/auth.service';
import { TaskService } from '../../services/task.service';
import { UserService } from '../../services/user.service';
import { TaskResponse } from '../../models/task-response';
import {TaskCommentService} from '../../services/task-comment.service';
import {TaskStatusHistoryService} from '../../services/task-status-history.service';

describe('TaskList', () => {

  let component: TaskList;
  let fixture: ComponentFixture<TaskList>;

  const taskServiceMock = {
    getTasks: vi.fn(),
    getTaskById: vi.fn(),
    createTask: vi.fn(),
    updateTask: vi.fn(),
    deleteTask: vi.fn(),
    updateTaskStatus: vi.fn()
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

  const commentServiceMock = {

    getComments: vi.fn(),
    createComment: vi.fn()

  };

  const historyServiceMock = {
    getHistory: vi.fn()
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
    commentServiceMock.getComments.mockReturnValue(of([]));
    authServiceMock.isAssigner.mockReturnValue(true);
    authServiceMock.isAssignee.mockReturnValue(false);
    taskServiceMock.getTasks.mockReturnValue(of([]));
    historyServiceMock.getHistory.mockReturnValue(of([]));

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
        },
        {
          provide: TaskCommentService,
          useValue: commentServiceMock
        },
        {
          provide: TaskStatusHistoryService,
          useValue: historyServiceMock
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
      .toHaveBeenLastCalledWith('TODO', undefined, undefined);

  });

  it('should request tasks with selected assignee', () => {

    component.onAssigneeChanged('user-1');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(undefined, 'user-1', undefined);

  });

  it('should request tasks with combined filters', () => {

    component.onStatusChanged('TODO');

    component.onAssigneeChanged('user-1');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith('TODO', 'user-1', undefined);

  });

  it('should clear filters and reload tasks', () => {

    component.onStatusChanged('TODO');

    component.onAssigneeChanged('user-1');

    component.clearFilters();

    expect(component.selectedStatus()).toBe('');

    expect(component.selectedAssignee()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(undefined, undefined, undefined);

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
      .toHaveBeenLastCalledWith(undefined, undefined, undefined);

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
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', 'user-1', undefined);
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
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', 'user-1', undefined);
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
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', undefined, undefined);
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
    expect(taskServiceMock.getTasks).toHaveBeenCalledExactlyOnceWith(undefined, undefined, undefined);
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


  const updatedStatusTask: TaskResponse = { ...mockTask, status: 'IN_PROGRESS' };

  function selectTask(task: TaskResponse = mockTask): void {
    taskServiceMock.getTaskById.mockReturnValue(of(task));
    component.openTaskDetails(task.id);
    expect(component.selectedTask()).toEqual(task);
  }

  function mountWithRoles(isAssigner: boolean, isAssignee: boolean): void {
    fixture.destroy();
    taskServiceMock.getTasks.mockClear();
    mockUserService.getAssignees.mockClear();
    authServiceMock.isAssigner.mockReturnValue(isAssigner);
    authServiceMock.isAssignee.mockReturnValue(isAssignee);
    fixture = TestBed.createComponent(TaskList);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('should allow an assigner to update status and refresh active filters', () => {
    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');
    selectTask();
    expect(component.canUpdateStatus()).toBe(true);
    taskServiceMock.updateTaskStatus.mockReturnValue(of(updatedStatusTask));
    taskServiceMock.getTasks.mockReturnValue(of([]));
    const before = taskServiceMock.getTasks.mock.calls.length;
    component.updateTaskStatus('IN_PROGRESS');
    expect(taskServiceMock.updateTaskStatus).toHaveBeenCalledExactlyOnceWith(1, { status: 'IN_PROGRESS' });
    expect(component.selectedTask()).toEqual(updatedStatusTask);
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(before + 1);
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith('TODO', 'user-1', undefined);
    expect(component.tasks()).toEqual([]);
    expect(component.updatingStatus()).toBe(false);
    expect(component.statusError()).toBeNull();
  });

  it('should allow an assignee to update an accessible task status', () => {
    mountWithRoles(false, true);
    selectTask();
    expect(component.canUpdateStatus()).toBe(true);
    taskServiceMock.updateTaskStatus.mockReturnValue(of(updatedStatusTask));
    taskServiceMock.getTasks.mockReturnValue(of([updatedStatusTask]));
    component.updateTaskStatus('IN_PROGRESS');
    expect(taskServiceMock.updateTaskStatus).toHaveBeenCalledExactlyOnceWith(1, { status: 'IN_PROGRESS' });
    expect(taskServiceMock.getTasks).toHaveBeenLastCalledWith(undefined, undefined, undefined);
    expect(component.tasks()).toEqual([updatedStatusTask]);
    expect(component.selectedTask()).toEqual(updatedStatusTask);
    expect(component.updatingStatus()).toBe(false);
    expect(mockUserService.getAssignees).not.toHaveBeenCalled();
  });

  it('should block status updates for unsupported roles', () => {
    mountWithRoles(false, false);
    component.selectedTask.set(mockTask);
    expect(component.canUpdateStatus()).toBe(false);
    component.updateTaskStatus('IN_PROGRESS');
    expect(taskServiceMock.updateTaskStatus).not.toHaveBeenCalled();
  });

  it('should reject a status update when no task is selected', () => {
    expect(component.canUpdateStatus()).toBe(false);
    component.updateTaskStatus('IN_PROGRESS');
    expect(taskServiceMock.updateTaskStatus).not.toHaveBeenCalled();
  });

  it('should reject invalid transitions without calling the API', () => {
    selectTask();
    component.updateTaskStatus('DONE');
    component.updateTaskStatus('BLOCKED');
    component.updateTaskStatus('TODO');
    expect(taskServiceMock.updateTaskStatus).not.toHaveBeenCalled();
    expect(component.selectedTask()).toEqual(mockTask);
  });

  it('should keep the previous status and dialog open when PATCH fails', () => {
    selectTask();
    taskServiceMock.updateTaskStatus.mockReturnValue(throwError(() => new Error('Rejected')));
    component.updateTaskStatus('IN_PROGRESS');
    expect(component.selectedTask()).toEqual(mockTask);
    expect(component.statusError()).toBe('Unable to update task status. Please try again.');
    expect(component.updatingStatus()).toBe(false);
    expect(taskServiceMock.getTasks).toHaveBeenCalledTimes(1);
  });

  it('should clear the previous error and allow a successful retry', () => {
    selectTask();
    taskServiceMock.updateTaskStatus.mockReturnValueOnce(throwError(() => new Error('Rejected')));
    component.updateTaskStatus('IN_PROGRESS');
    expect(component.statusError()).not.toBeNull();
    taskServiceMock.updateTaskStatus.mockReturnValueOnce(of(updatedStatusTask));
    component.updateTaskStatus('IN_PROGRESS');
    expect(taskServiceMock.updateTaskStatus).toHaveBeenCalledTimes(2);
    expect(component.statusError()).toBeNull();
    expect(component.selectedTask()).toEqual(updatedStatusTask);
    expect(component.updatingStatus()).toBe(false);
  });

  it('should prevent duplicate PATCH requests and closing while updating', () => {
    selectTask();
    const response$ = new Subject<TaskResponse>();
    taskServiceMock.updateTaskStatus.mockReturnValue(response$);
    component.updateTaskStatus('IN_PROGRESS');
    expect(component.updatingStatus()).toBe(true);
    expect(component.mutationInProgress()).toBe(true);
    component.updateTaskStatus('IN_PROGRESS');
    component.closeTaskDetails();
    expect(taskServiceMock.updateTaskStatus).toHaveBeenCalledTimes(1);
    expect(component.selectedTask()).toEqual(mockTask);
    response$.next(updatedStatusTask);
    response$.complete();
    expect(component.selectedTask()).toEqual(updatedStatusTask);
    expect(component.updatingStatus()).toBe(false);
    component.closeTaskDetails();
    expect(component.selectedTask()).toBeNull();
  });

  it('should prevent a new status update while the list refresh is pending', () => {
    selectTask();
    const refresh$ = new Subject<TaskResponse[]>();
    taskServiceMock.updateTaskStatus.mockReturnValue(of(updatedStatusTask));
    taskServiceMock.getTasks.mockReturnValue(refresh$);
    component.updateTaskStatus('IN_PROGRESS');
    expect(component.updatingStatus()).toBe(false);
    expect(component.loading()).toBe(true);
    component.updateTaskStatus('DONE');
    expect(taskServiceMock.updateTaskStatus).toHaveBeenCalledTimes(1);
    refresh$.next([updatedStatusTask]);
    refresh$.complete();
    expect(component.loading()).toBe(false);
    expect(component.tasks()).toEqual([updatedStatusTask]);
  });

  it('should block a status update while another mutation is pending', () => {
    selectTask();
    component.saving.set(true);
    component.updateTaskStatus('IN_PROGRESS');
    component.saving.set(false);
    component.deleting.set(true);
    component.updateTaskStatus('IN_PROGRESS');
    component.deleting.set(false);
    expect(taskServiceMock.updateTaskStatus).not.toHaveBeenCalled();
  });

  it('should clear status errors when closing or opening task details', () => {
    selectTask();
    component.statusError.set('Previous error');
    component.closeTaskDetails();
    expect(component.selectedTask()).toBeNull();
    expect(component.statusError()).toBeNull();
    component.statusError.set('Stale error');
    selectTask({ ...mockTask, id: 2 });
    expect(component.statusError()).toBeNull();
  });

  it('should retain updated details if refreshing the task list fails', () => {
    selectTask();
    taskServiceMock.updateTaskStatus.mockReturnValue(of(updatedStatusTask));
    taskServiceMock.getTasks.mockReturnValue(throwError(() => new Error('Refresh failed')));
    component.updateTaskStatus('IN_PROGRESS');
    expect(component.selectedTask()).toEqual(updatedStatusTask);
    expect(component.statusError()).toBeNull();
    expect(component.error()).toBe('Unable to load tasks. Please try again.');
    expect(component.loading()).toBe(false);
    expect(component.updatingStatus()).toBe(false);
  });

  // SEARCH-UI-01
  it('should search tasks after submitting the search form', () => {

    const input = fixture.nativeElement
      .querySelector('#task-search') as HTMLInputElement;

    input.value = '  website  ';
    input.dispatchEvent(new Event('input'));

    expect(component.searchDraft()).toBe('  website  ');
    expect(component.searchTerm()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenCalledTimes(1);

    const form = fixture.nativeElement
      .querySelector('.search-container') as HTMLFormElement;

    form.dispatchEvent(
      new Event('submit', { cancelable: true })
    );

    expect(component.searchTerm()).toBe('website');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        undefined,
        undefined,
        'website'
      );
  });

  // SEARCH-UI-02
  it('should combine search with existing filters', () => {

    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');

    component.searchDraft.set('website');

    component.onSearchSubmitted(
      new Event('submit')
    );

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        'TODO',
        'user-1',
        'website'
      );
  });

  // SEARCH-UI-03
  it('should clear search while preserving active filters', () => {

    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');

    component.searchDraft.set('website');

    component.onSearchSubmitted(
      new Event('submit')
    );

    component.clearSearch();

    expect(component.searchDraft()).toBe('');
    expect(component.searchTerm()).toBe('');

    expect(component.selectedStatus()).toBe('TODO');
    expect(component.selectedAssignee()).toBe('user-1');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        'TODO',
        'user-1',
        undefined
      );
  });

  // SEARCH-UI-04
  it('should allow an assignee to search without restricted filters', () => {

    mountWithRoles(false, true);

    expect(
      fixture.nativeElement.querySelector('#task-search')
    ).not.toBeNull();

    expect(
      fixture.nativeElement.querySelector('app-task-filters')
    ).toBeNull();

    component.searchDraft.set('website');

    component.onSearchSubmitted(
      new Event('submit')
    );

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        undefined,
        undefined,
        'website'
      );

    expect(mockUserService.getAssignees)
      .not.toHaveBeenCalled();
  });

  // SEARCH-UI-05
  it('should ignore blank search terms', () => {

    component.searchDraft.set('   ');

    component.onSearchSubmitted(
      new Event('submit')
    );

    expect(component.searchDraft()).toBe('');
    expect(component.searchTerm()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        undefined,
        undefined,
        undefined
      );
  });

  // SEARCH-UI-06
  it('should display an empty state when search returns no tasks', () => {

    taskServiceMock.getTasks.mockReturnValue(of([]));

    component.searchDraft.set('website');

    component.onSearchSubmitted(
      new Event('submit')
    );

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain(
        'No tasks match your search and any active filters.'
      );

    const clearButton = fixture.nativeElement
      .querySelector('.empty-state .retry-button');

    expect(clearButton).not.toBeNull();

    clearButton.click();

    expect(component.searchTerm()).toBe('');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        undefined,
        undefined,
        undefined
      );
  });

  // SEARCH-UI-07
  it('should block search while a task form is open', () => {

    component.openCreateForm();

    expect(component.formOpen()).toBe(true);

    component.searchDraft.set('website');

    const before = taskServiceMock.getTasks.mock.calls.length;

    component.onSearchSubmitted(
      new Event('submit')
    );

    component.clearSearch();

    expect(component.searchTerm()).toBe('');
    expect(component.searchDraft()).toBe('website');

    expect(taskServiceMock.getTasks)
      .toHaveBeenCalledTimes(before);
  });

  // SEARCH-UI-08
  it('should preserve active search when clearing filters', () => {

    component.onStatusChanged('TODO');
    component.onAssigneeChanged('user-1');

    component.searchDraft.set('website');

    component.onSearchSubmitted(
      new Event('submit')
    );

    component.clearFilters();

    expect(component.selectedStatus()).toBe('');
    expect(component.selectedAssignee()).toBe('');
    expect(component.searchTerm()).toBe('website');

    expect(taskServiceMock.getTasks)
      .toHaveBeenLastCalledWith(
        undefined,
        undefined,
        'website'
      );
  });

});
