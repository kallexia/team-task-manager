import {
  TASK_STATUS_TRANSITIONS
} from './task-status-transitions';

describe('Task Status Transitions', () => {

  it('should allow TODO to transition only to IN_PROGRESS', () => {
    expect(TASK_STATUS_TRANSITIONS.TODO)
      .toEqual(['IN_PROGRESS']);
  });

  it('should allow IN_PROGRESS to transition to BLOCKED or DONE', () => {
    expect(TASK_STATUS_TRANSITIONS.IN_PROGRESS)
      .toEqual(['BLOCKED', 'DONE']);
  });

  it('should allow BLOCKED to transition only to IN_PROGRESS', () => {
    expect(TASK_STATUS_TRANSITIONS.BLOCKED)
      .toEqual(['IN_PROGRESS']);
  });

  it('should not allow further transitions from DONE', () => {
    expect(TASK_STATUS_TRANSITIONS.DONE)
      .toEqual([]);
  });

});