import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { PromotionRequest, PromotionResult } from '../models/promotion.model';

@Injectable({
  providedIn: 'root'
})
export class PromotionService {
  private apiUrl = 'http://localhost:8081/campusIntellect/promotion';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  simulate(request: PromotionRequest): Observable<any> {
    return this.http.post(`${this.apiUrl}/simulate`, request, {
      headers: this.getHeaders()
    });
  }

  execute(request: PromotionRequest): Observable<any> {
    return this.http.post(`${this.apiUrl}/execute`, request, {
      headers: this.getHeaders()
    });
  }

  promoteManual(studentAcademicId: number, nextAcademicYearId: number): Observable<any> {
    return this.http.post(`${this.apiUrl}/manual/${studentAcademicId}/${nextAcademicYearId}`, {}, {
      headers: this.getHeaders()
    });
  }

  detain(studentAcademicId: number, remarks: string): Observable<any> {
    return this.http.put(`${this.apiUrl}/detain/${studentAcademicId}`, 
      { remarks }, 
      { headers: this.getHeaders() }
    );
  }

  rollback(academicYearId: number): Observable<any> {
    return this.http.post(`${this.apiUrl}/rollback/${academicYearId}`, {}, {
      headers: this.getHeaders()
    });
  }

  getResults(academicYearId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/results/${academicYearId}`, {
      headers: this.getHeaders()
    });
  }
}
