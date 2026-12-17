import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../../../core/config/api.config';
import { UserResponse } from '../models/user-response';

@Injectable({
  providedIn: 'root'
})
export class UserService {

  private readonly http = inject(HttpClient);

  private readonly usersUrl = `${API_CONFIG.baseUrl}/users`;

  getAssignees(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(
      `${this.usersUrl}/assignees`
    );
  }
}