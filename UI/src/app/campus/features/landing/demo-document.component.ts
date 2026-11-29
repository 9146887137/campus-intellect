import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { IconComponent } from '../../ui/icon.component';
import { DemoPlayer } from './demo-player';

/**
 * A certificate request walking its two approvals.
 *
 * <p>Drawn as a rail with four posts, because that is what the process is: a
 * thing that moves, with a named person at each post. The request card
 * travels along it, the posts light as it passes, and the seal is struck at
 * the end - the one moment the institution has committed to something.
 */
@Component({
  selector: 'cmp-demo-document',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="rail-wrap">
      <!-- The moving request. Its position is the whole point, so it is
           placed as a percentage of the rail rather than inside a column. -->
      <div class="runner" [style.left.%]="position()">
        <div class="card" [class.sealed]="player.reached(4)">
          <span class="kind">Bonafide certificate</span>
          <b>Rahul Deshmukh</b>
          <span class="who">DIT-STU-0014 · B.Tech Artificial Intelligence</span>
          <span class="state">{{ state() }}</span>
        </div>
        <span class="needle"></span>
      </div>

      <ol class="rail">
        @for (post of posts; track post.name; let i = $index) {
          <li [class.active]="player.at(i)" [class.done]="player.past(i)">
            <span class="pin">
              @if (player.past(i)) {
                <cmp-icon name="check-circle-bold" [size]="13" />
              }
            </span>
            <b>{{ post.name }}</b>
            <span class="role">{{ post.role }}</span>
            <span class="what">{{ post.what }}</span>
          </li>
        }
      </ol>
    </div>

    @if (player.reached(4)) {
      <div class="issued">
        <svg width="64" height="64" viewBox="0 0 92 92" role="img" aria-label="Seal carrying a verification code">
          <circle cx="46" cy="46" r="43" fill="none" stroke="currentColor" stroke-width="2.4"></circle>
          <circle cx="46" cy="46" r="35" fill="none" stroke="currentColor" stroke-width="0.9"></circle>
          <text x="46" y="42" text-anchor="middle" fill="currentColor" font-size="10" font-weight="700">DIT</text>
          <text x="46" y="58" text-anchor="middle" fill="currentColor" font-size="9">A4F71C09</text>
        </svg>
        <div>
          <b>In his documents panel, stamped and numbered.</b>
          <p>
            Downloadable by him, and quotable by anyone who needs to check it. The code is worked out
            from the letter's own figures, so a letter somebody has altered stops matching it.
          </p>
        </div>
      </div>
    }

    <div class="under">
      <p>
        Two kinds of request: what a department can sign for on its own, and what only the institute
        issues. This one is an institute document, so it takes both signatures.
      </p>
      <button type="button" (click)="player.play()">
        <cmp-icon name="arrow-counter-clockwise-bold" [size]="14" /> Play again
      </button>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .rail-wrap { position: relative; padding-top: 104px; }

    .runner {
      position: absolute; top: 0; transform: translateX(-50%);
      transition: left 900ms cubic-bezier(.65,.02,.28,1);
      width: 230px; display: flex; flex-direction: column; align-items: center;
    }
    @media (max-width: 760px) { .runner { width: 170px; } }

    .card {
      width: 100%; border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface); padding: var(--cmp-s3);
      display: flex; flex-direction: column; gap: 2px;
      box-shadow: var(--cmp-shadow-md, 0 6px 18px rgba(0,0,0,0.08));
      transition: border-color 300ms var(--cmp-ease);
    }
    .card.sealed { border-color: var(--statusSuccess); }
    .kind { font: var(--cmp-caption); color: var(--cmp-text-muted); text-transform: uppercase; letter-spacing: 0.07em; }
    .card b { font: var(--cmp-small); font-weight: 600; }
    .who { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .state {
      margin-top: var(--cmp-s2); font: var(--cmp-caption); font-weight: 600;
      color: var(--primaryColor600);
    }
    .card.sealed .state { color: var(--statusSuccess); }
    .needle {
      width: 1px; height: 18px; background: var(--cmp-border);
      margin-top: 2px;
    }

    .rail {
      list-style: none; margin: 0; padding: 0;
      display: grid; grid-template-columns: repeat(4, minmax(0, 1fr));
      border-top: 2px solid var(--cmp-border-subtle);
    }
    @media (max-width: 760px) { .rail { grid-template-columns: repeat(2, 1fr); border-top: 0; } }

    .rail li {
      padding: var(--cmp-s4) var(--cmp-s3) var(--cmp-s3);
      display: flex; flex-direction: column; gap: 3px; position: relative;
      border-right: 1px solid var(--cmp-border-subtle);
    }
    .rail li:last-child { border-right: 0; }
    @media (max-width: 760px) {
      .rail li { border: 1px solid var(--cmp-border-subtle); margin: -0.5px; }
    }
    .pin {
      position: absolute; top: -9px; left: var(--cmp-s3);
      width: 16px; height: 16px; border-radius: 50%;
      background: var(--cmp-surface); border: 2px solid var(--cmp-border);
      display: grid; place-items: center; color: var(--cmp-text-inverse);
      transition: background 300ms var(--cmp-ease), border-color 300ms var(--cmp-ease);
    }
    .rail li.active .pin { border-color: var(--primaryColor500); box-shadow: 0 0 0 4px var(--primaryColor50); }
    .rail li.done .pin { background: var(--statusSuccess); border-color: var(--statusSuccess); }
    .rail li b { font: var(--cmp-small); font-weight: 600; color: var(--cmp-text-muted); }
    .rail li.active b, .rail li.done b { color: var(--cmp-text); }
    .role { font: var(--cmp-caption); color: var(--primaryColor600); }
    .what { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .issued {
      display: flex; gap: var(--cmp-s4); align-items: center;
      margin-top: var(--cmp-s4); padding: var(--cmp-s4);
      border: 1px solid var(--statusSuccess); border-radius: var(--cmp-r-md);
      background: var(--statusSuccessBg, var(--cmp-surface-sunken));
      color: var(--statusSuccess);
      animation: rise 300ms var(--cmp-ease) both;
    }
    @keyframes rise { from { opacity: 0; transform: translateY(6px); } }
    .issued svg { flex: none; }
    .issued b { display: block; font: var(--cmp-body-strong); color: var(--cmp-text); }
    .issued p { margin: 4px 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); max-width: 62ch; }

    .under {
      display: flex; align-items: center; justify-content: space-between; gap: var(--cmp-s4);
      flex-wrap: wrap; margin-top: var(--cmp-s4);
    }
    .under p { margin: 0; font: var(--cmp-small); color: var(--cmp-text-secondary); max-width: 60ch; }
    .under button {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-small); padding: 6px var(--cmp-s3); cursor: pointer;
      border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-full);
      background: var(--cmp-surface); color: var(--cmp-text-secondary);
    }
    .under button:hover { border-color: var(--primaryColor400); color: var(--primaryColor600); }

    @media (prefers-reduced-motion: reduce) {
      .runner, .card, .pin { transition: none; }
      .issued { animation: none; }
    }
  `],
})
export class DemoDocumentComponent implements OnInit {

  readonly posts = [
    { name: 'Asked for', role: 'Student', what: 'Picks what they need, and says why.' },
    { name: 'Recommended', role: 'Head of department', what: 'Checks it against the record, signs or returns it.' },
    { name: 'Issued', role: 'Registrar', what: 'The final signature, and the letter is built.' },
    { name: 'On file', role: 'Student', what: 'Stamped, numbered, theirs to download.' },
  ];

  readonly player = new DemoPlayer(5, [1500, 1700, 1700, 1200]);

  ngOnInit(): void {
    this.player.play();
  }

  /** Where the card sits along the rail, as a percentage of its width. */
  position(): number {
    const at = Math.min(this.player.step(), this.posts.length - 1);
    return 12.5 + at * 25;
  }

  state(): string {
    switch (this.player.step()) {
      case 0: return 'Requested';
      case 1: return 'With the head of department';
      case 2: return 'With the registrar';
      default: return 'Issued';
    }
  }
}
