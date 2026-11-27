import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface StudentQrResponse {
  qrPayload: string;
  studentId: number;
  date: string;
  studentName: string;
}

export interface SessionQrResponse {
  qrPayload: string;
  sessionId: number;
  sessionName: string;
  date: string;
}

export interface AttendanceSession {
  id: number;
  name: string;
  description?: string;
  locationCode?: string;
  institutionId: number;
  classId?: number;
  className?: string;
}

export interface AttendanceReport {
  id?: number;
  studentId: number;
  studentName?: string;
  studentRollNo?: string;
  attendanceDate?: string;
  checkInTime?: string;
  checkOutTime?: string;
  sessionId?: number;
  sessionName?: string;
  scanMethod?: string;
  mlFlagged?: boolean;
  mlAnomalyScore?: number;
}

export interface AttendanceCheckInRequest {
  qrPayload: string;
  studentId: number;
  scanMethod: 'STUDENT_SCAN' | 'STAFF_SCAN';
  deviceInfo?: string;
  otp?: string;
}

interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class AttendanceService {
  private baseUrl = `${environment.apiUrl}/attendance`;

  constructor(
    private http: HttpClient,
    private auth: AuthService
  ) {}

  private getHeaders(): { [key: string]: string } {
    const token = this.auth.getToken();
    return token ? { Authorization: `Bearer ${token}` } : {};
  }

  getStudentDailyQr(studentId: number): Observable<StudentQrResponse> {
    return this.http.get<ApiResponse<StudentQrResponse>>(
      `${this.baseUrl}/student/${studentId}/qr`,
      { headers: this.getHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(err => { throw err; })
    );
  }

  getSession(sessionId: number): Observable<AttendanceSession> {
    return this.http.get<ApiResponse<AttendanceSession>>(
      `${this.baseUrl}/session/${sessionId}`,
      { headers: this.getHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(err => { throw err; })
    );
  }

  getSessionDailyQr(sessionId: number): Observable<SessionQrResponse> {
    return this.http.get<ApiResponse<SessionQrResponse>>(
      `${this.baseUrl}/session/${sessionId}/qr`,
      { headers: this.getHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(err => { throw err; })
    );
  }

  getSessions(institutionId: number): Observable<AttendanceSession[]> {
    return this.http.get<ApiResponse<AttendanceSession[]>>(
      `${this.baseUrl}/sessions`,
      { params: { institutionId: String(institutionId) }, headers: this.getHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(() => of([]))
    );
  }

  createSession(data: { name: string; description?: string; locationCode?: string; institutionId: number; classId?: number }): Observable<AttendanceSession> {
    return this.http.post<ApiResponse<AttendanceSession>>(
      `${this.baseUrl}/sessions`,
      data,
      { headers: this.getHeaders() }
    ).pipe(
      map(res => res.response),
      catchError(err => { throw err; })
    );
  }

  sendOtp(studentId: number): Observable<void> {
    return this.http.post<ApiResponse<void>>(
      `${this.baseUrl}/send-otp`,
      { studentId },
      { headers: this.getHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(err => { throw err; })
    );
  }

  checkIn(request: AttendanceCheckInRequest): Observable<void> {
    return this.http.post<ApiResponse<void>>(
      `${this.baseUrl}/check-in`,
      request,
      { headers: this.getHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(err => { throw err; })
    );
  }

  getStudentReport(studentId: number, start: string, end: string): Observable<AttendanceReport[]> {
    return this.http.get<ApiResponse<AttendanceReport[]>>(
      `${this.baseUrl}/report/student/${studentId}`,
      { params: { start, end }, headers: this.getHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(err => { throw err; })
    );
  }

  getSessionReport(sessionId: number, date: string): Observable<AttendanceReport[]> {
    return this.http.get<ApiResponse<AttendanceReport[]>>(
      `${this.baseUrl}/report/session/${sessionId}`,
      { params: { date }, headers: this.getHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(err => { throw err; })
    );
  }

  /** Get daily attendance counts for institution in date range (for monthly charts) */
  getMonthlyAttendance(institutionId: number, start: string, end: string): Observable<DailyAttendanceCount[]> {
    return this.http.get<ApiResponse<DailyAttendanceCount[]>>(
      `${this.baseUrl}/report/monthly`,
      { params: { institutionId: String(institutionId), start, end }, headers: this.getHeaders() }
    ).pipe(
      map(res => res.response || []),
      catchError(() => of([]))
    );
  }
}

export interface DailyAttendanceCount {
  date: string;
  count: number;
}
