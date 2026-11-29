import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { TranslationService } from '../i18n/translation.service';
import { ApiRequestError } from './api-request.error';

/**
 * The one place this application talks to campus-management.
 *
 * Every feature service goes through here rather than injecting HttpClient
 * itself, so the base URL, the query-string handling and the error message a
 * user eventually reads are defined once. A feature service says what it wants;
 * it does not say where the server is.
 */
@Injectable({ providedIn: 'root' })
export class CampusApiService {

  private readonly http = inject(HttpClient);
  private readonly translations = inject(TranslationService);
  private readonly baseUrl = environment.apiBaseUrl.replace(/\/+$/, '');

  /**
   * Reads a resource.
   *
   * @param path  path under the API base, with or without a leading slash
   * @param query values to send as the query string; null and undefined are
   *              dropped, so a caller can pass optional filters straight in
   */
  get<T>(path: string, query?: Record<string, string | number | boolean | null | undefined>): Observable<T> {
    return this.http
      .get<T>(this.url(path), { params: this.toParams(query) })
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error, path)));
  }

  /**
   * Reads a file rather than a record.
   *
   * <p>Through the same client as everything else, so the access token goes
   * with it. A file opened by putting its URL in a tab would arrive without
   * one and be refused.
   */
  getBlob(path: string): Observable<Blob> {
    return this.http
      .get(this.url(path), { responseType: 'blob' })
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error, path)));
  }

  /** Creates a resource. */
  post<T>(path: string, body: unknown): Observable<T> {
    return this.http
      .post<T>(this.url(path), body)
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error, path)));
  }

  /**
   * Replaces a resource.
   *
   * <p>Takes a query as well as a body, because a few endpoints carry the one
   * thing they change as a parameter - opening an intake, say - and the
   * alternative is a caller building the query string itself.
   */
  put<T>(path: string, body: unknown,
         query?: Record<string, string | number | boolean | null | undefined>): Observable<T> {
    return this.http
      .put<T>(this.url(path), body, { params: this.toParams(query) })
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error, path)));
  }

  /** Removes a resource. */
  delete<T>(path: string): Observable<T> {
    return this.http
      .delete<T>(this.url(path))
      .pipe(catchError((error: HttpErrorResponse) => this.toReadableError(error, path)));
  }

  private url(path: string): string {
    return `${this.baseUrl}/${path.replace(/^\/+/, '')}`;
  }

  private toParams(query?: Record<string, string | number | boolean | null | undefined>): HttpParams {
    let params = new HttpParams();
    if (!query) {
      return params;
    }
    for (const [key, value] of Object.entries(query)) {
      if (value !== null && value !== undefined && value !== '') {
        params = params.set(key, String(value));
      }
    }
    return params;
  }

  /**
   * Turns a failed response into something worth showing a person.
   *
   * The wording comes from campus-core like every other label, so an operator
   * can reword "could not reach the server" without a release. The two cases
   * that cannot - a 404 naming a path, and an unexpected status code - carry
   * detail only useful to whoever is debugging, and are left as they are.
   *
   * The raw HttpErrorResponse is no use on screen: it stringifies to
   * "Http failure response for http://...: 500 Internal Server Error". What a
   * user needs is which of the few things that actually go wrong has gone
   * wrong, so each case is named, and the server's own message is preferred
   * whenever it sent one.
   */
  private toReadableError(error: HttpErrorResponse, path: string): Observable<never> {
    const fromServer = typeof error.error?.message === 'string' ? error.error.message : null;

    let message: string;
    if (error.status === 0) {
      message = this.translations.translate('CI_ERROR_UNREACHABLE');
    } else if (error.status === 401) {
      message = this.translations.translate('CI_ERROR_UNAUTHORISED');
    } else if (error.status === 403) {
      message = this.translations.translate('CI_ERROR_FORBIDDEN');
    } else if (error.status === 404) {
      message = fromServer ?? `Not available yet: ${path}`;
    } else if (error.status >= 500) {
      message = fromServer ?? this.translations.translate('CI_ERROR_SERVER');
    } else {
      message = fromServer ?? `Request failed (${error.status}).`;
    }

    // An ApiRequestError, not a plain Error: a form has to know which fields
    // the server rejected, and that cannot be recovered from the message.
    const fields = this.toFieldErrors(error.error?.fields);
    const errorCode = typeof error.error?.errorCode === 'string' ? error.error.errorCode : '';

    return throwError(() => new ApiRequestError(message, error.status, errorCode, fields));
  }

  /**
   * The per-field messages, when the server sent any.
   *
   * Checked rather than trusted: this comes off the wire, and a malformed
   * body should leave the form with no field errors rather than throw while
   * rendering one.
   */
  private toFieldErrors(raw: unknown): Record<string, string> {
    if (!raw || typeof raw !== 'object') {
      return {};
    }
    const fields: Record<string, string> = {};
    for (const [key, value] of Object.entries(raw as Record<string, unknown>)) {
      if (typeof value === 'string') {
        fields[key] = value;
      }
    }
    return fields;
  }
}
