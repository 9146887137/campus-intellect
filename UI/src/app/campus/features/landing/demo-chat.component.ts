import { ChangeDetectionStrategy, Component, OnInit } from '@angular/core';
import { IconComponent } from '../../ui/icon.component';
import { DemoPlayer } from './demo-player';

/**
 * The assistant screen, as a reader would meet it.
 *
 * <p>Shown whole - conversations down the side, the thread in the middle, the
 * box at the bottom - because the point being made is that this is a place
 * somebody works, not a search field bolted onto a product. The turns arrive
 * one at a time, and the last answer comes back as a drawn card rather than
 * as a paragraph, which is the thing worth seeing.
 */
@Component({
  selector: 'cmp-demo-chat',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="screen">
      <!-- Conversations, as the screen lists them. -->
      <aside class="rail">
        <p class="new"><cmp-icon name="plus" [size]="13" /> New conversation</p>
        <p class="when">Today</p>
        <ul>
          <li class="on">Admissions, where we stand</li>
          <li>Open a Robotics department</li>
          <li>Who is short of attendance</li>
        </ul>
        <p class="when">Yesterday</p>
        <ul>
          <li>Bonafide for DIT-STU-0014</li>
          <li>Prof. Kulkarni's term</li>
        </ul>
      </aside>

      <!-- The thread. -->
      <section class="thread">
        <header>
          <b>Admissions, where we stand</b>
          <span class="live"><i></i> Connected</span>
        </header>

        <div class="turns">
          @if (player.reached(0)) {
            <p class="mine">How is the 2026 intake going?</p>
          }
          @if (player.reached(1)) {
            <div class="theirs">
              <p>48 applications. 31 enrolled, 4 closed, and 13 still moving.</p>

              <div class="card">
                <header>Admissions 2026</header>
                <div class="tiles">
                  <div><b>48</b><span>applications</span></div>
                  <div><b>31</b><span>enrolled</span></div>
                  <div><b>4</b><span>closed</span></div>
                </div>
                <div class="bars">
                  @for (row of stages; track row.name) {
                    <div class="bar">
                      <i>{{ row.name }}</i>
                      <span class="track">
                        <span class="fill" [style.width.%]="player.reached(2) ? row.of : 0"></span>
                      </span>
                      <b>{{ row.count }}</b>
                    </div>
                  }
                </div>
              </div>
            </div>
          }

          @if (player.reached(3)) {
            <p class="mine">Which ones are stuck?</p>
          }
          @if (player.reached(4)) {
            <div class="theirs">
              <p>Five have been at the offer for more than a week. Two of those lapse on Friday.</p>
              <ul class="rows">
                <li><b>ADM-2026-0021</b><span>Sana Shaikh · offer lapses Friday</span><em>8 days</em></li>
                <li><b>ADM-2026-0024</b><span>Ritesh Pawar · offer lapses Friday</span><em>8 days</em></li>
                <li><b>ADM-2026-0027</b><span>Aliya Khan · deposit unpaid</span><em>11 days</em></li>
              </ul>
              <div class="offer">
                <span class="do">Remind all three</span>
                <span class="do flat">Open the first one</span>
              </div>
            </div>
          }
        </div>

        <footer>
          <span class="box">{{ player.reached(4) ? 'Remind all three' : 'Ask about this institute…' }}</span>
          <span class="send"><cmp-icon name="arrow-right" [size]="14" /></span>
        </footer>
      </section>
    </div>

    <div class="under">
      <p>
        The same conversation can open a department, take an application or issue a letter. It
        answers from the institute the person signing in belongs to, and never from any other.
      </p>
      <button type="button" (click)="player.play()">
        <cmp-icon name="arrow-counter-clockwise-bold" [size]="14" /> Play again
      </button>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .screen {
      display: grid; grid-template-columns: 210px minmax(0, 1fr);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-lg);
      overflow: hidden; background: var(--cmp-surface); min-height: 440px;
      box-shadow: var(--cmp-shadow-lg);
    }
    @media (max-width: 820px) { .screen { grid-template-columns: 1fr; } .rail { display: none; } }

    .rail {
      border-right: 1px solid var(--cmp-border-subtle); background: var(--cmp-surface-sunken);
      padding: var(--cmp-s3);
    }
    .new {
      display: flex; align-items: center; gap: var(--cmp-s2); margin: 0 0 var(--cmp-s4);
      padding: 6px var(--cmp-s3); border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-sm);
      font: var(--cmp-small); color: var(--cmp-text-secondary); background: var(--cmp-surface);
    }
    .when {
      margin: var(--cmp-s3) 0 var(--cmp-s2); font: var(--cmp-caption);
      text-transform: uppercase; letter-spacing: 0.1em; color: var(--cmp-text-muted);
    }
    .rail ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 2px; }
    .rail li {
      font: var(--cmp-small); color: var(--cmp-text-secondary);
      padding: 5px var(--cmp-s2); border-radius: var(--cmp-r-sm);
      overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
    }
    .rail li.on { background: var(--primaryColor50); color: var(--primaryColor600); font-weight: 500; }

    .thread { display: flex; flex-direction: column; min-width: 0; }
    .thread > header {
      display: flex; align-items: center; justify-content: space-between; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4); border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .thread > header b { font: var(--cmp-body-strong); }
    .live { display: inline-flex; align-items: center; gap: var(--cmp-s2); font: var(--cmp-caption); color: var(--statusSuccess); }
    .live i { width: 7px; height: 7px; border-radius: 50%; background: var(--statusSuccess); }

    .turns {
      flex: 1; padding: var(--cmp-s4); display: flex; flex-direction: column;
      gap: var(--cmp-s3); overflow: hidden;
    }
    .mine {
      align-self: flex-end; max-width: 78%; margin: 0;
      padding: 7px var(--cmp-s3); border-radius: var(--cmp-r-md);
      background: var(--primaryColor500); color: var(--cmp-text-inverse); font: var(--cmp-small);
      animation: rise 260ms var(--cmp-ease) both;
    }
    .theirs { max-width: 94%; display: flex; flex-direction: column; gap: var(--cmp-s3);
      animation: rise 300ms var(--cmp-ease) both; }
    .theirs > p { margin: 0; font: var(--cmp-small); color: var(--cmp-text); }
    @keyframes rise { from { opacity: 0; transform: translateY(6px); } }

    /* The drawn answer: components, not a picture and not a paragraph. */
    .card { border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md); overflow: hidden; }
    .card > header {
      padding: 6px var(--cmp-s3); border-bottom: 1px solid var(--cmp-border-subtle);
      background: var(--cmp-surface-sunken); font: var(--cmp-caption); font-weight: 600;
      text-transform: uppercase; letter-spacing: 0.07em; color: var(--cmp-text-muted);
    }
    .tiles { display: grid; grid-template-columns: repeat(3, 1fr); }
    .tiles div { padding: var(--cmp-s3); border-right: 1px solid var(--cmp-border-subtle); }
    .tiles div:last-child { border-right: 0; }
    .tiles b { display: block; font: var(--cmp-h3); font-weight: 600; font-variant-numeric: tabular-nums; }
    .tiles span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .bars { padding: var(--cmp-s3); display: flex; flex-direction: column; gap: 6px;
      border-top: 1px solid var(--cmp-border-subtle); }
    .bar { display: grid; grid-template-columns: 7.5rem 1fr 1.6rem; align-items: center; gap: var(--cmp-s2); }
    .bar i { font-style: normal; font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .track { height: 6px; background: var(--cmp-surface-sunken); border-radius: 1px; overflow: hidden; }
    .fill { display: block; height: 100%; background: var(--primaryColor500);
      transition: width 700ms cubic-bezier(.22,.8,.3,1); }
    .bar b { font: var(--cmp-caption); text-align: right; font-variant-numeric: tabular-nums; }

    .rows { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 4px; }
    .rows li {
      display: grid; grid-template-columns: 9rem 1fr auto; gap: var(--cmp-s3); align-items: center;
      padding: 6px var(--cmp-s3); border: 1px solid var(--cmp-border-subtle);
      border-radius: var(--cmp-r-sm); font: var(--cmp-caption);
    }
    .rows b { font-family: var(--cmp-font-mono, monospace); color: var(--cmp-text); }
    .rows span { color: var(--cmp-text-secondary); }
    .rows em { font-style: normal; color: var(--statusWarning); font-weight: 600; }
    @media (max-width: 620px) { .rows li { grid-template-columns: 1fr auto; } .rows b { grid-column: 1 / -1; } }

    .offer { display: flex; flex-wrap: wrap; gap: var(--cmp-s2); }
    .do {
      font: var(--cmp-caption); padding: 5px var(--cmp-s3); border-radius: var(--cmp-r-sm);
      border: 1px solid var(--primaryColor300); color: var(--primaryColor600);
    }
    .do.flat { border-color: var(--cmp-border-subtle); color: var(--cmp-text-muted); }

    .thread > footer {
      display: flex; gap: var(--cmp-s2); padding: var(--cmp-s3) var(--cmp-s4);
      border-top: 1px solid var(--cmp-border-subtle);
    }
    .box {
      flex: 1; padding: 7px var(--cmp-s3); border: 1px solid var(--cmp-border);
      border-radius: var(--cmp-r-sm); font: var(--cmp-small); color: var(--cmp-text-muted);
    }
    .send {
      display: grid; place-items: center; width: 34px; border-radius: var(--cmp-r-sm);
      background: var(--primaryColor500); color: var(--cmp-text-inverse);
    }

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
      .mine, .theirs { animation: none; }
      .fill { transition: none; }
    }
  `],
})
export class DemoChatComponent implements OnInit {

  readonly stages = [
    { name: 'Under verification', count: 2, of: 17 },
    { name: 'Merit list', count: 6, of: 50 },
    { name: 'Offer issued', count: 5, of: 42 },
    { name: 'Enrolled', count: 31, of: 100 },
  ];

  /* Question, answer, the bars filling, the second question, the answer. */
  readonly player = new DemoPlayer(5, [700, 900, 1500, 900]);

  ngOnInit(): void {
    this.player.play();
  }
}
