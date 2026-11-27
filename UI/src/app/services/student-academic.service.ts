import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { StudentAcademic, StudentAcademicRequest, PromotionStatus } from '../models/student-academic.model';

@Injectable({
  providedIn: 'root'
})
export class StudentAcademicService {
  private apiUrl = 'http://localhost:8081/campusIntellect/student-academic';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  create(data: StudentAcademicRequest): Observable<any> {
    return this.http.post(`${this.apiUrl}/create`, data, {
      headers: this.getHeaders()
    });
  }

  findById(id: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/${id}`, {
      headers: this.getHeaders()
    });
  }

  findByStudentId(studentId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/student/${studentId}`, {
      headers: this.getHeaders()
    });
  }

  findCurrentByStudentId(studentId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/student/${studentId}/current`, {
      headers: this.getHeaders()
    });
  }

  findByStudentAndAcademicYear(studentId: number, academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/student/${studentId}/year/${academicYearId}`, {
      headers: this.getHeaders()
    });
  }

  findByAcademicYear(academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/academic-year/${academicYearId}`, {
      headers: this.getHeaders()
    });
  }

  findByDepartmentAndYear(departmentId: number, academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/department/${departmentId}/year/${academicYearId}`, {
      headers: this.getHeaders()
    });
  }

  update(id: number, data: Partial<StudentAcademicRequest>): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/update`, data, {
      headers: this.getHeaders()
    });
  }

  updatePerformance(id: number, data: Partial<StudentAcademic>): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/update-performance`, data, {
      headers: this.getHeaders()
    });
  }

  findEligibleForPromotion(academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/eligible-for-promotion/${academicYearId}`, {
      headers: this.getHeaders()
    });
  }

  findByPromotionStatus(academicYearId: number, status: PromotionStatus): Observable<any> {
    return this.http.get(`${this.apiUrl}/academic-year/${academicYearId}/status/${status}`, {
      headers: this.getHeaders()
    });
  }

  findDetainedStudents(academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/academic-year/${academicYearId}/detained`, {
      headers: this.getHeaders()
    });
  }

  findGraduatedStudents(academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/academic-year/${academicYearId}/graduated`, {
      headers: this.getHeaders()
    });
  }

  delete(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/${id}`, {
      headers: this.getHeaders()
    });
  }
}
