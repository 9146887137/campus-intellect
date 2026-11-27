import { Injectable } from '@angular/core';
import { Subject, Observable } from 'rxjs';

export interface Toast {
  id: number;
  message: string;
  type: 'success' | 'error';
  duration: number;
}

@Injectable({
  providedIn: 'root'
})
export class ToastService {
  private toastSubject = new Subject<Toast>();
  private toastId = 0;

  getToasts(): Observable<Toast> {
    return this.toastSubject.asObservable();
  }

  showSuccess(message: string, duration: number = 3000): void {
    this.toastSubject.next({
      id: this.toastId++,
      message: message || 'Operation completed successfully',
      type: 'success',
      duration
    });
  }

  showError(message: string, duration: number = 3000): void {
    this.toastSubject.next({
      id: this.toastId++,
      message: message || 'An error occurred. Please try again.',
      type: 'error',
      duration
    });
  }
}
