import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { ButtonComponent } from '../../ui/button.component';
import { IconComponent } from '../../ui/icon.component';
import { DemoAdmissionComponent } from './demo-admission.component';
import { DemoChatComponent } from './demo-chat.component';
import { DemoDocumentComponent } from './demo-document.component';
import { DemoPromptComponent } from './demo-prompt.component';

/**
 * What this platform does, shown rather than described.
 *
 * <p>Three demonstrations carry the page, because the three claims worth
 * making cannot be read: that the assistant works the screens rather than
 * reaching past them, that a certificate moves through named hands, and that
 * an admission cannot be shortcut. Each plays itself once and can be played
 * again.
 *
 * <p>Everything between them is kept short on purpose. A reader who watches
 * the three demonstrations has understood the product; the prose is there for
 * the one who skips them.
 */
@Component({
  selector: 'cmp-landing-page',
  standalone: true,
  imports: [
    ButtonComponent, DemoAdmissionComponent, DemoChatComponent, DemoDocumentComponent,
    DemoPromptComponent, IconComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <!-- ---- Opening ---- -->
    <header class="hero">
      <div class="mark">
        <svg width="40" height="40" viewBox="0 0 40 40" role="img" aria-label="Campus Intellect">
          <circle cx="20" cy="20" r="18.5" fill="none" stroke="currentColor" stroke-width="1.6" opacity="0.5"></circle>
          <circle cx="20" cy="20" r="14.5" fill="none" stroke="currentColor" stroke-width="0.7" opacity="0.28"></circle>
          <rect x="12" y="22" width="3.6" height="7" fill="currentColor"></rect>
          <rect x="18.2" y="17.5" width="3.6" height="11.5" fill="currentColor"></rect>
          <rect x="24.4" y="11" width="3.6" height="18" fill="currentColor"></rect>
        </svg>
        <span>Campus Intellect<em>Institution intelligence</em></span>
      </div>

      <h1>Run the whole institution by asking.</h1>
      <p class="lede">
        Open a department, appoint a professor, admit a student, issue a certificate — say it, and
        watch the platform do it on the same screens your office uses. Four things below are playing
        right now. None of them is a picture.
      </p>

      <div class="go">
        <cmp-button variant="primary" (click)="open('/admissions/applications')">
          Open admissions
        </cmp-button>
        <cmp-button variant="secondary" (click)="open('/home/assistant')">
          Try the assistant
        </cmp-button>
      </div>
    </header>

    <!-- ---- One: the screen people actually work in ---- -->
    <section class="act">
      <div class="act-head">
        <span class="num">01</span>
        <div>
          <h2>One screen, and the institution answers.</h2>
          <p>
            Conversations down the side, the thread in the middle, the box at the bottom. Ask where
            an intake stands and the answer is drawn — figures, bars and the rows behind them — not
            a paragraph somebody has to read twice.
          </p>
        </div>
      </div>
      <cmp-demo-chat />
    </section>

    <!-- ---- Two: the assistant works the screens ---- -->
    <section class="act sunk">
      <div class="act-head">
        <span class="num">02</span>
        <div>
          <h2>Ask for something, and watch the form fill in.</h2>
          <p>
            The assistant does not reach past the screens into the database. It opens the form a
            person would open, fills what it can from what the institution already has, and stops at
            the button.
          </p>
        </div>
      </div>
      <cmp-demo-prompt />
    </section>

    <!-- ---- Three: a document through named hands ---- -->
    <section class="act">
      <div class="act-head">
        <span class="num">03</span>
        <div>
          <h2>A certificate, through the hands that have to sign it.</h2>
          <p>
            The student asks from their own screen. It reaches the head of department, then the
            registrar, then their documents panel — stamped with a code anyone can quote back.
          </p>
        </div>
      </div>
      <cmp-demo-document />
    </section>

    <!-- ---- Four: the path that cannot be jumped ---- -->
    <section class="act sunk">
      <div class="act-head">
        <span class="num">04</span>
        <div>
          <h2>An admission, one rung at a time.</h2>
          <p>
            Watch it try to enrol him before he has an offer, and watch the institution refuse. The
            buttons on every row come from the record, so the screen cannot offer a step the
            process does not allow.
          </p>
        </div>
      </div>
      <cmp-demo-admission />
    </section>

    <!-- ---- Who signs in ---- -->
    <section class="act">
      <div class="act-head">
        <span class="num">05</span>
        <div>
          <h2>Four ways in. Everyone sees their own institution.</h2>
          <p>
            A head of department never picks their department from a list, and a student never sees
            another student's file.
          </p>
        </div>
      </div>

      <div class="roles">
        @for (role of roles; track role.tag) {
          <article>
            <span class="tag">{{ role.tag }}</span>
            <h3>{{ role.title }}</h3>
            <ul>
              @for (line of role.sees; track line) { <li>{{ line }}</li> }
            </ul>
          </article>
        }
      </div>
    </section>

    <!-- ---- Coursework, briefly ---- -->
    <section class="act sunk">
      <div class="act-head">
        <span class="num">06</span>
        <div>
          <h2>Work set, handed in, reviewed — then read.</h2>
          <p>
            A professor sets work against a course; the student does it in the system. The professor
            marks it, and a model reads the submissions across the batch and writes what it found.
          </p>
        </div>
      </div>

      <div class="rating">
        @for (figure of review; track figure.label) {
          <div>
            <b>{{ figure.value }}</b>
            <span>{{ figure.label }}</span>
            <span class="bar"><i [style.width.%]="figure.of"></i></span>
          </div>
        }
      </div>
      <p class="aside">
        <cmp-icon name="info" [size]="14" />
        The model reads the work and the marks it was given — never the student's name or
        background. The professor keeps the final word; the rating is a reading, not a verdict.
      </p>
    </section>

    <!-- ---- Close ---- -->
    <section class="act closing">
      <h2>Start with one intake.</h2>
      <p class="lede">
        An afternoon from an empty institute to an enrolled student with a stamped letter, verified
        documents on file, and a department briefing that reads the lot.
      </p>
      <div class="go">
        <cmp-button variant="primary" (click)="open('/admissions/cycles')">Open an intake</cmp-button>
        <cmp-button variant="secondary" (click)="open('/institution/departments')">See the institute</cmp-button>
      </div>
    </section>
  `,
  styles: [`
    :host { display: block; }

    .hero { padding: var(--cmp-s7, 48px) 0 var(--cmp-s6); max-width: 70ch; }
    .mark { display: inline-flex; align-items: center; gap: var(--cmp-s3); color: var(--primaryColor600); }
    .mark span { font: var(--cmp-h3); font-weight: 700; line-height: 1.1; color: var(--cmp-text); }
    .mark em {
      display: block; font: var(--cmp-caption); font-style: normal; font-weight: 500;
      letter-spacing: 0.16em; text-transform: uppercase; color: var(--cmp-text-muted);
    }
    h1 {
      margin: var(--cmp-s5) 0 0; font: var(--cmp-display);
      font-size: clamp(2rem, 4.6vw, 3.1rem); line-height: 1.06; letter-spacing: -0.02em;
      text-wrap: balance;
    }
    .lede { margin: var(--cmp-s4) 0 0; font: var(--cmp-body); font-size: 1.05rem; color: var(--cmp-text-secondary); }
    .go { display: flex; flex-wrap: wrap; gap: var(--cmp-s2); margin-top: var(--cmp-s5); }

    .act {
      padding: var(--cmp-s6) 0;
      border-top: 1px solid var(--cmp-border-subtle);
    }
    /* The alternating band is drawn edge to edge behind the page's own gutter. */
    .act.sunk {
      background: var(--cmp-surface-sunken);
      box-shadow: 0 0 0 100vmax var(--cmp-surface-sunken);
      clip-path: inset(0 -100vmax);
    }
    .act-head { display: grid; grid-template-columns: 3.5rem 1fr; gap: var(--cmp-s4); margin-bottom: var(--cmp-s5); }
    @media (max-width: 620px) { .act-head { grid-template-columns: 1fr; gap: var(--cmp-s2); } }
    .num {
      font: var(--cmp-display); font-size: 1.6rem; font-weight: 700;
      color: var(--primaryColor200); line-height: 1;
    }
    .act-head h2 {
      margin: 0; font: var(--cmp-h2, var(--cmp-h3)); font-size: clamp(1.3rem, 2.4vw, 1.75rem);
      font-weight: 700; letter-spacing: -0.015em; text-wrap: balance;
    }
    .act-head p { margin: var(--cmp-s2) 0 0; font: var(--cmp-small); color: var(--cmp-text-secondary); max-width: 68ch; }

    .roles { display: grid; grid-template-columns: repeat(auto-fit, minmax(225px, 1fr)); gap: var(--cmp-s3); }
    .roles article {
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface); padding: var(--cmp-s4);
      display: flex; flex-direction: column; gap: var(--cmp-s2);
    }
    .tag {
      font: var(--cmp-caption); font-weight: 600; letter-spacing: 0.12em;
      text-transform: uppercase; color: var(--primaryColor600);
    }
    .roles h3 { margin: 0; font: var(--cmp-body-strong); }
    .roles ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 5px; }
    .roles li {
      font: var(--cmp-small); color: var(--cmp-text-secondary);
      padding-left: var(--cmp-s3); position: relative;
    }
    .roles li::before { content: '—'; position: absolute; left: 0; color: var(--cmp-border); }

    .rating {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
      gap: 1px; background: var(--cmp-border-subtle);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md); overflow: hidden;
    }
    .rating div { background: var(--cmp-surface); padding: var(--cmp-s3) var(--cmp-s4); }
    .rating b { display: block; font: var(--cmp-display); font-size: 1.5rem; font-variant-numeric: tabular-nums; }
    .rating span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .rating .bar { display: block; height: 5px; background: var(--cmp-surface-sunken); margin-top: var(--cmp-s2); }
    .rating .bar i { display: block; height: 100%; background: var(--primaryColor500); }

    .aside {
      display: flex; gap: var(--cmp-s2); margin: var(--cmp-s4) 0 0;
      font: var(--cmp-small); color: var(--cmp-text-muted); max-width: 72ch;
    }
    .aside cmp-icon { flex: none; margin-top: 2px; }

    .closing { text-align: left; }
    .closing h2 {
      margin: 0; font: var(--cmp-display); font-size: clamp(1.6rem, 3.2vw, 2.3rem);
      letter-spacing: -0.02em;
    }
    .closing .lede { max-width: 58ch; }
  `],
})
export class LandingPage {

  readonly roles = [
    {
      tag: 'Institute', title: 'The registrar',
      sees: [
        'Departments, programmes, batches and courses',
        'Every intake and every application',
        'Appointments, and relieving',
        'The final signature on anything issued',
      ],
    },
    {
      tag: 'Department', title: 'The head of department',
      sees: [
        'Their own results, attendance and teaching load',
        'The students needing attention this week',
        'Requests waiting on their signature',
        'Their staff, programmes and courses',
      ],
    },
    {
      tag: 'Faculty', title: 'The professor',
      sees: [
        'What they teach and the hours it comes to',
        'Work they set, and what came back',
        'Their review scores and course results',
        'Qualifications and responsibilities on file',
      ],
    },
    {
      tag: 'Student', title: 'The student',
      sees: [
        'Attendance, marks and where they stand',
        'Work set for them, and what they handed in',
        'Certificate requests, and how far they have got',
        'Every document the institution has issued them',
      ],
    },
  ];

  readonly review = [
    { value: '4.2', label: 'overall, out of five', of: 84 },
    { value: '92%', label: 'handed in on time', of: 92 },
    { value: '3.8', label: 'depth of working', of: 76 },
    { value: '4.6', label: 'improvement across two assignments', of: 92 },
  ];

  private readonly router = inject(Router);

  open(route: string): void {
    this.router.navigateByUrl(route);
  }
}
