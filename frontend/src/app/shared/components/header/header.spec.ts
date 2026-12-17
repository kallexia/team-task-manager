import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';

import { Header } from './header';
import { AuthService } from '../../../core/auth/auth.service';

describe('Header', () => {

  let component: Header;
  let fixture: ComponentFixture<Header>;

  const authServiceMock = {
    getDisplayName: vi.fn(),
    isAssigner: vi.fn(),
    isAssignee: vi.fn(),
    logout: vi.fn()
  };

  beforeEach(async () => {

    vi.resetAllMocks();

    authServiceMock.getDisplayName.mockReturnValue('Test User');
    authServiceMock.isAssigner.mockReturnValue(true);
    authServiceMock.isAssignee.mockReturnValue(false);
    authServiceMock.logout.mockResolvedValue(undefined);

    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [
        {
          provide: AuthService,
          useValue: authServiceMock
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Header);
    component = fixture.componentInstance;

    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display the authenticated user name', () => {
    expect(component.displayName).toBe('Test User');
  });

  it('should identify an assigner', () => {
    expect(component.role).toBe('Assigner');
  });

  it('should identify an assignee', () => {
    authServiceMock.isAssigner.mockReturnValue(false);
    authServiceMock.isAssignee.mockReturnValue(true);

    expect(component.role).toBe('Assignee');
  });

  it('should prioritize the assigner role', () => {
    authServiceMock.isAssigner.mockReturnValue(true);
    authServiceMock.isAssignee.mockReturnValue(true);

    expect(component.role).toBe('Assigner');
  });

  it('should delegate logout to AuthService', async () => {
    await component.logout();

    expect(authServiceMock.logout).toHaveBeenCalledTimes(1);
  });

});