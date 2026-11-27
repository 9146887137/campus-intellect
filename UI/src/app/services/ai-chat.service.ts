import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface AiChatResponse {
  message: string;
  templateRoute: string;
  action?: {
    templateRoute: string;
    entity: string;
    intent: string;
    description: string;
    bindingData?: any;
  };
}

export interface LectureAssistantResponse {
  message: string;
  templateRoute?: string;
  subjectName?: string;
  description?: string;
  subtasks?: string[];
  suggestedTeacherId?: number | null;
  suggestedTeacherName?: string | null;
  titleSuggestion?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AiChatService {
  private apiUrl = `${environment.apiUrl}/ai`;
  private responseSubject = new Subject<AiChatResponse>();

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  /** Send prompt via REST API */
  sendPrompt(text: string): Observable<AiChatResponse> {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json'
    };
    const token = this.authService.getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    return this.http.post<AiChatResponse>(`${this.apiUrl}/prompt`, { text }, { headers });
  }

  /** Observable for WebSocket responses (when using WebSocket) */
  get response$(): Observable<AiChatResponse> {
    return this.responseSubject.asObservable();
  }

  emitResponse(response: AiChatResponse): void {
    this.responseSubject.next(response);
  }

  generateLectureAssistant(payload: {
    topic?: string;
    objective?: string;
    subjectId?: number | null;
    classId?: number | null;
  }): Observable<LectureAssistantResponse> {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json'
    };
    const token = this.authService.getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    return this.http.post<LectureAssistantResponse>(`${this.apiUrl}/lecture-assistant`, payload, { headers });
  }
}
