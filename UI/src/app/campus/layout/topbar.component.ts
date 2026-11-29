import { ChangeDetectionStrategy, Component, Input, signal } from '@angular/core';
import { SessionUser } from '../core/models/campus.models';
import { ROLE_LABEL_KEY } from '../core/nav/navigation';
import { IconComponent } from '../ui/icon.component';
import { SearchFieldComponent } from '../ui/search-field.component';
import { TranslatePipe } from '../core/i18n/translate.pipe';

/**
 * The bar across the top of every page.
 *
 * It shows who is signed in and which institute they are working in. The
 * institute is not a picker: it comes from the access token, and showing it
 * here is how someone notices they are looking at the wrong one.
 */
@Component({
  selector: 'cmp-topbar',
  standalone: true,
  imports: [IconComponent, SearchFieldComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="bar">
      <div class="context">
        @if (user?.instituteName) {
          <span class="institute">{{ user?.instituteName }}</span>
        } @else {
          <span class="institute muted">{{ 'CI_TOPBAR_NO_INSTITUTE' | t }}</span>
        }
      </div>

      <div class="tools">
        <cmp-search-field [placeholder]="'CI_TOPBAR_SEARCH_PLACEHOLDER' | t" />

        <button type="button" class="icon-button" [attr.aria-label]="'CI_TOPBAR_NOTIFICATIONS' | t">
          <cmp-icon name="bell" [size]="18" />
        </button>

        <div class="account">
          <button
            type="button"
            class="avatar-button"
            (click)="menuOpen.set(!menuOpen())"
            [attr.aria-expanded]="menuOpen()"
            aria-haspopup="menu"
          >
            <span class="avatar" aria-hidden="true">{{ initials }}</span>
            <span class="who">
              <span class="name">{{ user?.name || ('CI_TOPBAR_NOT_SIGNED_IN' | t) }}</span>
              <span class="role">{{ roleLabelKey | t }}</span>
            </span>
            <cmp-icon name="chevron-down" [size]="15" />
          </button>

          @if (menuOpen()) {
            <div class="menu" role="menu">
              <p class="menu-head">
                <span class="menu-name">{{ user?.name }}</span>
                <span class="menu-email">{{ user?.email }}</span>
              </p>
              <button type="button" class="menu-item" role="menuitem">
                <cmp-icon name="logout" [size]="16" /> {{ 'CI_TOPBAR_SIGN_OUT' | t }}
              </button>
            </div>
          }
        </div>
      </div>
    </header>
  `,
  styles: [`
    .bar {
      display: flex; align-items: center; justify-content: space-between;
      gap: var(--cmp-s4);
      height: var(--cmp-topbar-h);
      padding: 0 var(--cmp-s5);
      background: var(--cmp-surface);
      border-bottom: 1px solid var(--cmp-border);
    }
    .institute { font: var(--cmp-body-strong); color: var(--cmp-text); }
    .institute.muted { color: var(--cmp-text-muted); font-weight: 400; }

    .tools { display: flex; align-items: center; gap: var(--cmp-s2); }

    .icon-button {
      display: grid; place-items: center;
      width: 34px; height: 34px;
      background: transparent; border: 1px solid transparent;
      border-radius: var(--cmp-r-md);
      color: var(--cmp-text-secondary);
    }
    .icon-button:hover { background: var(--neutral50); color: var(--cmp-text); }

    .account { position: relative; }
    .avatar-button {
      display: flex; align-items: center; gap: var(--cmp-s2);
      height: 38px; padding: 0 var(--cmp-s2);
      background: transparent; border: 1px solid transparent;
      border-radius: var(--cmp-r-md);
      color: var(--cmp-text);
    }
    .avatar-button:hover { background: var(--neutral50); }
    .avatar {
      display: grid; place-items: center;
      width: 28px; height: 28px; flex: none;
      border-radius: 50%;
      background: var(--primaryColor500);
      color: #fff;
      font: var(--cmp-caption);
    }
    .who { display: flex; flex-direction: column; align-items: flex-start; line-height: 1.1; }
    .name { font: var(--cmp-body-strong); }
    .role { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: none; letter-spacing: 0; }

    .menu {
      position: absolute; right: 0; top: calc(100% + 6px);
      min-width: 220px;
      background: var(--cmp-surface);
      border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-lg);
      box-shadow: var(--cmp-shadow-lg);
      padding: var(--cmp-s2);
      z-index: 20;
    }
    .menu-head {
      display: flex; flex-direction: column;
      padding: var(--cmp-s2) var(--cmp-s3) var(--cmp-s3);
      border-bottom: 1px solid var(--cmp-border-subtle);
      margin-bottom: var(--cmp-s2);
    }
    .menu-name { font: var(--cmp-body-strong); }
    .menu-email { font: var(--cmp-small); color: var(--cmp-text-muted); }
    .menu-item {
      display: flex; align-items: center; gap: var(--cmp-s2);
      width: 100%; height: 34px; padding: 0 var(--cmp-s3);
      background: transparent; border: 0; border-radius: var(--cmp-r-md);
      font: var(--cmp-body); color: var(--cmp-text); text-align: left;
    }
    .menu-item:hover { background: var(--neutral50); }

    /* The search box is the first thing to go when the bar runs out of room;
       the account block is not, because it says who you are signed in as. */
    @media (max-width: 900px) {
      cmp-search-field { display: none; }
      .who { display: none; }
    }
  `],
})
export class TopbarComponent {
  @Input() user: SessionUser | null = null;

  readonly menuOpen = signal(false);

  get initials(): string {
    const name = this.user?.name?.trim();
    if (!name) {
      return '?';
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.[0] ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (first + last).toUpperCase();
  }

  /** The label key for this user's role, or an empty key when nobody is signed in. */
  get roleLabelKey(): string {
    return this.user ? ROLE_LABEL_KEY[this.user.primaryRole] : '';
  }
}
