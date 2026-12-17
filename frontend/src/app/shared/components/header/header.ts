import { Component, inject } from '@angular/core';

import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-header',
  imports: [],
  templateUrl: './header.html',
  styleUrl: './header.css'
})
export class Header {

  private readonly authService = inject(AuthService);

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
    await this.authService.logout();
  }
}