import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { TaskFilters } from './task-filters';
import { UserResponse } from '../../models/user-response';

describe('TaskFilters', () => {

  let component: TaskFilters;
  let fixture: ComponentFixture<TaskFilters>;

  const mockAssignees: UserResponse[] = [
    {
      id: 'user-1',
      username: 'assignee1',
      displayName: 'Test Assignee'
    }
  ];

  beforeEach(async () => {

    await TestBed.configureTestingModule({
      imports: [TaskFilters]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskFilters);
    component = fixture.componentInstance;

    fixture.componentRef.setInput(
      'assignees',
      mockAssignees
    );

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display available assignees', () => {

    const select = fixture.nativeElement
      .querySelector('#assignee-filter');

    expect(select.textContent)
      .toContain('Test Assignee');
  });

  it('should emit selected status', () => {

    const listener = vi.fn();

    component.statusChanged.subscribe(listener);

    const select = fixture.nativeElement
      .querySelector('#status-filter');

    select.value = 'TODO';
    select.dispatchEvent(new Event('change'));

    expect(listener).toHaveBeenCalledWith('TODO');
  });

  it('should emit selected assignee ID', () => {

    const listener = vi.fn();

    component.assigneeChanged.subscribe(listener);

    const select = fixture.nativeElement
      .querySelector('#assignee-filter');

    select.value = 'user-1';
    select.dispatchEvent(new Event('change'));

    expect(listener).toHaveBeenCalledWith('user-1');
  });

  it('should emit cleared event', () => {

    const listener = vi.fn();

    component.cleared.subscribe(listener);

    fixture.nativeElement
      .querySelector('.clear-button')
      .click();

    expect(listener).toHaveBeenCalledTimes(1);
  });

  it('should disable filters while loading', () => {

    fixture.componentRef.setInput('disabled', true);

    fixture.detectChanges();

    expect(
      fixture.nativeElement
        .querySelector('#status-filter').disabled
    ).toBe(true);

    expect(
      fixture.nativeElement
        .querySelector('#assignee-filter').disabled
    ).toBe(true);

    expect(
      fixture.nativeElement
        .querySelector('.clear-button').disabled
    ).toBe(true);
  });

});