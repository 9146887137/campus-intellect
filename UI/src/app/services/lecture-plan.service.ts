import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface LectureSubtask {
  id?: number;
  sortOrder: number;
  title: string;
  description?: string;
  aiGenerated?: boolean;
}

export interface LecturePlan {
  id: number;
  title: string;
  description?: string;
  syllabusUnit?: string;
  lectureDate: string;
  startTime: string;
  endTime?: string;
  location: string;
  institutionId: number;
  classInfoId: number;
  classDisplayName?: string;
  subjectId: number;
  subjectName?: string;
  assignedTeacherId: number;
  assignedTeacherName?: string;
  publishStatus?: string;
  teacherResponse?: string;
  teacherQuery?: string;
  respondedAt?: string;
  subtasks?: LectureSubtask[];
}

export interface CreateLecturePlanRequest {
  title: string;
  description?: string;
  syllabusUnit?: string;
  lectureDate: string;
  startTime: string;
  endTime?: string;
  location: string;
  institutionId: number;
  classInfoId: number;
  subjectId: number;
  assignedTeacherId: number;
  publishNow: boolean;
  subtasks: LectureSubtask[];
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class LecturePlanService {
  private apiUrl = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private headers() {
    return this.authService.getAuthHeaders();
  }

  create(request: CreateLecturePlanRequest): Observable<LecturePlan> {
    return this.http
      .post<ApiResponse<LecturePlan>>(`${this.apiUrl}/lecture-plan/create`, request, { headers: this.headers() })
      .pipe(map((r) => r.response), catchError(this.handleError));
  }

  getCalendar(institutionId: number, startDate: string, endDate: string, classInfoId?: number | null): Observable<LecturePlan[]> {
    const params: Record<string, string> = {
      institutionId: String(institutionId),
      startDate,
      endDate
    };
    if (classInfoId != null) {
      params['classInfoId'] = String(classInfoId);
    }
    return this.http
      .get<ApiResponse<LecturePlan[]>>(`${this.apiUrl}/lecture-plan/calendar`, {
        params,
        headers: this.headers()
      })
      .pipe(map((r) => r.response || []), catchError(this.handleError));
  }

  getMyAssignments(startDate: string, endDate: string, classInfoId?: number | null): Observable<LecturePlan[]> {
    const params: Record<string, string> = { startDate, endDate };
    if (classInfoId != null) {
      params['classInfoId'] = String(classInfoId);
    }
    return this.http
      .get<ApiResponse<LecturePlan[]>>(`${this.apiUrl}/lecture-plan/my-assignments`, {
        params,
        headers: this.headers()
      })
      .pipe(map((r) => r.response || []), catchError(this.handleError));
  }

  teacherResponse(
    id: number,
    body: { responseStatus: 'ACCEPTED' | 'REJECTED' | 'QUERY_RAISED' | 'PENDING'; queryText?: string }
  ): Observable<LecturePlan> {
    return this.http
      .post<ApiResponse<LecturePlan>>(`${this.apiUrl}/lecture-plan/${id}/teacher-response`, body, {
        headers: this.headers()
      })
      .pipe(map((r) => r.response), catchError(this.handleError));
  }

  generateSubtasks(payload: {
    topic?: string;
    syllabusUnit?: string;
    subjectName?: string;
    objective?: string;
  }): Observable<LectureSubtask[]> {
    return this.http
      .post<ApiResponse<LectureSubtask[]>>(`${this.apiUrl}/lecture-plan/generate-subtasks`, payload, {
        headers: this.headers()
      })
      .pipe(map((r) => r.response || []), catchError(this.handleError));
  }

  private handleError(err: any) {
    const msg = err?.error?.msg || err?.message || 'Request failed';
    return throwError(() => new Error(msg));
  }
}
