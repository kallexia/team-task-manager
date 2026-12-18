import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../../../core/config/api.config';

import {
  TaskStatusHistoryResponse
} from '../models/task-status-history-response';

@Injectable({
  providedIn: 'root'
})
export class TaskStatusHistoryService {

  private readonly http = inject(HttpClient);

  private readonly tasksUrl = `${API_CONFIG.baseUrl}/tasks`;

  getHistory(
    taskId: number
  ): Observable<TaskStatusHistoryResponse[]> {

    return this.http.get<TaskStatusHistoryResponse[]>(
      `${this.tasksUrl}/${taskId}/status-history`
    );

  }
}