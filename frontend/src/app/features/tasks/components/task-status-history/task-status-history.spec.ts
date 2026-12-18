import {
  ComponentFixture,
  TestBed
} from '@angular/core/testing';

import { of, throwError, Subject } from 'rxjs';
import { vi } from 'vitest';

import { TaskStatusHistory } from './task-status-history';

import {
  TaskStatusHistoryService
} from '../../services/task-status-history.service';

import {
  TaskStatusHistoryResponse
} from '../../models/task-status-history-response';

describe('TaskStatusHistory', () => {

  let component: TaskStatusHistory;
  let fixture: ComponentFixture<TaskStatusHistory>;

  const historyServiceMock = {
    getHistory: vi.fn()
  };

  const mockHistory: TaskStatusHistoryResponse = {
    id: 1,
    taskId: 1,
    previousStatus: 'TODO',
    newStatus: 'IN_PROGRESS',
    changedById: 'assignee-001',
    changedByDisplayName: 'Test Assignee',
    changedAt: '2026-12-18T10:00:00Z'
  };

  beforeEach(async () => {

    vi.resetAllMocks();

    historyServiceMock.getHistory.mockReturnValue(of([]));

    await TestBed.configureTestingModule({

      imports: [TaskStatusHistory],

      providers: [
        {
          provide: TaskStatusHistoryService,
          useValue: historyServiceMock
        }
      ]

    }).compileComponents();

    fixture = TestBed.createComponent(TaskStatusHistory);

    component = fixture.componentInstance;

    fixture.componentRef.setInput('taskId', 1);

    fixture.componentRef.setInput('taskStatus', 'IN_PROGRESS');

    fixture.detectChanges();

  });

  // HIST-UI-01
  it('should create and load history on initialization', () => {

    expect(component).toBeTruthy();

    expect(historyServiceMock.getHistory)
      .toHaveBeenCalledWith(1);

    expect(component.loading()).toBe(false);

  });

  // HIST-UI-02
  it('should display status history entries', () => {

    historyServiceMock.getHistory
      .mockReturnValue(of([mockHistory]));

    component.loadHistory();

    fixture.detectChanges();

    expect(component.history()).toEqual([mockHistory]);

    const content = fixture.nativeElement.textContent;

    expect(content).toContain('To Do');

    expect(content).toContain('In Progress');

    expect(content).toContain('Test Assignee');

  });

  // HIST-UI-03
  it('should display an empty history message', () => {

    expect(fixture.nativeElement.textContent)
      .toContain('No status changes recorded yet.');

  });

  // HIST-UI-04
  it('should display a loading state', () => {

    const response$ =
      new Subject<TaskStatusHistoryResponse[]>();

    historyServiceMock.getHistory
      .mockReturnValue(response$);

    component.loadHistory();

    fixture.detectChanges();

    expect(component.loading()).toBe(true);

    expect(fixture.nativeElement.textContent)
      .toContain('Loading status history');

    response$.next([]);

    response$.complete();

    fixture.detectChanges();

    expect(component.loading()).toBe(false);

  });

  // HIST-UI-05
  it('should display an error when history loading fails', () => {

    historyServiceMock.getHistory
      .mockReturnValue(
        throwError(() => new Error('Request failed'))
      );

    component.loadHistory();

    fixture.detectChanges();

    expect(component.loading()).toBe(false);

    expect(component.error()).toBeTruthy();

    expect(fixture.nativeElement.textContent)
      .toContain('Unable to load status history');

  });

  // HIST-UI-06
  it('should retry loading history', () => {

    historyServiceMock.getHistory
      .mockReturnValue(
        throwError(() => new Error('Request failed'))
      );

    component.loadHistory();

    fixture.detectChanges();

    historyServiceMock.getHistory
      .mockReturnValue(of([mockHistory]));

    const retryButton = fixture.nativeElement
      .querySelector('.retry-button');

    retryButton.click();

    fixture.detectChanges();

    expect(component.error()).toBeNull();

    expect(component.history()).toEqual([mockHistory]);

  });

  // HIST-UI-07
  it('should reload history when the task status changes', () => {

    historyServiceMock.getHistory.mockClear();

    fixture.componentRef.setInput('taskStatus', 'DONE');

    fixture.detectChanges();

    expect(historyServiceMock.getHistory)
      .toHaveBeenCalledTimes(1);

    expect(historyServiceMock.getHistory)
      .toHaveBeenCalledWith(1);

  });

  // HIST-UI-08
  it('should reload history when the selected task changes', () => {

    fixture.componentRef.setInput('taskId', 2);

    fixture.detectChanges();

    expect(historyServiceMock.getHistory)
      .toHaveBeenLastCalledWith(2);

  });

});