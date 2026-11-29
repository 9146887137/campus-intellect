import { ChangeDetectionStrategy, Component, Input, OnInit, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { IconComponent } from './icon.component';

/**
 * A place, shown on a map.
 *
 * <p>Google's keyless embed, which takes a query - coordinates where somebody has resolved
 * them, the written address where nobody has - and draws the map inside an iframe. No API key,
 * no script to load, nothing to configure before a developer can see it work.
 *
 * <p>The map is loaded lazily and only when the page asks for one. It is a third party, and a
 * page that shows where somebody lives should not tell Google about it before a reader has
 * scrolled far enough to look. Switch it off with {@code interactive=false} and the component
 * falls back to the address and a link, which is also what happens on a machine with no
 * internet: the words are the information, the map is the convenience.
 *
 * <p>Clicking the map opens the full map view in a new tab, which is what a reader wants from
 * a small embedded one.
 */
@Component({
  selector: 'cmp-map-preview',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <figure class="map">
      @if (interactive && !failed()) {
        <iframe
          [src]="embedUrl"
          [title]="title || query"
          loading="lazy"
          referrerpolicy="no-referrer-when-downgrade"
          (error)="failed.set(true)"
        ></iframe>
      } @else {
        <div class="unavailable">
          <cmp-icon name="buildings-bold" [size]="18" />
          <span>{{ query }}</span>
        </div>
      }

      <figcaption>
        <a [href]="externalUrl()" target="_blank" rel="noopener noreferrer">
          <cmp-icon name="chevron-right" [size]="13" />
          {{ openLabel }}
        </a>
      </figcaption>
    </figure>
  `,
  styles: [`
    :host { display: block; }
    .map {
      margin: 0;
      border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-md);
      overflow: hidden;
      background: var(--cmp-surface-sunken);
    }
    iframe {
      display: block;
      width: 100%;
      height: 132px;
      border: 0;
    }
    /* Shown instead of the map where it cannot be drawn - no internet, or the
       embed switched off - so the place is still legible. */
    .unavailable {
      display: flex; align-items: center; gap: var(--cmp-s2);
      min-height: 72px; padding: var(--cmp-s3);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
    figcaption { padding: var(--cmp-s2) var(--cmp-s3); border-top: 1px solid var(--cmp-border-subtle); }
    figcaption a {
      display: inline-flex; align-items: center; gap: var(--cmp-s1);
      font: var(--cmp-caption); color: var(--primaryColor500); text-decoration: none;
    }
    figcaption a:hover { text-decoration: underline; }
  `],
})
export class MapPreviewComponent implements OnInit {

  /**
   * What to show: either "latitude,longitude" or an address.
   *
   * Coordinates are exact; an address is what somebody would type themselves,
   * and Google resolves it the same way.
   */
  @Input({ required: true }) query = '';

  /** The label on the link under the map. */
  @Input() openLabel = 'Open in Google Maps';

  /** Read out instead of the map by a screen reader. */
  @Input() title = '';

  /** False draws the address and the link without loading anything from Google. */
  @Input() interactive = true;

  private readonly sanitizer = inject(DomSanitizer);

  /** Set when the embed could not be loaded; the address stands in. */
  readonly failed = signal(false);

  /**
   * The embed, marked safe for an iframe.
   *
   * <p>Angular blocks a bound iframe source unless it is explicitly trusted, which is the
   * right default. What is trusted here is a Google Maps URL this component built itself,
   * with the caller's text escaped into the query - never a URL from a response.
   *
   * <p>Built once rather than on every change detection run: a new object each time would be
   * a new source each time, and the iframe would reload the map continuously.
   */
  embedUrl!: SafeResourceUrl;

  ngOnInit(): void {
    this.embedUrl = this.sanitizer.bypassSecurityTrustResourceUrl(
      `https://maps.google.com/maps?q=${encodeURIComponent(this.query)}&z=15&output=embed`);
  }

  /** The full map, for the link. */
  externalUrl(): string {
    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(this.query)}`;
  }
}
