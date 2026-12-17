import { Component, inject, signal } from '@angular/core';

import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-header',
  imports: [],
  templateUrl: './header.html',
  styleUrl: './header.css'
})
export class Header {

  private readonly authService = inject(AuthService);

  readonly loggingOut = signal(false);

  readonly logoutError = signal<string | null>(null);

  get displayName(): string {
    return this.authService.getDisplayName();
  }

  get role(): string {
    if (this.authService.isAssigner()) {
      return 'Assigner';
    }

    if (this.authService.isAssignee()) {
      return 'Assignee';
    }

    return 'Unauthorized';
  }

  async logout(): Promise<void> {

    if (this.loggingOut()) {
      return;
    }

    this.loggingOut.set(true);
    this.logoutError.set(null);

    try {

      await this.authService.logout();

    } catch {

      this.logoutError.set(
        'Unable to log out. Please try again.'
      );

    } finally {

      this.loggingOut.set(false);

    }

  }
}