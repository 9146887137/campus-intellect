import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export type EntityType = 'EVENT' | 'NOTICE';

export interface Comment {
  id: number;
  entityType: string;
  entityId: number;
  commentText: string;
  authorId: number;
  authorDisplayName: string;
  createdTime: string;
}

export interface AddCommentRequest {
  commentText: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class CommentService {
  private apiUrl = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders() {
    return this.authService.getAuthHeaders();
  }

  addComment(entityType: EntityType, entityId: number, request: AddCommentRequest): Observable<Comment> {
    return this.http.post<ApiResponse<Comment>>(
      `${this.apiUrl}/comment/${entityType}/${entityId}`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  getComments(entityType: EntityType, entityId: number): Observable<Comment[]> {
    return this.http.get<ApiResponse<Comment[]>>(
      `${this.apiUrl}/comment/${entityType}/${entityId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(this.handleError)
    );
  }

  updateComment(id: number, request: AddCommentRequest): Observable<Comment> {
    return this.http.put<ApiResponse<Comment>>(
      `${this.apiUrl}/comment/${id}`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  deleteComment(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.apiUrl}/comment/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  private handleError(error: any) {
    const msg = error?.error?.msg || error?.message || 'An error occurred';
    return throwError(() => new Error(msg));
  }
}
