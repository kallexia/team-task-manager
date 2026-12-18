import { TestBed } from '@angular/core/testing';

import {
  provideHttpClient
} from '@angular/common/http';

import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';

import { TaskService } from './task.service';

import {
  API_CONFIG
} from '../../../core/config/api.config';

describe('TaskService', () => {

  let service: TaskService;
  let httpTesting: HttpTestingController;

  const tasksUrl = `${API_CONFIG.baseUrl}/tasks`;

  beforeEach(() => {

    TestBed.configureTestingModule({
      providers: [
        TaskService,
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });

    service = TestBed.inject(TaskService);

    httpTesting = TestBed.inject(
      HttpTestingController
    );
  });

  afterEach(() => {
    httpTesting.verify();
  });

  // SEARCH-API-01
  it('should request tasks without optional parameters', () => {

    service.getTasks().subscribe(tasks => {
      expect(tasks).toEqual([]);
    });

    const req = httpTesting.expectOne(tasksUrl);

    expect(req.request.method).toBe('GET');
    expect(req.request.params.keys()).toEqual([]);

    req.flush([]);
  });

  // SEARCH-API-02
  it('should send the normalized search parameter', () => {

    service.getTasks(
      undefined,
      undefined,
      '  website  '
    ).subscribe();

    const req = httpTesting.expectOne(
      request => request.url === tasksUrl
    );

    expect(req.request.method).toBe('GET');

    expect(req.request.params.get('search'))
      .toBe('website');

    expect(req.request.params.has('status')).toBe(false);
    expect(req.request.params.has('assigneeId')).toBe(false);

    req.flush([]);
  });

  // SEARCH-API-03
  it('should combine search with status and assignee parameters', () => {

    service.getTasks(
      'TODO',
      'user-1',
      'website'
    ).subscribe();

    const req = httpTesting.expectOne(
      request => request.url === tasksUrl
    );

    expect(req.request.method).toBe('GET');

    expect(req.request.params.get('status'))
      .toBe('TODO');

    expect(req.request.params.get('assigneeId'))
      .toBe('user-1');

    expect(req.request.params.get('search'))
      .toBe('website');

    req.flush([]);
  });

  // SEARCH-API-04
  it('should omit blank search parameters', () => {

    service.getTasks(
      undefined,
      undefined,
      '   '
    ).subscribe();

    const req = httpTesting.expectOne(tasksUrl);

    expect(req.request.params.has('search'))
      .toBe(false);

    req.flush([]);
  });

});