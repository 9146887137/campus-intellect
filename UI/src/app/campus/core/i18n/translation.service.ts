import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { TRANSLATION_APP_NAME, TRANSLATION_DEFAULTS } from './translation.keys';

/** The shape campus-core returns: one bag of labels per application name. */
type MultiLingualResponse = Record<string, Record<string, string>>;

/**
 * The words on screen, fetched from campus-core.
 *
 * Core owns every label in the product, so changing wording - or adding a
 * language - is a row in MULTILINGUAL_CONFIGURATION, not a release of this
 * application. The dictionary is loaded once at start-up and held in memory;
 * labels are read on every render and must not cost a request.
 *
 * When a key is missing, the English in translation.keys.ts is used. That is a
 * deliberate fallback rather than a failure: a screen reading
 * "CI_NAV_STUDENTS" helps nobody, and the key is still visible in the console
 * warning so it gets added.
 */
@Injectable({ providedIn: 'root' })
export class TranslationService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.coreApiBaseUrl.replace(/\/+$/, '');

  private readonly dictionary = signal<Record<string, string>>({});
  private readonly ready = signal(false);

  /** Whether core's labels have arrived. False means the fallbacks are showing. */
  readonly loaded = this.ready.asReadonly();

  /** Keys already reported missing, so the console carries one line each. */
  private readonly reportedMissing = new Set<string>();

  /**
   * Loads the labels for a language.
   *
   * Resolves either way. A failure leaves the dictionary empty and the
   * interface on its English fallbacks, which is the right outcome: the
   * application is usable, and the reason is in the console rather than on a
   * blocking error screen.
   *
   * @param language the language code to load, as stored in LANGUAGE_TYPE
   */
  load(language = 'en'): Observable<boolean> {
    const body = {
      filters: [
        {
          labelType: 'appName',
          operation: 'IN',
          value: [TRANSLATION_APP_NAME],
          datatype: 'String',
        },
        {
          labelType: 'languageType',
          operation: 'EQUALS',
          value: language,
          datatype: 'String',
        },
      ],
      projection: null,
      lLimit: null,
      uLimit: null,
    };

    return this.http
      .post<MultiLingualResponse>(
        `${this.baseUrl}/base/util/rest/MultiLingualConfiguration/getMultiLingualData`,
        body,
      )
      .pipe(
        map((response) => this.flatten(response)),
        tap((labels) => {
          this.dictionary.set(labels);
          this.ready.set(true);
        }),
        map(() => true),
        catchError((error: unknown) => {
          console.warn(
            'Campus Intellect: could not load labels from campus-core; falling back to built-in English.',
            error,
          );
          this.ready.set(false);
          return of(false);
        }),
      );
  }

  /**
   * The text for a key.
   *
   * @param key one of the keys in TRANSLATION_DEFAULTS
   * @returns core's text, else the built-in English, else the key itself
   */
  translate(key: string): string {
    const fromCore = this.dictionary()[key];
    if (fromCore) {
      return fromCore;
    }

    const fallback = TRANSLATION_DEFAULTS[key];
    if (fallback) {
      if (this.ready() && !this.reportedMissing.has(key)) {
        this.reportedMissing.add(key);
        console.warn(`Campus Intellect: campus-core has no label for ${key}; using the built-in English.`);
      }
      return fallback;
    }

    // Neither core nor this application knows the key. Showing it is the only
    // honest option, and it names exactly what has to be added.
    return key;
  }

  /**
   * Flattens core's per-application response into one dictionary.
   *
   * Core groups by application name because one call can ask for several. This
   * application asks for its own only, so the grouping is of no use here and
   * is folded away at the edge rather than carried through the interface.
   */
  private flatten(response: MultiLingualResponse): Record<string, string> {
    const labels: Record<string, string> = {};
    if (!response) {
      return labels;
    }
    for (const appLabels of Object.values(response)) {
      if (!appLabels) {
        continue;
      }
      for (const [key, value] of Object.entries(appLabels)) {
        labels[key] = value;
      }
    }
    return labels;
  }
}
