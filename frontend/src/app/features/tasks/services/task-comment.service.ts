import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  API_CONFIG
} from '../../../core/config/api.config';

import {
  TaskCommentResponse
} from '../models/task-comment-response';

import {
  CreateTaskCommentRequest
} from '../models/create-task-comment-request';

@Injectable({
  providedIn: 'root'
})
export class TaskCommentService {

  private readonly http = inject(HttpClient);

  private readonly tasksUrl =
    `${API_CONFIG.baseUrl}/tasks`;

  getComments(
    taskId: number
  ): Observable<TaskCommentResponse[]> {

    return this.http.get<TaskCommentResponse[]>(
      `${this.tasksUrl}/${taskId}/comments`
    );
  }

  createComment(
    taskId: number,
    request: CreateTaskCommentRequest
  ): Observable<TaskCommentResponse> {

    return this.http.post<TaskCommentResponse>(
      `${this.tasksUrl}/${taskId}/comments`,
      request
    );
  }
}