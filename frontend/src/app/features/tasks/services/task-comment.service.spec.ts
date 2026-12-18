import { TestBed } from '@angular/core/testing';

import {
  provideHttpClient
} from '@angular/common/http';

import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';

import {
  TaskCommentService
} from './task-comment.service';

import {
  TaskCommentResponse
} from '../models/task-comment-response';

import {
  API_CONFIG
} from '../../../core/config/api.config';

describe('TaskCommentService', () => {

  let service: TaskCommentService;
  let httpTesting: HttpTestingController;

  const url = `${API_CONFIG.baseUrl}/tasks/10/comments`;

  const mockComment: TaskCommentResponse = {

    id: 1,
    taskId: 10,
    content: 'Test comment',
    createdById: 'assigner-001',
    createdByDisplayName: 'Test Assigner',
    createdAt: '2026-12-18T10:00:00Z'

  };

  beforeEach(() => {

    TestBed.configureTestingModule({

      providers: [
        TaskCommentService,
        provideHttpClient(),
        provideHttpClientTesting()
      ]

    });

    service = TestBed.inject(TaskCommentService);

    httpTesting = TestBed.inject(
      HttpTestingController
    );

  });

  afterEach(() => {
    httpTesting.verify();
  });

  // COMMENT-API-01
  it('should retrieve comments for the requested task', () => {

    service.getComments(10).subscribe(comments => {

      expect(comments).toEqual([mockComment]);

    });

    const req = httpTesting.expectOne(url);

    expect(req.request.method).toBe('GET');

    req.flush([mockComment]);
  });

  // COMMENT-API-02
  it('should create a comment with the requested content', () => {

    const request = {
      content: 'Test comment'
    };

    service.createComment(10, request)
      .subscribe(comment => {

        expect(comment).toEqual(mockComment);

      });

    const req = httpTesting.expectOne(url);

    expect(req.request.method).toBe('POST');

    expect(req.request.body).toEqual(request);

    req.flush(mockComment, {
      status: 201,
      statusText: 'Created'
    });
  });

});