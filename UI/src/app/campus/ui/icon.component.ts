import { NgSwitch, NgSwitchCase, NgSwitchDefault } from '@angular/common';
import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

/**
 * The icon set, drawn inline.
 *
 * Inline paths rather than an icon font: a font fetched from a CDN leaves
 * every icon a blank box until it arrives, and this application has to work on
 * a machine with no internet access.
 *
 * The names are the campus-core shell's own icomoon class names. That is
 * deliberate and is what lets the navigation tree carry one icon name that
 * works in both places - drawn from here when this application runs on its
 * own, and from the shell's font when the shell draws the rail around it.
 * A name the shell's font defines but this set does not falls back to a dot,
 * never to nothing.
 */
@Component({
  selector: 'cmp-icon',
  standalone: true,
  imports: [NgSwitch, NgSwitchCase, NgSwitchDefault],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg
      [attr.width]="size"
      [attr.height]="size"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.7"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <ng-container [ngSwitch]="name">
        <!-- Application chrome -->
        <g *ngSwitchCase="'home'"><path d="M3 10.5 12 3l9 7.5" /><path d="M5 9.5V21h14V9.5" /></g>
        <g *ngSwitchCase="'search'"><circle cx="11" cy="11" r="6.5" /><path d="m20 20-3.6-3.6" /></g>
        <g *ngSwitchCase="'bell'"><path d="M18 9a6 6 0 1 0-12 0c0 5-2 6-2 6h16s-2-1-2-6" /><path d="M10.5 20a2 2 0 0 0 3 0" /></g>
        <g *ngSwitchCase="'chevron-down'"><path d="m6 9 6 6 6-6" /></g>
        <g *ngSwitchCase="'chevron-right'"><path d="m9 6 6 6-6 6" /></g>
        <g *ngSwitchCase="'chevron-left'"><path d="m15 6-6 6 6 6" /></g>
        <g *ngSwitchCase="'plus'"><path d="M12 5v14M5 12h14" /></g>
        <g *ngSwitchCase="'folder-open'"><path d="M3 8.5V19h18l-2.2-7.5H6.6L4.4 19" /><path d="M3 8.5V6a1 1 0 0 1 1-1h5l2 2.2h6a1 1 0 0 1 1 1v3.3" /></g>
        <g *ngSwitchCase="'dots-three-vertical-bold'"><circle cx="12" cy="5.2" r="1.45" fill="currentColor" stroke="none" /><circle cx="12" cy="12" r="1.45" fill="currentColor" stroke="none" /><circle cx="12" cy="18.8" r="1.45" fill="currentColor" stroke="none" /></g>
        <g *ngSwitchCase="'eye-bold'"><path d="M2.5 12S6 5.8 12 5.8 21.5 12 21.5 12 18 18.2 12 18.2 2.5 12 2.5 12Z" /><circle cx="12" cy="12" r="2.9" /></g>
        <g *ngSwitchCase="'user-bold'"><circle cx="12" cy="8" r="3.6" /><path d="M4.8 20c.6-3.6 3.6-5.6 7.2-5.6s6.6 2 7.2 5.6" /></g>
        <g *ngSwitchCase="'envelope'"><rect x="3" y="5.5" width="18" height="13" rx="2" /><path d="m3.6 6.8 8.4 6 8.4-6" /></g>
        <g *ngSwitchCase="'phone'"><path d="M7.5 3.8h3l1.4 3.5-2 1.4a11 11 0 0 0 5.4 5.4l1.4-2 3.5 1.4v3a1.8 1.8 0 0 1-2 1.8A16.4 16.4 0 0 1 5.7 5.8a1.8 1.8 0 0 1 1.8-2Z" /></g>
        <g *ngSwitchCase="'info'"><circle cx="12" cy="12" r="8.5" /><path d="M12 11v5.2" /><path d="M12 7.8h.01" /></g>
        <g *ngSwitchCase="'hash'"><path d="M5 9.2h14M5 15h14M10 4.5 8.5 19.5M16 4.5 14.5 19.5" /></g>
        <g *ngSwitchCase="'text-align-left'"><path d="M4 6.5h16M4 11h11M4 15.5h16M4 20h8" /></g>
        <g *ngSwitchCase="'sparkle'"><path d="M12 3.2 13.6 8l4.8 1.6-4.8 1.6L12 16l-1.6-4.8L5.6 9.6 10.4 8 12 3.2Z" /><path d="M18.4 15.2 19.2 17.6l2.4.8-2.4.8-.8 2.4-.8-2.4-2.4-.8 2.4-.8.8-2.4Z" /></g>
        <g *ngSwitchCase="'close'"><path d="M6 6l12 12" /><path d="M18 6 6 18" /></g>
        <g *ngSwitchCase="'pencil-bold'"><path d="M4 20h4l10-10a2.1 2.1 0 0 0-3-3L5 17v3Z" /><path d="m14.5 6.5 3 3" /></g>
        <g *ngSwitchCase="'trash-bold'"><path d="M4 7h16" /><path d="M9 7V4.5h6V7" /><path d="M6 7l1 13h10l1-13" /><path d="M10.5 11v6M13.5 11v6" /></g>
        <g *ngSwitchCase="'check-circle-bold'"><circle cx="12" cy="12" r="8.5" /><path d="m8.2 12.3 2.6 2.6 5-5.4" /></g>
        <g *ngSwitchCase="'warning-bold'"><path d="M12 4.5 2.8 20h18.4L12 4.5Z" /><path d="M12 10v4.5" /><path d="M12 17.3h.01" /></g>
        <g *ngSwitchCase="'filter'"><path d="M3 5h18l-7 8v6l-4 2v-8z" /></g>
        <g *ngSwitchCase="'refresh'"><path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 4v7h-7" /></g>
        <g *ngSwitchCase="'alert'"><circle cx="12" cy="12" r="9" /><path d="M12 7.5v5.5M12 16.2v.3" /></g>
        <g *ngSwitchCase="'inbox-empty'"><rect x="3" y="5" width="18" height="14" rx="2" /><path d="M3 13h5l1.5 2.5h5L16 13h5" /></g>
        <g *ngSwitchCase="'logout'"><path d="M10 20H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h4" /><path d="M15 16l4-4-4-4M19 12H10" /></g>
        <g *ngSwitchCase="'download-bold'"><path d="M12 3.5v11" /><path d="m7.5 10.5 4.5 4.5 4.5-4.5" /><path d="M4.5 16.5v2a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-2" /></g>
        <g *ngSwitchCase="'sign-in-bold'"><path d="M4 12h12" /><path d="m12 7 5 5-5 5" /><path d="M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4" /></g>

        <!-- Home -->
        <g *ngSwitchCase="'dashboard'"><rect x="3" y="3" width="7.5" height="9" rx="1.5" /><rect x="13.5" y="3" width="7.5" height="5.5" rx="1.5" /><rect x="3" y="15" width="7.5" height="6" rx="1.5" /><rect x="13.5" y="11.5" width="7.5" height="9.5" rx="1.5" /></g>
        <g *ngSwitchCase="'chats-circle-bold'"><path d="M8.5 15.5a6 6 0 1 1 5.6-3.8" /><path d="M4 19.5 5.2 16" /><path d="M15 21a5.5 5.5 0 1 0-4.9-3" /><path d="m20.5 22.5-.9-2.6" /></g>

        <!-- Institution -->
        <g *ngSwitchCase="'buildings-bold'"><rect x="3" y="7" width="8" height="14" rx="1.2" /><rect x="13" y="3" width="8" height="18" rx="1.2" /><path d="M6 11h2M6 15h2M16 7h2M16 11h2M16 15h2" /></g>
        <g *ngSwitchCase="'graduation-cap-bold'"><path d="M2.5 9 12 4.5 21.5 9 12 13.5z" /><path d="M6.5 11v5c0 1.4 2.5 2.5 5.5 2.5s5.5-1.1 5.5-2.5v-5" /><path d="M21.5 9v5" /></g>
        <g *ngSwitchCase="'tree-structure-bold'"><rect x="3" y="9.5" width="5" height="5" rx="1" /><rect x="16" y="3.5" width="5" height="5" rx="1" /><rect x="16" y="15.5" width="5" height="5" rx="1" /><path d="M8 12h4v-6h4M12 12v6h4" /></g>

        <!-- Admissions -->
        <g *ngSwitchCase="'user-list-bold'"><circle cx="7" cy="8.5" r="3" /><path d="M2.5 18c0-2.6 2-4.2 4.5-4.2s4.5 1.6 4.5 4.2" /><path d="M14.5 7.5h7M14.5 12h7M14.5 16.5h7" /></g>
        <g *ngSwitchCase="'certificate-bold'"><rect x="3" y="4" width="18" height="12" rx="1.8" /><path d="M7 8.5h7M7 12h4" /><circle cx="17" cy="17.5" r="3" /><path d="m15.4 20 -.9 2.6 2.5-1.2 2.5 1.2-.9-2.6" /></g>
        <g *ngSwitchCase="'chalkboard-bold'"><rect x="2.5" y="4" width="19" height="12.5" rx="1.5" /><path d="M6 20.5h12M12 16.5v4" /><path d="M6.5 8h7" /></g>

        <!-- Students and faculty -->
        <g *ngSwitchCase="'student-bold'"><path d="M3 8.5 12 5l9 3.5-9 3.5z" /><path d="M7 10.5v4c0 1.3 2.2 2.3 5 2.3s5-1 5-2.3v-4" /><path d="M21 8.5v5.5" /><path d="M9 20.5h6" /></g>
        <g *ngSwitchCase="'users-bold'"><circle cx="9" cy="8" r="3.2" /><path d="M3 19.5c0-3.2 2.7-5 6-5s6 1.8 6 5" /><path d="M16 5.2a3 3 0 0 1 0 5.8" /><path d="M17.5 14.8c2 .6 3.5 2 3.5 4.7" /></g>
        <g *ngSwitchCase="'chalkboard-teacher-bold'"><rect x="2.5" y="3.5" width="12.5" height="10" rx="1.4" /><path d="M6 7h6" /><circle cx="18.5" cy="12" r="2.4" /><path d="M15 20.5c0-2.2 1.6-3.6 3.5-3.6s3.5 1.4 3.5 3.6" /><path d="M5 17v3.5" /></g>
        <g *ngSwitchCase="'identification-badge-bold'"><rect x="4" y="2.5" width="16" height="19" rx="2" /><path d="M9.5 2.5h5v3h-5z" /><circle cx="12" cy="11" r="2.4" /><path d="M8 18c0-2 1.8-3.2 4-3.2s4 1.2 4 3.2" /></g>

        <!-- Academics -->
        <g *ngSwitchCase="'table-bold'"><rect x="3" y="4" width="18" height="16" rx="1.8" /><path d="M3 9.5h18M3 15h18M9 9.5V20" /></g>
        <g *ngSwitchCase="'notebook-bold'"><rect x="4" y="3" width="16" height="18" rx="1.8" /><path d="M9 3v18" /><path d="M12.5 8h4M12.5 12h4" /></g>
        <g *ngSwitchCase="'note-bold'"><path d="M5 3.5h14a1.5 1.5 0 0 1 1.5 1.5v10L14 20.5H5A1.5 1.5 0 0 1 3.5 19V5A1.5 1.5 0 0 1 5 3.5z" /><path d="M20.5 15H14v5.5" /><path d="M7.5 8.5h9M7.5 12h5" /></g>
        <g *ngSwitchCase="'clipboard-text-bold'"><rect x="5" y="4.5" width="14" height="16.5" rx="1.8" /><path d="M9 4.5V3.2A1.2 1.2 0 0 1 10.2 2h3.6A1.2 1.2 0 0 1 15 3.2v1.3z" /><path d="M8.5 10.5h7M8.5 14h5" /></g>
        <g *ngSwitchCase="'clipboard-bold'"><rect x="5" y="4.5" width="14" height="16.5" rx="1.8" /><path d="M9 4.5V3.2A1.2 1.2 0 0 1 10.2 2h3.6A1.2 1.2 0 0 1 15 3.2v1.3z" /><path d="m9 13 2 2 4-4" /></g>

        <!-- Examinations -->
        <g *ngSwitchCase="'exam-bold'"><rect x="4" y="3" width="16" height="18" rx="1.8" /><path d="M8 8.5h8M8 12h8" /><path d="m8 16 1.6 1.6L13 14.5" /></g>
        <g *ngSwitchCase="'note-pencil-bold'"><path d="M19 12.5V19a1.8 1.8 0 0 1-1.8 1.8H5.8A1.8 1.8 0 0 1 4 19V6.8A1.8 1.8 0 0 1 5.8 5h6.4" /><path d="M17.2 3.3a1.9 1.9 0 0 1 2.7 2.7L13.5 12.4l-3.4.7.7-3.4z" /></g>
        <g *ngSwitchCase="'arrow-counter-clockwise-bold'"><path d="M4 13a8 8 0 1 0 2.3-5.7" /><path d="M4 4v7h7" /></g>

        <!-- Fees -->
        <g *ngSwitchCase="'invoice-bold'"><path d="M5.5 2.5h13v19l-2.2-1.6-2.2 1.6-2.1-1.6L9.7 21.5 7.5 19.9 5.5 21.5z" /><path d="M9 8h6M9 12h6" /></g>
        <g *ngSwitchCase="'money-bold'"><rect x="2.5" y="6" width="19" height="12" rx="1.8" /><circle cx="12" cy="12" r="2.8" /><path d="M6 10v4M18 10v4" /></g>
        <g *ngSwitchCase="'coins-bold'"><ellipse cx="9" cy="7" rx="6" ry="2.8" /><path d="M3 7v4c0 1.5 2.7 2.8 6 2.8s6-1.3 6-2.8V7" /><path d="M15 11.5c3.1.2 6 1.4 6 2.8v3.4c0 1.5-2.7 2.8-6 2.8s-6-1.3-6-2.8v-3" /></g>
        <g *ngSwitchCase="'receipt-bold'"><path d="M5.5 2.5h13v19l-2.2-1.6-2.2 1.6-2.1-1.6L9.7 21.5 7.5 19.9 5.5 21.5z" /><path d="M9 8h6M9 12h6" /></g>

        <!-- Documents -->
        <g *ngSwitchCase="'file-text-bold'"><path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z" /><path d="M14 3v5h5" /><path d="M8.5 13h7M8.5 16.5h5" /></g>

        <!-- Calendar -->
        <g *ngSwitchCase="'calendar'"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M3 10h18M8 3v4M16 3v4" /></g>
        <g *ngSwitchCase="'event'"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M3 10h18M8 3v4M16 3v4" /><circle cx="12" cy="15.5" r="1.8" /></g>
        <g *ngSwitchCase="'calendar-blank-bold'"><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M3 10h18M8 3v4M16 3v4" /></g>
        <g *ngSwitchCase="'megaphone-bold'"><path d="M4 10v4a1.5 1.5 0 0 0 1.5 1.5H8l8 4.5V5.5L8 10H5.5A1.5 1.5 0 0 0 4 11.5z" /><path d="M19 9.5a3.5 3.5 0 0 1 0 5" /></g>

        <!-- Analytics -->
        <g *ngSwitchCase="'chart-bar-bold'"><path d="M4 20V11M9.3 20V5M14.7 20v-6M20 20V8" /><path d="M2.5 20h19" /></g>
        <g *ngSwitchCase="'chart-line-bold'"><path d="M3.5 19.5h17" /><path d="m4 15 4.5-4.5 3.5 3L19 6" /><path d="M14.5 6H19v4.5" /></g>

        <!-- Administration -->
        <g *ngSwitchCase="'shield'"><path d="M12 3 5 6v5.5c0 4.3 3 7.6 7 9.5 4-1.9 7-5.2 7-9.5V6z" /></g>
        <g *ngSwitchCase="'lock-bold'"><rect x="4.5" y="10.5" width="15" height="10.5" rx="2" /><path d="M8 10.5V7.8a4 4 0 0 1 8 0v2.7" /><circle cx="12" cy="15.8" r="1.4" /></g>
        <g *ngSwitchCase="'robot-bold'"><rect x="4" y="7.5" width="16" height="12" rx="2.5" /><circle cx="9" cy="13" r="1.4" /><circle cx="15" cy="13" r="1.4" /><path d="M12 7.5V4M10.3 4h3.4" /><path d="M2.5 12v3M21.5 12v3" /></g>

        <!-- Configuring the platform itself -->
        <g *ngSwitchCase="'gear-bold'"><circle cx="12" cy="12" r="3.2" /><path d="M19.4 14.5a1.7 1.7 0 0 0 .34 1.87l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.7 1.7 0 0 0-1.87-.34 1.7 1.7 0 0 0-1.04 1.56V21a2 2 0 1 1-4 0v-.1A1.7 1.7 0 0 0 8.9 19.3a1.7 1.7 0 0 0-1.87.34l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.7 1.7 0 0 0 .34-1.87 1.7 1.7 0 0 0-1.56-1.04H3a2 2 0 1 1 0-4h.1A1.7 1.7 0 0 0 4.7 8.9a1.7 1.7 0 0 0-.34-1.87l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.7 1.7 0 0 0 1.87.34H9.1a1.7 1.7 0 0 0 1.04-1.56V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1.04 1.56 1.7 1.7 0 0 0 1.87-.34l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.7 1.7 0 0 0-.34 1.87v.08a1.7 1.7 0 0 0 1.56 1.04H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1.04Z" /></g>
        <g *ngSwitchCase="'translate-bold'"><path d="M3.5 5.5h8" /><path d="M7.5 3.5v2" /><path d="M9.8 5.5c0 3.4-2.6 6.6-6.3 8" /><path d="M5.2 9c1 2 2.9 3.6 5.3 4.4" /><path d="m12.5 20.5 4-10 4 10" /><path d="M13.9 17.2h5.2" /></g>
        <g *ngSwitchCase="'sparkle-bold'"><path d="M12 3.2 13.7 9l5.8 1.7-5.8 1.7L12 18.2l-1.7-5.8L4.5 10.7 10.3 9Z" /><path d="M18.5 3.5v3M17 5h3" /></g>
        <g *ngSwitchCase="'arrow-square-out-bold'"><path d="M10.5 5.5H6A1.5 1.5 0 0 0 4.5 7v11A1.5 1.5 0 0 0 6 19.5h11A1.5 1.5 0 0 0 18.5 18v-4.5" /><path d="M13.5 4.5h6v6" /><path d="m19 5-7.5 7.5" /></g>

        <!-- Anything the shell's font has and this set does not. -->
        <g *ngSwitchDefault><circle cx="12" cy="12" r="2.6" /></g>
      </ng-container>
    </svg>
  `,
  styles: [':host { display: inline-flex; align-items: center; justify-content: center; }'],
})
export class IconComponent {
  /** Which icon to draw. An unknown name falls back to a dot, never nothing. */
  @Input({ required: true }) name!: string;

  /** Edge length in pixels. Icons are square. */
  @Input() size = 18;
}
