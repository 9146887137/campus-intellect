import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, signal } from '@angular/core';
import { IconComponent } from '../../ui/icon.component';
import { DemoPlayer } from './demo-player';

/**
 * Asking for a department, and watching the form fill itself in.
 *
 * <p>The claim this demonstration has to earn is that the assistant does not
 * reach past the screens: it opens the same form a person would open, fills
 * what it can, and stops at the save. So the sequence shows the form, shows
 * the fields arriving one at a time, and holds on the moment before saving -
 * which is the moment the institution keeps control of.
 */
@Component({
  selector: 'cmp-demo-prompt',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="stage">
      <!-- Left: what was typed, and what came back. -->
      <div class="chat">
        <header><span class="dot"></span> Campus assistant</header>

        <p class="asked">{{ typed() }}<span class="caret" [class.off]="!player.at(0)">&nbsp;</span></p>

        @if (player.reached(1)) {
          <p class="reply">Opening the department form.</p>
        }
        @if (player.reached(2)) {
          <p class="reply">Drafted a description from your other six departments, and proposed a code nobody is using.</p>
        }
        @if (player.reached(5)) {
          <p class="reply done">
            <cmp-icon name="check-circle-bold" [size]="14" />
            Waiting for you. I do not save departments.
          </p>
        }
      </div>

      <!-- Right: the real form, filling in. -->
      <div class="form" [class.open]="player.reached(1)">
        <header>
          <span class="badge"><cmp-icon name="buildings-bold" [size]="14" /></span>
          <div>
            <b>Add department</b>
            <span>What the department is called and where it sits</span>
          </div>
          @if (player.reached(5)) {
            <span class="left ok">Ready</span>
          } @else {
            <span class="left">2 required left</span>
          }
        </header>

        <div class="fields">
          <label [class.filled]="player.reached(2)">
            <span>Name <i>*</i></span>
            <span class="box">{{ player.reached(2) ? 'Robotics and Automation' : '' }}</span>
          </label>
          <label [class.filled]="player.reached(3)">
            <span>Code <i>*</i></span>
            <span class="box mono">{{ player.reached(3) ? 'DIT-RA-01' : '' }}</span>
          </label>
          <label [class.filled]="player.reached(3)">
            <span>Sits under</span>
            <span class="box">{{ player.reached(3) ? 'Nothing — top level' : '' }}</span>
          </label>
          <label class="wide" [class.filled]="player.reached(4)">
            <span>Description</span>
            <span class="box tall">
              {{ player.reached(4)
                ? 'Teaches robotics, control systems and automation, and oversees the robotics laboratory and its projects.'
                : '' }}
            </span>
          </label>
        </div>

        <footer>
          <span class="ghost">Cancel</span>
          <span class="save" [class.ready]="player.reached(5)">Add department</span>
        </footer>
      </div>
    </div>

    <div class="under">
      <p>
        It fills the form in front of you and stops at the button. Nothing is written to the
        institution until somebody who can sign for it presses Add.
      </p>
      <button type="button" (click)="player.play()">
        <cmp-icon name="arrow-counter-clockwise-bold" [size]="14" /> Play again
      </button>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .stage {
      display: grid; grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
      gap: var(--cmp-s4); align-items: start;
    }
    @media (max-width: 900px) { .stage { grid-template-columns: 1fr; } }

    .chat {
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface); overflow: hidden;
      display: flex; flex-direction: column; gap: var(--cmp-s2);
      padding-bottom: var(--cmp-s3);
    }
    .chat header {
      display: flex; align-items: center; gap: var(--cmp-s2);
      padding: var(--cmp-s2) var(--cmp-s3); border-bottom: 1px solid var(--cmp-border-subtle);
      background: var(--cmp-surface-sunken);
      font: var(--cmp-caption); text-transform: uppercase; letter-spacing: 0.08em;
      color: var(--cmp-text-muted);
    }
    .dot { width: 7px; height: 7px; border-radius: 50%; background: var(--statusSuccess); }
    .asked {
      margin: var(--cmp-s2) var(--cmp-s3) 0; padding: var(--cmp-s2) var(--cmp-s3);
      background: var(--primaryColor500); color: var(--cmp-text-inverse);
      border-radius: var(--cmp-r-sm); font: var(--cmp-small); min-height: 1.4em;
    }
    .caret { display: inline-block; width: 7px; background: currentColor; animation: blink 1s step-end infinite; }
    .caret.off { display: none; }
    @keyframes blink { 50% { opacity: 0; } }
    .reply {
      margin: 0 var(--cmp-s3); font: var(--cmp-small); color: var(--cmp-text-secondary);
      animation: rise 240ms var(--cmp-ease) both;
    }
    .reply.done { display: flex; align-items: center; gap: var(--cmp-s2); color: var(--statusSuccess); }
    @keyframes rise { from { opacity: 0; transform: translateY(5px); } }

    /* The form arrives as a dialog would, then fills. */
    .form {
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface); overflow: hidden;
      opacity: 0; transform: translateY(10px) scale(0.985);
      transition: opacity 320ms var(--cmp-ease), transform 320ms var(--cmp-ease);
      box-shadow: var(--cmp-shadow-lg);
    }
    .form.open { opacity: 1; transform: none; }
    .form header {
      display: flex; align-items: center; gap: var(--cmp-s3);
      padding: var(--cmp-s3) var(--cmp-s4); border-bottom: 1px solid var(--cmp-border-subtle);
    }
    .form header b { display: block; font: var(--cmp-body-strong); }
    .form header span span, .form header div span { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    .badge {
      display: grid; place-items: center; width: 30px; height: 30px; flex: none;
      border-radius: var(--cmp-r-sm); background: var(--accentColor50, var(--cmp-surface-sunken));
      color: var(--accentColor700, var(--cmp-text));
    }
    .left {
      margin-left: auto; font: var(--cmp-caption); padding: 2px var(--cmp-s2);
      border-radius: var(--cmp-r-full); background: var(--statusWarningBg); color: var(--statusWarning);
      white-space: nowrap;
    }
    .left.ok { background: var(--statusSuccessBg, var(--seal-soft)); color: var(--statusSuccess); }

    .fields {
      display: grid; grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: var(--cmp-s3); padding: var(--cmp-s4);
    }
    .fields .wide { grid-column: 1 / -1; }
    @media (max-width: 520px) { .fields { grid-template-columns: 1fr; } }
    label { display: flex; flex-direction: column; gap: 4px; }
    label > span:first-child { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    label i { color: var(--statusDanger); font-style: normal; }
    .box {
      min-height: 32px; display: flex; align-items: center;
      padding: 6px var(--cmp-s3);
      border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-sm);
      background: var(--cmp-surface); font: var(--cmp-small); color: var(--cmp-text);
      transition: border-color 220ms var(--cmp-ease), background 220ms var(--cmp-ease);
    }
    .box.tall { min-height: 56px; align-items: flex-start; padding-top: 8px; line-height: 1.45; }
    .box.mono { font-family: var(--cmp-font-mono, monospace); }
    /* A field the assistant has just filled is marked, briefly and quietly. */
    label.filled .box { border-color: var(--statusSuccess); background: var(--statusSuccessBg, var(--cmp-surface-sunken)); }

    footer {
      display: flex; justify-content: flex-end; gap: var(--cmp-s2);
      padding: var(--cmp-s3) var(--cmp-s4); border-top: 1px solid var(--cmp-border-subtle);
      background: var(--cmp-surface-sunken);
    }
    .ghost, .save {
      font: var(--cmp-small); padding: 6px var(--cmp-s4); border-radius: var(--cmp-r-sm);
      border: 1px solid var(--cmp-border);
    }
    .save { background: var(--cmp-border-subtle); color: var(--cmp-text-muted); border-color: transparent; }
    .save.ready {
      background: var(--primaryColor500); color: var(--cmp-text-inverse);
      box-shadow: 0 0 0 0 color-mix(in srgb, var(--primaryColor500) 55%, transparent);
      animation: ask 1.6s ease-out 2;
    }
    @keyframes ask {
      to { box-shadow: 0 0 0 12px color-mix(in srgb, var(--primaryColor500) 0%, transparent); }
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
      .form, .reply, .save.ready { transition: none; animation: none; }
    }
  `],
})
export class DemoPromptComponent implements OnInit, OnDestroy {

  /* Typing, the form opening, name, code, description, done. */
  readonly player = new DemoPlayer(6, [1500, 900, 850, 900, 900]);

  private static readonly PROMPT = 'Open a department for Robotics and Automation';

  /** A signal, so each keystroke reaches the view under OnPush. */
  private readonly shown = signal('');

  ngOnInit(): void {
    this.player.play();
    this.type();
  }

  ngOnDestroy(): void {
    if (this.tick !== null) {
      clearInterval(this.tick);
    }
  }

  /** The prompt arriving a character at a time, as somebody would type it. */
  private tick: ReturnType<typeof setInterval> | null = null;

  private type(): void {
    const full = DemoPromptComponent.PROMPT;
    let at = 0;

    this.tick = setInterval(() => {
      at += 1;
      this.shown.set(full.slice(0, at));
      if (at >= full.length && this.tick !== null) {
        clearInterval(this.tick);
        this.tick = null;
      }
    }, 34);
  }

  typed(): string {
    /* Before the sequence starts the box is empty; once it has moved on from
       typing, the whole prompt stands whether or not the timer finished. */
    return this.player.at(0) ? this.shown() : DemoPromptComponent.PROMPT;
  }
}
