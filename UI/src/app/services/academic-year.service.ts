import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AcademicYear, AcademicYearRequest } from '../models/academic-year.model';

@Injectable({
  providedIn: 'root'
})
export class AcademicYearService {
  private apiUrl = 'http://localhost:8081/campusIntellect/academic-year';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  create(institutionId: number, data: AcademicYearRequest): Observable<any> {
    return this.http.post(`${this.apiUrl}/create/${institutionId}`, data, {
      headers: this.getHeaders()
    });
  }

  findById(id: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/${id}`, {
      headers: this.getHeaders()
    });
  }

  findAllByInstitution(institutionId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/institution/${institutionId}`, {
      headers: this.getHeaders()
    });
  }

  findCurrent(institutionId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/institution/${institutionId}/current`, {
      headers: this.getHeaders()
    });
  }

  findActive(institutionId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/institution/${institutionId}/active`, {
      headers: this.getHeaders()
    });
  }

  setAsCurrent(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/set-current`, {}, {
      headers: this.getHeaders()
    });
  }

  setAsActive(id: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/set-active`, {}, {
      headers: this.getHeaders()
    });
  }

  update(id: number, data: AcademicYearRequest): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/update`, data, {
      headers: this.getHeaders()
    });
  }

  delete(id: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/${id}`, {
      headers: this.getHeaders()
    });
  }

  findPendingPromotions(institutionId: number): Observable<any> {
    return this.http.get(`${this.apiUrl}/institution/${institutionId}/pending-promotions`, {
      headers: this.getHeaders()
    });
  }
}
