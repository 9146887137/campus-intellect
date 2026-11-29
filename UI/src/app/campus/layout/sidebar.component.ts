import { ChangeDetectionStrategy, Component, Input, OnInit, inject, output, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { filter } from 'rxjs';
import { NavNode } from '../core/nav/navigation';
import { TranslatePipe } from '../core/i18n/translate.pipe';
import { IconComponent } from '../ui/icon.component';

/**
 * The navy navigation rail: groups that open onto pages.
 *
 * A parent is not a link. Clicking it opens or closes its children, and the
 * route only changes when a child is clicked - so a click never takes you
 * somewhere you did not choose.
 *
 * Exactly one group is open at a time, and the group containing the current
 * page opens itself. With twelve groups and forty pages, leaving them all open
 * means scrolling to find anything; leaving them all closed means two clicks
 * to reach everywhere. Opening the one you are in is the middle of those.
 *
 * Collapsed, the rail keeps the group icons and drops the labels. Children are
 * unreachable in that state by design: a flyout menu on hover is a different
 * interaction, and a rail narrow enough to need one is a rail you expand.
 */
@Component({
  selector: 'cmp-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, IconComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <nav class="rail" [class.collapsed]="collapsed" [attr.aria-label]="'CI_NAV_SECTIONS' | t">
      <div class="brand">
        <span class="mark" aria-hidden="true">CI</span>
        @if (!collapsed) { <span class="word">{{ 'CI_APP_NAME' | t }}</span> }
      </div>

      <ul class="groups">
        @for (group of groups; track group.path) {
          <li class="group" [class.open]="isOpen(group)">
            <button
              type="button"
              class="group-head"
              [class.current]="isCurrent(group)"
              [attr.title]="collapsed ? (group.label | t) : null"
              [attr.aria-expanded]="collapsed ? null : isOpen(group)"
              (click)="toggle(group)"
            >
              <cmp-icon [name]="group.icon" [size]="18" />
              @if (!collapsed) {
                <span class="label">{{ group.label | t }}</span>
                <cmp-icon class="chevron" [name]="isOpen(group) ? 'chevron-down' : 'chevron-right'" [size]="14" />
              }
            </button>

            @if (!collapsed && isOpen(group)) {
              <ul class="pages">
                @for (page of group.children ?? []; track page.path) {
                  <li>
                    <a [routerLink]="['/', group.path, page.path]" routerLinkActive="active">
                      <cmp-icon [name]="page.icon" [size]="15" />
                      <span>{{ page.label | t }}</span>
                    </a>
                  </li>
                }
              </ul>
            }
          </li>
        }
      </ul>

      <button
        type="button"
        class="collapse"
        (click)="toggleCollapse.emit()"
        [attr.aria-label]="(collapsed ? 'CI_NAV_EXPAND_ARIA' : 'CI_NAV_COLLAPSE_ARIA') | t"
      >
        <cmp-icon [name]="collapsed ? 'chevron-right' : 'chevron-left'" [size]="16" />
        @if (!collapsed) { <span>{{ 'CI_NAV_COLLAPSE' | t }}</span> }
      </button>
    </nav>
  `,
  styles: [`
    .rail {
      display: flex;
      flex-direction: column;
      width: var(--cmp-sidebar-w);
      height: 100vh;
      background: var(--cmp-sidebar-bg);
      color: var(--cmp-sidebar-text);
      transition: width var(--cmp-normal) var(--cmp-ease);
    }
    .rail.collapsed { width: var(--cmp-sidebar-collapsed-w); }

    .brand {
      display: flex; align-items: center; gap: var(--cmp-s3);
      height: var(--cmp-topbar-h);
      padding: 0 var(--cmp-s4);
      flex: none;
      border-bottom: 1px solid rgba(255, 255, 255, .10);
    }
    .mark {
      display: grid; place-items: center;
      width: 28px; height: 28px; flex: none;
      border-radius: var(--cmp-r-md);
      background: var(--accentColor500);
      color: #fff;
      font: var(--cmp-caption);
      letter-spacing: .04em;
    }
    .word { font: var(--cmp-body-strong); color: #fff; white-space: nowrap; }

    .groups {
      list-style: none; margin: var(--cmp-s2) 0 0; padding: 0 var(--cmp-s2);
      flex: 1; overflow-y: auto;
    }
    .group { margin-bottom: 1px; }

    .group-head {
      display: flex; align-items: center; gap: var(--cmp-s3);
      width: 100%; height: 36px; padding: 0 var(--cmp-s3);
      background: transparent; border: 0; border-radius: var(--cmp-r-md);
      color: inherit; font: var(--cmp-body); text-align: left;
      white-space: nowrap;
    }
    .group-head:hover { background: var(--cmp-sidebar-hover-bg); color: var(--cmp-sidebar-text-active); }
    /* The group you are in stays marked while it is open, so the rail still
       answers "where am I" when the page itself is scrolled away. */
    .group-head.current { color: var(--cmp-sidebar-text-active); font-weight: 500; }
    .label { flex: 1; }
    .chevron { opacity: .65; }
    .rail.collapsed .group-head { justify-content: center; padding: 0; }

    .pages { list-style: none; margin: 2px 0 var(--cmp-s2); padding: 0; }
    .pages a {
      display: flex;
      align-items: center;
      gap: var(--cmp-s2);
      /* Indented so the page icons line up under the group's label rather
         than under its icon: the two columns of icons would otherwise read as
         one flat list. */
      padding: 7px var(--cmp-s3) 7px 20px;
      border-radius: var(--cmp-r-md);
      color: inherit; text-decoration: none;
      font: var(--cmp-small);
    }
    .pages cmp-icon { flex: none; opacity: .8; }
    .pages a.active cmp-icon { opacity: 1; }
    .pages a:hover { background: var(--cmp-sidebar-hover-bg); color: var(--cmp-sidebar-text-active); }
    .pages a.active {
      background: var(--cmp-sidebar-active-bg);
      color: var(--cmp-sidebar-text-active);
      font-weight: 500;
    }

    .collapse {
      display: flex; align-items: center; gap: var(--cmp-s2);
      height: 40px; margin: var(--cmp-s2); padding: 0 var(--cmp-s3);
      background: transparent; border: 0; border-radius: var(--cmp-r-md);
      color: inherit; font: var(--cmp-small);
      flex: none;
    }
    .collapse:hover { background: var(--cmp-sidebar-hover-bg); color: #fff; }
    .rail.collapsed .collapse { justify-content: center; padding: 0; }

    @media (prefers-reduced-motion: reduce) {
      .rail { transition: none; }
    }
  `],
})
export class SidebarComponent implements OnInit {

  @Input({ required: true }) groups: NavNode[] = [];
  @Input() collapsed = false;

  /** The collapse button was pressed. */
  readonly toggleCollapse = output<void>();

  private readonly router = inject(Router);

  /** The group currently expanded, by path. At most one. */
  private readonly openGroup = signal<string | null>(null);

  /** The group the current route belongs to. */
  private readonly currentGroup = signal<string | null>(null);

  ngOnInit(): void {
    this.syncToUrl(this.router.url);
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => this.syncToUrl(event.urlAfterRedirects));
  }

  isOpen(group: NavNode): boolean {
    return this.openGroup() === group.path;
  }

  isCurrent(group: NavNode): boolean {
    return this.currentGroup() === group.path;
  }

  /** Opens a group, or closes it if it was already open. */
  toggle(group: NavNode): void {
    this.openGroup.set(this.isOpen(group) ? null : group.path);
  }

  /**
   * Opens the group holding the page just navigated to.
   *
   * Matched on the first path segment, which is the group by construction, so
   * arriving by a deep link or the browser's Back button leaves the rail
   * showing where you are rather than closed.
   */
  private syncToUrl(url: string): void {
    const first = url.split('?')[0].split('/').filter(Boolean)[0] ?? null;
    this.currentGroup.set(first);
    if (first) {
      this.openGroup.set(first);
    }
  }
}
