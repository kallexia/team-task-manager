import { TestBed } from '@angular/core/testing';

import {
  provideHttpClient
} from '@angular/common/http';

import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';

import { API_CONFIG } from '../../../core/config/api.config';

import {
  TaskStatusHistoryService
} from './task-status-history.service';

import {
  TaskStatusHistoryResponse
} from '../models/task-status-history-response';

describe('TaskStatusHistoryService', () => {

  let service: TaskStatusHistoryService;
  let httpTesting: HttpTestingController;

  const mockHistory: TaskStatusHistoryResponse = {
    id: 1,
    taskId: 1,
    previousStatus: 'TODO',
    newStatus: 'IN_PROGRESS',
    changedById: 'assignee-001',
    changedByDisplayName: 'Test Assignee',
    changedAt: '2026-12-18T10:00:00Z'
  };

  beforeEach(() => {

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });

    service = TestBed.inject(TaskStatusHistoryService);

    httpTesting = TestBed.inject(HttpTestingController);

  });

  afterEach(() => {

    httpTesting.verify();

  });

  // HIST-HTTP-01
  it('should retrieve status history for a task', () => {

    service.getHistory(1).subscribe(history => {

      expect(history).toEqual([mockHistory]);

    });

    const request = httpTesting.expectOne(
      `${API_CONFIG.baseUrl}/tasks/1/status-history`
    );

    expect(request.request.method).toBe('GET');

    request.flush([mockHistory]);

  });

  // HIST-HTTP-02
  it('should return an empty list when no history exists', () => {

    service.getHistory(2).subscribe(history => {

      expect(history).toEqual([]);

    });

    const request = httpTesting.expectOne(
      `${API_CONFIG.baseUrl}/tasks/2/status-history`
    );

    expect(request.request.method).toBe('GET');

    request.flush([]);

  });

  // HIST-HTTP-03
  it('should propagate an authorization error', () => {

    service.getHistory(2).subscribe({

      next: () => {

        throw new Error('Expected request to fail');

      },

      error: error => {

        expect(error.status).toBe(404);

      }

    });

    const request = httpTesting.expectOne(
      `${API_CONFIG.baseUrl}/tasks/2/status-history`
    );

    request.flush(
      { detail: 'Task not found' },
      {
        status: 404,
        statusText: 'Not Found'
      }
    );

  });

});