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
    getTasks: vi.fn()
  };

  const mockUserService = {
    getAssignees: vi.fn()
  };

  beforeEach(async () => {

    vi.resetAllMocks();

    taskServiceMock.getTasks.mockReturnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [TaskList],
      providers: [
        {
          provide: AuthService,

          useValue: {
            getDisplayName: () => 'Test User',
            isAssigner: () => true,
            isAssignee: () => false,
            logout: async () => {}
          }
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

    mockUserService.getAssignees.mockReturnValue(of([]));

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

});