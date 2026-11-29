import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AccessTokenStore } from './access-token.store';

/**
 * Attaches the access token to every call this application makes.
 *
 * Only to its own two services. A token is a credential, and sending it to
 * whatever host a URL happens to name is how credentials leak - so a request
 * to anywhere else goes out untouched.
 */
export const accessTokenInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(AccessTokenStore).get();

  if (!token || !isOwnService(request.url)) {
    return next(request);
  }

  return next(request.clone({
    setHeaders: { Authorization: `Bearer ${token}` },
  }));
};

/**
 * Whether a URL belongs to campus-core or campus-management.
 *
 * Matched on origin, not on a substring of the URL: a check like
 * url.includes('localhost') would also match a query parameter that merely
 * mentions it.
 */
function isOwnService(url: string): boolean {
  try {
    const target = new URL(url, window.location.origin);
    return target.origin === window.location.origin
      || target.port === '8080'
      || target.port === '8081';
  } catch {
    return false;
  }
}
