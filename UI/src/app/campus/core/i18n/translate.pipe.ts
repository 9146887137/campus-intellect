import { Pipe, PipeTransform, inject } from '@angular/core';
import { TranslationService } from './translation.service';

/**
 * Turns a label key into the text to show: {{ 'CI_NAV_STUDENTS' | t }}
 *
 * Deliberately impure. A pure pipe caches on its argument, and the argument
 * here is a key that never changes - so the labels would freeze on whatever
 * was in the dictionary during the first render, which is the English
 * fallbacks, and core's text would never appear.
 *
 * The cost is a lookup per label per change detection run, which is an object
 * property read. That is cheap enough to prefer over the alternative of
 * re-rendering the whole application when the dictionary arrives.
 */
@Pipe({
  name: 't',
  standalone: true,
  pure: false,
})
export class TranslatePipe implements PipeTransform {

  private readonly translations = inject(TranslationService);

  transform(key: string): string {
    return key ? this.translations.translate(key) : '';
  }
}
