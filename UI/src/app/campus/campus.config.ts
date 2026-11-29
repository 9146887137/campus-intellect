import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { CAMPUS_ROUTES } from './campus.routes';
import { accessTokenInterceptor } from './core/api/access-token.interceptor';

/**
 * How the application is assembled.
 *
 * withFetch uses the platform's fetch rather than XHR, which is what lets a
 * request be aborted when a page is navigated away from mid-load.
 *
 * withComponentInputBinding passes route parameters straight into a component's
 * inputs, so a detail page declares what it needs instead of reading the
 * ActivatedRoute snapshot itself.
 *
 * scrollPositionRestoration puts a list back where it was when someone comes
 * back from a detail page; without it every Back lands at the top.
 */
export const campusAppConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideHttpClient(withFetch(), withInterceptors([accessTokenInterceptor])),
    provideRouter(
      CAMPUS_ROUTES,
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: 'enabled', anchorScrolling: 'enabled' }),
    ),
  ],
};
