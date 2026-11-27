import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { environment } from '../../environments/environment';

export interface DocumentRequest {
  studentId: number;
  documentType: string;
  remarks?: string;
}

export interface DocumentResponse {
  id: number;
  uniqueId: string;
  studentId: number;
  studentName: string;
  studentEmail: string;
  documentType: string;
  documentNumber: string;
  status: string;
  remarks?: string;
  filePath?: string;
  fileName?: string;
  generatedAt?: string;
  issuedAt?: string;
  hodId?: number;
  hodName?: string;
  hodApprovalReason?: string;
  hodApprovedAt?: string;
  createdTime?: string;
  modifiedTime?: string;
}

export interface DocumentApprovalRequest {
  documentId: number;
  reason: string;
  hodId?: number;
}

interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({ providedIn: 'root' })
export class DocumentService {
  private baseUrl = `${environment.apiUrl}/document`;

  constructor(private http: HttpClient) {}

  create(request: DocumentRequest): Observable<DocumentResponse> {
    return this.http.post<ApiResponse<DocumentResponse>>(`${this.baseUrl}/create`, request).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to create document request';
        throw new Error(msg);
      })
    );
  }

  getByStudentId(studentId: number): Observable<DocumentResponse[]> {
    return this.http
      .get<ApiResponse<DocumentResponse[]>>(`${this.baseUrl}/student/${studentId}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  getByInstitutionId(institutionId: number): Observable<DocumentResponse[]> {
    return this.http
      .get<ApiResponse<DocumentResponse[]>>(`${this.baseUrl}/institution/${institutionId}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  getByDepartmentId(departmentId: number): Observable<DocumentResponse[]> {
    return this.http
      .get<ApiResponse<DocumentResponse[]>>(`${this.baseUrl}/department/${departmentId}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  getByDepartmentIdAndStatus(departmentId: number, status: string): Observable<DocumentResponse[]> {
    return this.http
      .get<ApiResponse<DocumentResponse[]>>(`${this.baseUrl}/department/${departmentId}/status/${status}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  getByStatusAndInstitution(status: string, institutionId: number): Observable<DocumentResponse[]> {
    return this.http
      .get<ApiResponse<DocumentResponse[]>>(`${this.baseUrl}/status/${status}/institution/${institutionId}`)
      .pipe(
        map(res => res.response || []),
        catchError(() => of([]))
      );
  }

  approve(request: DocumentApprovalRequest): Observable<DocumentResponse> {
    return this.http.post<ApiResponse<DocumentResponse>>(`${this.baseUrl}/approve`, request).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to approve document';
        throw new Error(msg);
      })
    );
  }

  reject(request: DocumentApprovalRequest): Observable<DocumentResponse> {
    return this.http.post<ApiResponse<DocumentResponse>>(`${this.baseUrl}/reject`, request).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to reject document';
        throw new Error(msg);
      })
    );
  }

  markAsGenerated(documentId: number): Observable<DocumentResponse> {
    return this.http.post<ApiResponse<DocumentResponse>>(`${this.baseUrl}/generate/${documentId}`, {}).pipe(
      map(res => res.response),
      catchError(err => {
        const msg = err?.error?.msg || err?.message || 'Failed to publish document';
        throw new Error(msg);
      })
    );
  }

  getById(id: number): Observable<DocumentResponse> {
    return this.http.get<ApiResponse<DocumentResponse>>(`${this.baseUrl}/${id}`).pipe(
      map(res => res.response),
      catchError(err => {
        throw new Error(err?.error?.msg || err?.message || 'Failed to load document');
      })
    );
  }
}
