import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TaskList } from './task-list';
import { AuthService } from '../../../../core/auth/auth.service';

describe('TaskList', () => {

  let component: TaskList;
  let fixture: ComponentFixture<TaskList>;

  beforeEach(async () => {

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
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(TaskList);
    component = fixture.componentInstance;

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

});