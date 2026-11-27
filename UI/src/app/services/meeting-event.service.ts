import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface TeacherGroupSimple {
  id: number;
  groupName: string;
  memberCount: number;
}

export interface MeetingEvent {
  id: number;
  title: string;
  description?: string;
  eventDate: string;
  startTime: string;
  endTime?: string;
  location: string;
  expectedAttendees?: number;
  status: string;
  institutionId: number;
  invitedTeacherGroups: TeacherGroupSimple[];
}

export interface CreateMeetingEventRequest {
  title: string;
  description?: string;
  eventDate: string;
  startTime: string;
  endTime?: string;
  location: string;
  expectedAttendees?: number;
  institutionId: number;
  teacherGroupIds: number[];
  publishNow: boolean;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class MeetingEventService {
  private apiUrl = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders() {
    return this.authService.getAuthHeaders();
  }

  create(request: CreateMeetingEventRequest): Observable<MeetingEvent> {
    return this.http.post<ApiResponse<MeetingEvent>>(
      `${this.apiUrl}/meeting-event/create`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  update(id: number, request: CreateMeetingEventRequest): Observable<MeetingEvent> {
    return this.http.put<ApiResponse<MeetingEvent>>(
      `${this.apiUrl}/meeting-event/${id}`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  getById(id: number): Observable<MeetingEvent> {
    return this.http.get<ApiResponse<MeetingEvent>>(
      `${this.apiUrl}/meeting-event/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  getAllByInstitution(institutionId: number): Observable<MeetingEvent[]> {
    return this.http.get<ApiResponse<MeetingEvent[]>>(
      `${this.apiUrl}/meeting-event/institution/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(this.handleError)
    );
  }

  getByDateRange(institutionId: number, startDate: string, endDate: string): Observable<MeetingEvent[]> {
    const params = { institutionId: institutionId.toString(), startDate, endDate };
    return this.http.get<ApiResponse<MeetingEvent[]>>(
      `${this.apiUrl}/meeting-event/calendar`,
      { params, headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(this.handleError)
    );
  }

  publish(id: number): Observable<MeetingEvent> {
    return this.http.post<ApiResponse<MeetingEvent>>(
      `${this.apiUrl}/meeting-event/${id}/publish`,
      {},
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  cancel(id: number): Observable<MeetingEvent> {
    return this.http.post<ApiResponse<MeetingEvent>>(
      `${this.apiUrl}/meeting-event/${id}/cancel`,
      {},
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(this.handleError)
    );
  }

  delete(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.apiUrl}/meeting-event/${id}`,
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
