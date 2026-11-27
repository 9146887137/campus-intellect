import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { environment } from '../../environments/environment';

export interface EmergencySupportRequest {
  title: string;
  description?: string;
  emergencyType: string;
  category?: string;
  priority?: string;
  status?: string;
  latitude?: number;
  longitude?: number;
  locationAddress?: string;
  commentText?: string;
  dueDate?: string;
}

export interface EmergencySupport {
  id: number;
  uniqueId: string;
  institutionId: number;
  institutionName: string;
  studentId: number;
  studentName: string;
  studentIdCode: string;
  title: string;
  description?: string;
  emergencyType: string;
  category: string;
  priority: string;
  status: string;
  latitude?: number;
  longitude?: number;
  institutionLatitude?: number;
  institutionLongitude?: number;
  locationAddress?: string;
  mapLink?: string;
  commentText?: string;
  dueDate?: string;
  createdTime?: string;
  attachmentCount?: number;
  commentCount?: number;
  isOwner?: boolean;
}

interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({ providedIn: 'root' })
export class EmergencySupportService {
  private baseUrl = `${environment.apiUrl}/emergency-support`;

  constructor(private http: HttpClient) {}

  create(request: EmergencySupportRequest): Observable<EmergencySupport> {
    return this.http.post<ApiResponse<EmergencySupport>>(`${this.baseUrl}/create`, request).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to create support request';
        throw new Error(msg);
      })
    );
  }

  getAllByInstitution(institutionId: number, category?: string): Observable<EmergencySupport[]> {
    const url = category
      ? `${this.baseUrl}/institution/${institutionId}?category=${encodeURIComponent(category)}`
      : `${this.baseUrl}/institution/${institutionId}`;
    return this.http.get<ApiResponse<EmergencySupport[]>>(url).pipe(
      map(res => (res && res.response) ? res.response : []),
      catchError(() => of([]))
    );
  }

  getAllByStudent(studentId: number): Observable<EmergencySupport[]> {
    return this.http
      .get<ApiResponse<EmergencySupport[]>>(`${this.baseUrl}/student/${studentId}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  getById(id: number): Observable<EmergencySupport> {
    return this.http.get<ApiResponse<EmergencySupport>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.response),
      catchError(err => {
        throw new Error(err?.error?.msg || 'Failed to load support request');
      })
    );
  }

  updateStatus(id: number, status: string): Observable<EmergencySupport> {
    return this.http.post<ApiResponse<EmergencySupport>>(
      `${this.baseUrl}/${id}/status?status=${encodeURIComponent(status)}`,
      {}
    ).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to update status';
        throw new Error(msg);
      })
    );
  }
}
