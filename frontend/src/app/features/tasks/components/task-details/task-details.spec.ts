import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterAll, beforeAll, vi } from 'vitest';

import { TaskDetails } from './task-details';
import { TaskResponse } from '../../models/task-response';

import { of, Subject } from 'rxjs';
import { By } from '@angular/platform-browser';

import {
  TaskCommentService
} from '../../services/task-comment.service';

import {
  TaskComments
} from '../task-comments/task-comments';

import {
  TaskCommentResponse
} from '../../models/task-comment-response';

import {
  TaskStatusHistoryService
} from '../../services/task-status-history.service';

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
  const historyServiceMock = {
    getHistory: vi.fn()
  };  

  const commentServiceMock = {

    getComments: vi.fn(),
    createComment: vi.fn()

  };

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
    commentServiceMock.getComments.mockReset();
    commentServiceMock.createComment.mockReset();

    commentServiceMock.getComments.mockReturnValue(of([]));

    historyServiceMock.getHistory.mockReset();

    historyServiceMock.getHistory.mockReturnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [TaskDetails],
      providers: [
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


  function enableStatusActions(): void {
    fixture.componentRef.setInput('canUpdateStatus', true);
    fixture.detectChanges();
  }

  function actionLabels(): string[] {
    const buttons: NodeListOf<HTMLButtonElement> =
      fixture.nativeElement.querySelectorAll('.status-action-button');
    return Array.from(buttons, button => button.textContent?.trim() ?? '');
  }

  it('should hide status actions when updates are not permitted', () => {
    expect(fixture.nativeElement.querySelector('.status-update-section')).toBeNull();
    const listener = vi.fn();
    component.statusChanged.subscribe(listener);
    component.changeStatus('IN_PROGRESS');
    expect(listener).not.toHaveBeenCalled();
  });

  it('should offer only IN_PROGRESS for a TODO task', () => {
    enableStatusActions();
    expect(component.availableStatuses()).toEqual(['IN_PROGRESS']);
    expect(actionLabels()).toEqual(['IN PROGRESS']);
  });

  it('should offer BLOCKED and DONE for an IN_PROGRESS task', () => {
    fixture.componentRef.setInput('task', { ...mockTask, status: 'IN_PROGRESS' });
    enableStatusActions();
    expect(actionLabels()).toEqual(['BLOCKED', 'DONE']);
  });

  it('should offer only IN_PROGRESS for a BLOCKED task', () => {
    fixture.componentRef.setInput('task', { ...mockTask, status: 'BLOCKED' });
    enableStatusActions();
    expect(actionLabels()).toEqual(['IN PROGRESS']);
  });

  it('should display a completion notice and no actions for DONE', () => {
    fixture.componentRef.setInput('task', { ...mockTask, status: 'DONE' });
    enableStatusActions();
    expect(actionLabels()).toEqual([]);
    expect(fixture.nativeElement.textContent)
      .toMatch(/No further status\s+transitions are available\./);
  });

  it('should emit the allowed next status when an action is clicked', () => {
    enableStatusActions();
    const listener = vi.fn();
    component.statusChanged.subscribe(listener);
    fixture.nativeElement.querySelector('.status-action-button').click();
    expect(listener).toHaveBeenCalledExactlyOnceWith('IN_PROGRESS');
  });

  it('should reject invalid and same-status transitions', () => {
    enableStatusActions();
    const listener = vi.fn();
    component.statusChanged.subscribe(listener);
    component.changeStatus('DONE');
    component.changeStatus('BLOCKED');
    component.changeStatus('TODO');
    expect(listener).not.toHaveBeenCalled();
  });

  it('should prevent another update, closing and native cancellation while updating', () => {
    enableStatusActions();
    fixture.componentRef.setInput('updatingStatus', true);
    fixture.detectChanges();

    const listener = vi.fn();
    component.statusChanged.subscribe(listener);
    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('.status-action-button');
    expect(button.disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('.close-icon').disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('.close-button').disabled).toBe(true);
    button.click();
    component.changeStatus('IN_PROGRESS');
    component.close();
    const event = new Event('cancel', { cancelable: true });
    component.onCancel(event);

    expect(listener).not.toHaveBeenCalled();
    expect(closeMock).not.toHaveBeenCalled();
    expect(event.defaultPrevented).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Updating task status...');
  });

  it('should disable status actions during list refresh without blocking closing', () => {
    enableStatusActions();
    fixture.componentRef.setInput('statusActionsDisabled', true);
    fixture.detectChanges();
    const listener = vi.fn();
    component.statusChanged.subscribe(listener);
    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('.status-action-button');
    expect(button.disabled).toBe(true);
    button.click();
    component.changeStatus('IN_PROGRESS');
    expect(listener).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('.close-button').disabled).toBe(false);
    component.close();
    expect(closeMock).toHaveBeenCalledTimes(1);
    const event = new Event('cancel', { cancelable: true });
    component.onCancel(event);
    expect(event.defaultPrevented).toBe(false);
  });

  it('should display a status update error', () => {
    enableStatusActions();
    fixture.componentRef.setInput('statusError', 'Unable to update task status. Please try again.');
    fixture.detectChanges();
    const alert = fixture.nativeElement.querySelector('.status-error');
    expect(alert).not.toBeNull();
    expect(alert.getAttribute('role')).toBe('alert');
    expect(alert.textContent).toContain('Unable to update task status.');
  });

  // COMMENT-DETAILS-01
  it('should load comments for the selected task', () => {

    expect(
      fixture.nativeElement.querySelector('app-task-comments')
    ).not.toBeNull();

    expect(commentServiceMock.getComments)
      .toHaveBeenCalledExactlyOnceWith(mockTask.id);
  });

  // COMMENT-DETAILS-02
  it('should block closing and status updates while posting a comment', () => {

    enableStatusActions();

    const response$ = new Subject<TaskCommentResponse>();

    commentServiceMock.createComment
      .mockReturnValue(response$);

    const commentsComponent = fixture.debugElement
      .query(By.directive(TaskComments))
      .componentInstance as TaskComments;

    commentsComponent.content.set('Test comment');

    commentsComponent.submitComment(
      new Event('submit')
    );

    fixture.detectChanges();

    expect(component.commentsSaving()).toBe(true);

    expect(
      fixture.nativeElement.querySelector('.close-button').disabled
    ).toBe(true);

    expect(
      fixture.nativeElement.querySelector('.status-action-button').disabled
    ).toBe(true);

    const listener = vi.fn();

    component.statusChanged.subscribe(listener);

    component.changeStatus('IN_PROGRESS');

    expect(listener).not.toHaveBeenCalled();

    component.close();

    expect(closeMock).not.toHaveBeenCalled();

    const event = new Event('cancel', { cancelable: true });

    component.onCancel(event);

    expect(event.defaultPrevented).toBe(true);

    response$.complete();

    fixture.detectChanges();

    expect(component.commentsSaving()).toBe(false);

    expect(
      fixture.nativeElement.querySelector('.close-button').disabled
    ).toBe(false);
  });

  it('should display and load status history for the selected task', () => {

    expect(
      fixture.nativeElement.querySelector(
        'app-task-status-history'
      )
    ).not.toBeNull();

    expect(historyServiceMock.getHistory)
      .toHaveBeenCalledWith(mockTask.id);

  });

  it('should refresh history when the selected task status changes', () => {

    historyServiceMock.getHistory.mockClear();

    fixture.componentRef.setInput('task', {
      ...mockTask,
      status: 'IN_PROGRESS'
    });

    fixture.detectChanges();

    expect(historyServiceMock.getHistory)
      .toHaveBeenCalledExactlyOnceWith(mockTask.id);

  });

});
