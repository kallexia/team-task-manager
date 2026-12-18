import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { API_CONFIG } from '../../../core/config/api.config';

import { TaskResponse } from '../models/task-response';
import { TaskStatus } from '../models/task-status';
import { CreateTaskRequest } from '../models/create-task-request';
import { UpdateTaskRequest } from '../models/update-task-request';
import { UpdateTaskStatusRequest } from '../models/update-task-status-request';

@Injectable({
  providedIn: 'root'
})
export class TaskService {

  private readonly http = inject(HttpClient);

  private readonly tasksUrl = `${API_CONFIG.baseUrl}/tasks`;

  getTasks(
    status?: TaskStatus,
    assigneeId?: string,
    search?: string
  ): Observable<TaskResponse[]> {

    let params = new HttpParams();

    if (status) {
      params = params.set('status', status);
    }

    if (assigneeId) {
      params = params.set('assigneeId', assigneeId);
    }

    if (search?.trim()) {
      params = params.set('search', search.trim());
    }

    return this.http.get<TaskResponse[]>(
      this.tasksUrl,
      { params }
    );
  }

  getTaskById(id: number): Observable<TaskResponse> {
    return this.http.get<TaskResponse>(
      `${this.tasksUrl}/${id}`
    );
  }

  createTask(
    request: CreateTaskRequest
  ): Observable<TaskResponse> {
    return this.http.post<TaskResponse>(
      this.tasksUrl,
      request
    );
  }

  updateTask(
    id: number,
    request: UpdateTaskRequest
  ): Observable<TaskResponse> {
    return this.http.put<TaskResponse>(
      `${this.tasksUrl}/${id}`,
      request
    );
  }

  deleteTask(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.tasksUrl}/${id}`
    );
  }

  updateTaskStatus(
    id: number,
    request: UpdateTaskStatusRequest
  ): Observable<TaskResponse> {
    return this.http.patch<TaskResponse>(
      `${this.tasksUrl}/${id}/status`,
      request
    );
  }
}