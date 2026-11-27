import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface ContentGenerationRequest {
  promptKey: string;
  entityTitle: string;
}

export interface ContentGenerationResponse {
  generatedText: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

/** Prompt keys for content generation */
export const PROMPT_KEYS = {
  DEPARTMENT_DESCRIPTION: 'department_description',
  EVENT_AGENDA: 'event_agenda'
} as const;

@Injectable({
  providedIn: 'root'
})
export class ContentGenerationService {
  private readonly apiUrl = `${environment.apiUrl}/content-generation`;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  /**
   * Generate content (e.g. department description or event agenda) from prompt template.
   * Replaces entity title in the prompt and returns text with bullet points.
   */
  generate(request: ContentGenerationRequest): Observable<string> {
    return this.http.post<ApiResponse<ContentGenerationResponse>>(
      `${this.apiUrl}/generate`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(res => (res?.response?.generatedText != null ? res.response.generatedText : '')),
      catchError(() => of(''))
    );
  }

  generateDepartmentDescription(departmentName: string): Observable<string> {
    return this.generate({
      promptKey: PROMPT_KEYS.DEPARTMENT_DESCRIPTION,
      entityTitle: departmentName
    });
  }

  generateEventAgenda(eventTitle: string): Observable<string> {
    return this.generate({
      promptKey: PROMPT_KEYS.EVENT_AGENDA,
      entityTitle: eventTitle
    });
  }
}
