import {
  ComponentFixture,
  TestBed
} from '@angular/core/testing';

import {
  of,
  Subject,
  throwError
} from 'rxjs';

import { vi } from 'vitest';

import { TaskComments } from './task-comments';

import {
  TaskCommentService
} from '../../services/task-comment.service';

import {
  TaskCommentResponse
} from '../../models/task-comment-response';

describe('TaskComments', () => {

  let fixture: ComponentFixture<TaskComments>;
  let component: TaskComments;

  const commentServiceMock = {

    getComments: vi.fn(),
    createComment: vi.fn()

  };

  const mockComment: TaskCommentResponse = {

    id: 1,
    taskId: 10,
    content: 'Design completed',
    createdById: 'assignee-001',
    createdByDisplayName: 'Test Assignee',
    createdAt: '2026-12-18T10:00:00Z'

  };

  beforeEach(async () => {

    vi.resetAllMocks();

    commentServiceMock.getComments
      .mockReturnValue(of([]));

    await TestBed.configureTestingModule({

      imports: [TaskComments],

      providers: [
        {
          provide: TaskCommentService,
          useValue: commentServiceMock
        }
      ]

    }).compileComponents();

    fixture = TestBed.createComponent(TaskComments);

    component = fixture.componentInstance;

    fixture.componentRef.setInput('taskId', 10);

    fixture.detectChanges();

  });

  // COMMENT-UI-01
  it('should create and load comments on initialization', () => {

    expect(component).toBeTruthy();

    expect(commentServiceMock.getComments)
      .toHaveBeenCalledExactlyOnceWith(10);

    expect(component.loading()).toBe(false);
  });

  // COMMENT-UI-02
  it('should display an empty comments state', () => {

    expect(fixture.nativeElement.textContent)
      .toContain('No comments yet.');
  });

  // COMMENT-UI-03
  it('should display comment content and author', () => {

    commentServiceMock.getComments
      .mockReturnValue(of([mockComment]));

    component.loadComments();

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent)
      .toContain('Design completed');

    expect(fixture.nativeElement.textContent)
      .toContain('Test Assignee');

    expect(fixture.nativeElement.textContent)
      .toContain('Comments (1)');
  });

  // COMMENT-UI-04
  it('should display loading state while retrieving comments', () => {

    const response$ = new Subject<TaskCommentResponse[]>();

    commentServiceMock.getComments
      .mockReturnValue(response$);

    component.loadComments();

    fixture.detectChanges();

    expect(component.loading()).toBe(true);

    expect(fixture.nativeElement.textContent)
      .toContain('Loading comments...');

    response$.next([mockComment]);
    response$.complete();

    expect(component.loading()).toBe(false);

    expect(component.comments())
      .toEqual([mockComment]);
  });

  // COMMENT-UI-05
  it('should recover from a comments loading error', () => {

    commentServiceMock.getComments.mockReturnValue(
      throwError(() => new Error('Request failed'))
    );

    component.loadComments();

    fixture.detectChanges();

    expect(component.loadError())
      .toBe('Unable to load comments. Please try again.');

    expect(component.canSubmit()).toBe(false);

    commentServiceMock.getComments
      .mockReturnValue(of([mockComment]));

    fixture.nativeElement
      .querySelector('.retry-comments-button')
      .click();

    fixture.detectChanges();

    expect(component.loadError()).toBeNull();

    expect(component.comments())
      .toEqual([mockComment]);
  });

  // COMMENT-UI-06
  it('should reject blank and oversized comments', () => {

    component.content.set('   ');

    component.submitComment(new Event('submit'));

    expect(component.canSubmit()).toBe(false);

    component.content.set('x'.repeat(2001));

    component.submitComment(new Event('submit'));

    expect(component.canSubmit()).toBe(false);

    expect(commentServiceMock.createComment)
      .not.toHaveBeenCalled();
  });

  // COMMENT-UI-07
  it('should post a trimmed comment and update the list', () => {

    commentServiceMock.createComment
      .mockReturnValue(of(mockComment));

    component.content.set('  Design completed  ');

    component.submitComment(new Event('submit'));

    expect(commentServiceMock.createComment)
      .toHaveBeenCalledExactlyOnceWith(
        10,
        { content: 'Design completed' }
      );

    expect(component.comments()).toEqual([mockComment]);

    expect(component.content()).toBe('');

    expect(component.saving()).toBe(false);

    expect(component.submitError()).toBeNull();
  });

  // COMMENT-UI-08
  it('should preserve comment content when posting fails', () => {

    commentServiceMock.createComment.mockReturnValue(
      throwError(() => new Error('Request failed'))
    );

    component.content.set('Design completed');

    component.submitComment(new Event('submit'));

    expect(component.content())
      .toBe('Design completed');

    expect(component.comments()).toEqual([]);

    expect(component.submitError())
      .toBe('Unable to post comment. Please try again.');

    expect(component.saving()).toBe(false);
  });

  // COMMENT-UI-09
  it('should prevent duplicate submissions', () => {

    const response$ = new Subject<TaskCommentResponse>();

    commentServiceMock.createComment
      .mockReturnValue(response$);

    component.content.set('Design completed');

    component.submitComment(new Event('submit'));

    component.submitComment(new Event('submit'));

    expect(component.saving()).toBe(true);

    expect(commentServiceMock.createComment)
      .toHaveBeenCalledTimes(1);

    response$.next(mockComment);
    response$.complete();

    expect(component.saving()).toBe(false);
  });

  // COMMENT-UI-10
  it('should prevent posting when the component is disabled', () => {

    fixture.componentRef.setInput('disabled', true);

    component.content.set('Design completed');

    fixture.detectChanges();

    expect(component.canSubmit()).toBe(false);

    expect(
      fixture.nativeElement.querySelector('textarea').disabled
    ).toBe(true);

    component.submitComment(new Event('submit'));

    expect(commentServiceMock.createComment)
      .not.toHaveBeenCalled();
  });

});