import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { IconComponent } from '../../ui/icon.component';
import { DemoPlayer } from './demo-player';

/**
 * One application climbing the admission path.
 *
 * <p>What this has to show is not the happy path - a list of stages does that
 * in less space - but the refusals. At every rung the demonstration draws the
 * buttons the institution allows and, struck through beside them, the ones it
 * does not, and halfway along it tries one of the refused ones so the reader
 * sees the product say no.
 */
@Component({
  selector: 'cmp-demo-admission',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="stage">
      <!-- The ladder, climbed. -->
      <ol class="ladder">
        @for (rung of rungs; track rung.name; let i = $index) {
          <li [class.at]="player.at(i)" [class.done]="player.past(i)">
            <span class="tick">
              @if (player.past(i)) { <cmp-icon name="check-circle-bold" [size]="12" /> }
            </span>
            <div>
              <b>{{ rung.name }}</b>
              <span>{{ player.past(i) ? rung.when : (player.at(i) ? 'Now' : 'Not yet') }}</span>
            </div>
          </li>
        }
      </ol>

      <!-- The application as the screen shows it, at this rung. -->
      <div class="record">
        <header>
          <span class="avatar">OK</span>
          <div>
            <b>Omkar Khillari</b>
            <span>ADM-2026-0005 · B.E. Civil Engineering</span>
          </div>
          <span class="chip">{{ here().name }}</span>
        </header>

        <p class="says">{{ here().says }}</p>

        <p class="label">What the institution allows now</p>
        <div class="acts">
          @for (act of here().allow; track act) {
            <span class="act">{{ act }}</span>
          }
          @for (act of here().deny; track act) {
            <span class="act no">{{ act }}</span>
          }
        </div>

        @if (refused()) {
          <p class="refusal">
            <cmp-icon name="warning-bold" [size]="14" />
            <span>
              <b>Tried to enrol him anyway.</b>
              There is no accepted offer on this application, so the institution refused — not the
              screen, the record.
            </span>
          </p>
        }

        @if (player.reached(5)) {
          <p class="landed">
            <cmp-icon name="student-bold" [size]="14" />
            <span><b>DIT-STU-0017</b> — a student record, a roll number, a place in the batch, and a
            line in his history saying where he came from.</span>
          </p>
        }
      </div>
    </div>

    <div class="under">
      <p>
        Every application carries what may happen to it next, worked out from where it stands. The
        screen draws its buttons from that and never decides for itself.
      </p>
      <button type="button" (click)="player.play()">
        <cmp-icon name="arrow-counter-clockwise-bold" [size]="14" /> Play again
      </button>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .stage {
      display: grid; grid-template-columns: minmax(0, 0.8fr) minmax(0, 1.2fr);
      gap: var(--cmp-s4); align-items: start;
    }
    @media (max-width: 880px) { .stage { grid-template-columns: 1fr; } }

    .ladder { list-style: none; margin: 0; padding: 0; }
    .ladder li {
      display: grid; grid-template-columns: 20px 1fr; gap: var(--cmp-s3);
      padding: var(--cmp-s2) 0; position: relative;
    }
    /* The line joining the rungs, drawn on each but the last. */
    .ladder li:not(:last-child)::before {
      content: ''; position: absolute; left: 9px; top: 26px; bottom: -4px;
      width: 2px; background: var(--cmp-border-subtle);
    }
    .ladder li.done:not(:last-child)::before { background: var(--statusSuccess); }
    .tick {
      width: 20px; height: 20px; border-radius: 50%; display: grid; place-items: center;
      border: 2px solid var(--cmp-border); background: var(--cmp-surface);
      color: var(--cmp-text-inverse); z-index: 1;
      transition: background 260ms var(--cmp-ease), border-color 260ms var(--cmp-ease);
    }
    .ladder li.at .tick { border-color: var(--primaryColor500); box-shadow: 0 0 0 4px var(--primaryColor50); }
    .ladder li.done .tick { background: var(--statusSuccess); border-color: var(--statusSuccess); }
    .ladder b { display: block; font: var(--cmp-small); color: var(--cmp-text-muted); }
    .ladder li.at b, .ladder li.done b { color: var(--cmp-text); }
    .ladder span span, .ladder div span { font: var(--cmp-caption); color: var(--cmp-text-muted); }

    .record {
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface); padding: var(--cmp-s4);
    }
    .record header { display: flex; align-items: center; gap: var(--cmp-s3); }
    .avatar {
      width: 34px; height: 34px; border-radius: 50%; flex: none; display: grid; place-items: center;
      background: var(--accentColor100, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text)); font: var(--cmp-caption); font-weight: 600;
    }
    .record header b { display: block; font: var(--cmp-body-strong); }
    .record header div span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .chip {
      margin-left: auto; font: var(--cmp-caption); font-weight: 600;
      padding: 3px var(--cmp-s3); border-radius: var(--cmp-r-full);
      background: var(--primaryColor50); color: var(--primaryColor600); white-space: nowrap;
    }
    .says { margin: var(--cmp-s3) 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); }

    .label {
      margin: var(--cmp-s4) 0 var(--cmp-s2); font: var(--cmp-caption);
      text-transform: uppercase; letter-spacing: 0.08em; color: var(--cmp-text-muted);
    }
    .acts { display: flex; flex-wrap: wrap; gap: var(--cmp-s2); }
    .act {
      font: var(--cmp-caption); padding: 4px var(--cmp-s3); border-radius: var(--cmp-r-sm);
      border: 1px solid var(--primaryColor300); color: var(--primaryColor600);
      background: var(--cmp-surface);
    }
    .act.no {
      border-color: var(--cmp-border-subtle); color: var(--cmp-text-muted);
      text-decoration: line-through; opacity: 0.7;
    }

    .refusal, .landed {
      display: flex; gap: var(--cmp-s2); margin: var(--cmp-s4) 0 0;
      padding: var(--cmp-s3); border-radius: var(--cmp-r-sm);
      font: var(--cmp-small); animation: rise 260ms var(--cmp-ease) both;
    }
    .refusal {
      border: 1px dashed var(--statusDanger); background: var(--statusDangerBg);
      color: var(--statusDanger);
    }
    .refusal b, .landed b { color: inherit; }
    .landed {
      border: 1px solid var(--statusSuccess); background: var(--statusSuccessBg, var(--cmp-surface-sunken));
      color: var(--statusSuccess);
    }
    .landed span, .refusal span { color: var(--cmp-text-secondary); }
    .landed b, .refusal b { color: var(--cmp-text); }
    @keyframes rise { from { opacity: 0; transform: translateY(5px); } }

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
      .tick { transition: none; }
      .refusal, .landed { animation: none; }
    }
  `],
})
export class DemoAdmissionComponent implements OnInit {

  readonly rungs = [
    {
      name: 'Enquiry taken', when: 'Taken at the desk',
      says: 'A name and an intake. Half the form is blank, and that is allowed — a walk-in enquiry arrives with very little.',
      allow: ['Correct it', 'File it'], deny: ['Decide', 'Offer a place', 'Enrol'],
    },
    {
      name: 'Filed and checked', when: 'Documents verified',
      says: 'Programme chosen, contact details in, and all four documents produced and verified by the office.',
      allow: ['Decide'], deny: ['Correct it', 'Offer a place', 'Enrol'],
    },
    {
      name: 'Selected', when: 'Decision recorded',
      says: 'Selected on a merit score of 142. Who decided and when came from their sign-in and the clock, not from the form.',
      allow: ['Offer a place'], deny: ['Decide again', 'Enrol'],
    },
    {
      name: 'Place offered', when: 'Seat held in a batch',
      says: 'A seat in Civil 1st Batch, held for fourteen days — the term this intake sets for every offer under it.',
      allow: ['Record acceptance', 'Record a decline'], deny: ['Enrol'],
    },
    {
      name: 'Offer accepted', when: 'He said yes',
      says: 'The letter changes from an offer to a confirmation, and the institution stamps it.',
      allow: ['Enrol'], deny: ['Offer again'],
    },
    {
      name: 'On the rolls', when: 'A student exists',
      says: 'Provisional until his documents are verified, which they already are — so he can be put on the rolls proper.',
      allow: [], deny: ['Correct it', 'Decide', 'Offer', 'Enrol again'],
    },
  ];

  /* The last step holds longer: it is the one with the result in it. */
  readonly player = new DemoPlayer(6, [2100, 2100, 2300, 2100, 1900]);

  ngOnInit(): void {
    this.player.play();
  }

  here() {
    return this.rungs[Math.min(this.player.step(), this.rungs.length - 1)];
  }

  /** At the selected rung the demonstration tries to enrol him, and is refused. */
  refused(): boolean {
    return this.player.at(2);
  }
}
