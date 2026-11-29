import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { TranslationService } from '../i18n/translation.service';

/**
 * Talks to campus-core, the central user service.
 *
 * Kept apart from {@link CampusApiService} because the two are different
 * services at different addresses with different owners: core answers who
 * somebody is and what they may do, campus-management answers everything about
 * the institute's day-to-day running. Folding them into one client would hide
 * which service an outage is in.
 */
@Injectable({ providedIn: 'root' })
export class CoreApiService {

  private readonly http = inject(HttpClient);
  private readonly translations = inject(TranslationService);
  private readonly baseUrl = environment.coreApiBaseUrl.replace(/\/+$/, '');

  get<T>(path: string): Observable<T> {
    return this.http
      .get<T>(`${this.baseUrl}/${path.replace(/^\/+/, '')}`)
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error)));
  }

  private toReadableError(error: HttpErrorResponse): Observable<never> {
    let message: string;
    if (error.status === 0) {
      message = this.translations.translate('CI_ERROR_CORE_UNREACHABLE');
    } else if (error.status === 401) {
      message = this.translations.translate('CI_ERROR_UNAUTHORISED');
    } else if (error.status === 403) {
      message = this.translations.translate('CI_ERROR_FORBIDDEN');
    } else {
      message = typeof error.error?.message === 'string'
        ? error.error.message
        : `campus-core returned ${error.status}.`;
    }
    return throwError(() => new Error(message));
  }
}
