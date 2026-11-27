import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface Notification {
  id: number;
  title: string;
  message: string;
  type: 'STUDENT' | 'HOD' | 'ADMIN' | 'PROFESSOR' | 'ALL';
  status: 'READ' | 'UNREAD';
  institutionId?: number;
  userId?: number;
  readAt?: string;
  actionUrl?: string;
  createdTime?: string;
}

export interface NotificationRequest {
  title: string;
  message?: string;
  type: 'STUDENT' | 'HOD' | 'ADMIN' | 'PROFESSOR' | 'ALL';
  institutionId?: number;
  userId?: number;
  actionUrl?: string;
}

export interface OverdueFeeNotificationRequest {
  studentId: number;
  institutionId: number;
  feeType?: string;
  feeName?: string;
  dueAmount?: number;
  dueDate?: string;
  daysOverdue?: number;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class NotificationService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  getAllByUserId(userId: number): Observable<Notification[]> {
    return this.http.get<ApiResponse<Notification[]>>(
      `${this.API_BASE_URL}/notification/user/${userId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  getUnreadByUserId(userId: number): Observable<Notification[]> {
    return this.http.get<ApiResponse<Notification[]>>(
      `${this.API_BASE_URL}/notification/user/${userId}/unread`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  getUnreadCount(userId: number): Observable<number> {
    return this.http.get<ApiResponse<number>>(
      `${this.API_BASE_URL}/notification/user/${userId}/unread-count`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || 0),
      catchError(this.handleError)
    );
  }

  markAsRead(id: number): Observable<Notification> {
    return this.http.put<ApiResponse<Notification>>(
      `${this.API_BASE_URL}/notification/read/${id}`,
      {},
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  create(notification: NotificationRequest): Observable<Notification> {
    return this.http.post<ApiResponse<Notification>>(
      `${this.API_BASE_URL}/notification/create`,
      notification,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  notifyStudentOverdueFee(request: OverdueFeeNotificationRequest): Observable<Notification> {
    return this.http.post<ApiResponse<Notification>>(
      `${this.API_BASE_URL}/notification/notify-student-overdue-fee`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  delete(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/notification/delete/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  private handleError(error: HttpErrorResponse) {
    let errorMessage = 'An unknown error occurred!';
    if (error.error instanceof ErrorEvent) {
      errorMessage = `Error: ${error.error.message}`;
    } else {
      if (error.status === 403 || error.status === 401) {
        errorMessage = 'Authentication failed. Please log in again.';
      } else if (error.error && error.error.msg) {
        errorMessage = error.error.msg;
      } else {
        errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
      }
    }
    console.error(errorMessage);
    return throwError(() => new Error(errorMessage));
  }
}
