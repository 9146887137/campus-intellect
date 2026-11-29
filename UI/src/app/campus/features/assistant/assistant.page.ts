import { DatePipe } from '@angular/common';
import {
  AfterViewChecked, ChangeDetectionStrategy, Component, ElementRef, OnInit, ViewChild,
  inject, signal,
} from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { TranslatePipe } from '../../core/i18n/translate.pipe';
import { TranslationService } from '../../core/i18n/translation.service';
import { ButtonComponent } from '../../ui/button.component';
import { CardComponent } from '../../ui/card.component';
import { IconComponent } from '../../ui/icon.component';
import { PageHeaderComponent } from '../../ui/page-header.component';
import { OpenUiRendererComponent } from '../../shared/openui/openui-renderer.component';
import { ConsoleTurn, McpContent, McpTool } from './mcp.models';
import { McpService } from './mcp.service';

/**
 * A console onto this institute's Model Context Protocol server.
 *
 * <p>Not a chatbot. Every answer on this screen is a tool this server ran
 * against real records, and the exchange that produced it can be opened and
 * read underneath. What is being tested here is the protocol and what a
 * client makes of a tool's answer - so inventing a conversational layer over
 * it would hide the thing the screen exists to show.
 *
 * <p>A tool answers in three registers at once: words for a reader or a
 * model, an HTML resource for a client that renders, and the figures as
 * structured content. The card below each answer is the server's own HTML,
 * shown in a sandboxed frame exactly as another client would show it.
 */
@Component({
  selector: 'cmp-assistant-page',
  standalone: true,
  imports: [
    ButtonComponent, CardComponent, DatePipe, IconComponent, OpenUiRendererComponent,
    PageHeaderComponent, ReactiveFormsModule, TranslatePipe,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <cmp-page-header
      [title]="'CI_MCP_TITLE' | t"
      [description]="'CI_MCP_DESCRIPTION' | t"
    >
      <span class="server" [class.up]="connected()">
        <cmp-icon [name]="connected() ? 'check-circle-bold' : 'warning-bold'" [size]="14" />
        {{ connected() ? serverName() : ('CI_MCP_DISCONNECTED' | t) }}
      </span>
    </cmp-page-header>

    <div class="split">
      <!-- What the server says it can do, read from the server rather than
           listed here: a console that hard-codes the catalogue stops being a
           test of the catalogue. -->
      <cmp-card>
        <h2>{{ 'CI_MCP_TOOLS' | t }}</h2>
        @if (tools().length === 0) {
          <p class="muted">{{ 'CI_MCP_NO_TOOLS' | t }}</p>
        }
        <ul class="tools">
          @for (tool of tools(); track tool.name) {
            <li>
              <button type="button" (click)="useTool(tool)">
                <span class="tool-name">{{ tool.title }}</span>
                <code>{{ tool.name }}</code>
                <span class="tool-text">{{ tool.description }}</span>
                @if (tool.inputSchema.required.length > 0) {
                  <span class="tool-args">
                    {{ 'CI_MCP_NEEDS' | t }} {{ tool.inputSchema.required.join(', ') }}
                  </span>
                }
              </button>
            </li>
          }
        </ul>
      </cmp-card>

      <cmp-card flush fill>
        <div class="thread" #thread role="log">
          @if (turns().length === 0) {
            <div class="intro">
              <cmp-icon name="chats-circle-bold" [size]="20" />
              <h3>{{ 'CI_MCP_INTRO_TITLE' | t }}</h3>
              <p>{{ 'CI_MCP_INTRO' | t }}</p>
              <ul class="examples">
                @for (example of examples; track example) {
                  <li><button type="button" (click)="run(example)"><code>{{ example }}</code></button></li>
                }
              </ul>
            </div>
          }

          @for (turn of turns(); track turn.id) {
            <article class="turn" [class.mine]="turn.author === 'USER'" [class.failed]="turn.failed">
              <header>
                <span class="who">
                  {{ (turn.author === 'USER' ? 'CI_MCP_YOU' : 'CI_MCP_SERVER') | t }}
                  @if (turn.tool) { · <code>{{ turn.tool }}</code> }
                </span>
                <time>{{ turn.sentAt | date: 'HH:mm:ss' }}</time>
              </header>

              <p class="said">{{ turn.text }}</p>

              <!-- Two renderings of one answer. The OpenUI program is drawn
                   by this application's own components, so it is themed, it
                   scrolls with the page and its buttons are live. The HTML is
                   the same answer for a client with nothing but a frame, and
                   is sandboxed with no allow- flags: a tool result is data
                   from a server, and data does not run script in this page. -->
              @if (turn.openUi || turn.html) {
                <div class="render-head">
                  @if (turn.openUi) {
                    <button
                      type="button"
                      [class.on]="viewOf(turn) === 'OPENUI'"
                      (click)="showAs(turn, 'OPENUI')"
                    >{{ 'CI_MCP_AS_OPENUI' | t }}</button>
                  }
                  @if (turn.html) {
                    <button
                      type="button"
                      [class.on]="viewOf(turn) === 'HTML'"
                      (click)="showAs(turn, 'HTML')"
                    >{{ 'CI_MCP_AS_HTML' | t }}</button>
                  }
                  @if (turn.openUi) {
                    <button
                      type="button"
                      [class.on]="viewOf(turn) === 'SOURCE'"
                      (click)="showAs(turn, 'SOURCE')"
                    >{{ 'CI_MCP_AS_SOURCE' | t }}</button>
                  }
                </div>

                @switch (viewOf(turn)) {
                  @case ('OPENUI') {
                    <maip-openui-renderer
                      class="openui"
                      [source]="turn.openUi"
                      (submit)="onCardSubmit($event)"
                    />
                  }
                  @case ('SOURCE') {
                    <pre class="source">{{ turn.openUi }}</pre>
                  }
                  @default {
                    <iframe
                      class="rendered"
                      sandbox
                      [srcdoc]="trust(turn.html ?? '')"
                      [title]="'CI_MCP_RENDERED' | t"
                    ></iframe>
                  }
                }
              }

              @if (turn.raw) {
                <details>
                  <summary>{{ 'CI_MCP_RAW' | t }}</summary>
                  <pre>{{ turn.raw }}</pre>
                </details>
              }
            </article>
          }
        </div>

        <form class="composer" (ngSubmit)="send()">
          <input
            type="text"
            [formControl]="entry"
            [placeholder]="'CI_MCP_PLACEHOLDER' | t"
            [attr.aria-label]="'CI_MCP_PLACEHOLDER' | t"
          />
          <cmp-button type="submit" variant="primary" [busy]="running()">
            {{ 'CI_MCP_RUN' | t }}
          </cmp-button>
        </form>
      </cmp-card>
    </div>
  `,
  styles: [`
    :host { display: flex; flex-direction: column; gap: var(--cmp-s4); flex: 1; min-height: 0; }

    .server {
      display: inline-flex; align-items: center; gap: var(--cmp-s2);
      font: var(--cmp-caption); color: var(--cmp-text-muted);
    }
    .server.up { color: var(--statusSuccess); }

    .split {
      display: grid; grid-template-columns: minmax(260px, 340px) minmax(0, 1fr);
      gap: var(--cmp-s4); flex: 1; min-height: 0;
    }
    @media (max-width: 1080px) { .split { grid-template-columns: 1fr; } }

    h2 { margin: 0 0 var(--cmp-s3); font: var(--cmp-h3); font-weight: 600; }
    .muted { font: var(--cmp-small); color: var(--cmp-text-muted); }

    .tools { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: var(--cmp-s2); }
    .tools button {
      width: 100%; text-align: left; cursor: pointer;
      display: flex; flex-direction: column; gap: 2px;
      padding: var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-md);
      background: var(--cmp-surface);
    }
    .tools button:hover { border-color: var(--primaryColor300); background: var(--primaryColor50); }
    .tool-name { font: var(--cmp-small); font-weight: 600; color: var(--cmp-text); }
    .tool-text { font: var(--cmp-caption); color: var(--cmp-text-secondary); }
    .tool-args { font: var(--cmp-caption); color: var(--cmp-text-muted); }
    code { font-family: var(--cmp-font-mono, monospace); font-size: 11.5px; color: var(--primaryColor600); }

    .thread { flex: 1; min-height: 0; overflow-y: auto; padding: var(--cmp-s4); display: flex; flex-direction: column; gap: var(--cmp-s3); }

    .intro { text-align: center; color: var(--cmp-text-secondary); padding: var(--cmp-s6) 0; }
    .intro h3 { margin: var(--cmp-s2) 0 0; font: var(--cmp-h3); color: var(--cmp-text); }
    .intro p { margin: var(--cmp-s2) auto 0; max-width: 52ch; font: var(--cmp-small); }
    .examples { list-style: none; margin: var(--cmp-s4) 0 0; padding: 0; display: flex; flex-wrap: wrap; gap: var(--cmp-s2); justify-content: center; }
    .examples button {
      cursor: pointer; padding: 6px var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-full);
      background: var(--cmp-surface);
    }
    .examples button:hover { border-color: var(--primaryColor300); background: var(--primaryColor50); }

    .turn {
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-lg);
      padding: var(--cmp-s3) var(--cmp-s4); background: var(--cmp-surface);
    }
    .turn.mine { background: var(--cmp-surface-sunken); }
    .turn.failed { border-color: var(--statusDanger); }
    .turn header { display: flex; justify-content: space-between; gap: var(--cmp-s3); margin-bottom: var(--cmp-s2); }
    .who { font: var(--cmp-caption); font-weight: 600; color: var(--cmp-text-muted); }
    time { font: var(--cmp-caption); color: var(--cmp-text-muted); font-variant-numeric: tabular-nums; }
    .said { margin: 0; font: var(--cmp-small); color: var(--cmp-text); white-space: pre-wrap; }

    /* The three renderings sit under one switch, so the answer does not jump
       about when a reader looks at it another way. */
    .render-head { display: flex; gap: var(--cmp-s2); margin-top: var(--cmp-s3); }
    .render-head button {
      cursor: pointer; padding: 3px var(--cmp-s3);
      border: 1px solid var(--cmp-border-subtle); border-radius: var(--cmp-r-full);
      background: var(--cmp-surface);
      font: var(--cmp-caption); color: var(--cmp-text-secondary);
    }
    .render-head button.on {
      border-color: var(--primaryColor400); background: var(--primaryColor50);
      color: var(--primaryColor600); font-weight: 600;
    }
    .openui { display: block; margin-top: var(--cmp-s3); }
    .source {
      margin-top: var(--cmp-s3); padding: var(--cmp-s3);
      background: var(--cmp-surface-sunken); border-radius: var(--cmp-r-md);
      font-size: 11.5px; overflow-x: auto;
    }

    .rendered {
      width: 100%; min-height: 220px; margin-top: var(--cmp-s3);
      border: 0; border-radius: var(--cmp-r-md); background: #fff;
    }

    details { margin-top: var(--cmp-s3); }
    summary { cursor: pointer; font: var(--cmp-caption); color: var(--cmp-text-muted); }
    pre {
      margin: var(--cmp-s2) 0 0; padding: var(--cmp-s3);
      background: var(--cmp-surface-sunken); border-radius: var(--cmp-r-md);
      font-size: 11.5px; overflow-x: auto; max-height: 260px;
    }

    .composer {
      display: flex; gap: var(--cmp-s2);
      padding: var(--cmp-s3) var(--cmp-s4);
      border-top: 1px solid var(--cmp-border-subtle);
    }
    .composer input {
      flex: 1; height: 36px; padding: 0 var(--cmp-s3);
      border: 1px solid var(--cmp-border); border-radius: var(--cmp-r-sm);
      font: var(--cmp-small); color: var(--cmp-text); background: var(--cmp-surface);
    }
    .composer input:focus-visible { outline: none; box-shadow: var(--cmp-focus-ring); }
  `],
})
export class AssistantPage implements OnInit, AfterViewChecked {

  private readonly mcp = inject(McpService);
  private readonly translations = inject(TranslationService);
  private readonly sanitizer = inject(DomSanitizer);

  @ViewChild('thread') private thread?: ElementRef<HTMLElement>;

  readonly tools = signal<McpTool[]>([]);
  readonly turns = signal<ConsoleTurn[]>([]);
  readonly running = signal(false);
  readonly connected = signal(false);
  readonly serverName = signal('');

  readonly entry = new FormControl('');

  /** Which rendering each answer is showing, where the reader has chosen. */
  private readonly views = signal<Map<string, 'OPENUI' | 'HTML' | 'SOURCE'>>(new Map());

  /** Calls worth having on hand, in the form the box accepts. */
  readonly examples = [
    'admissions_funnel',
    'find_applications {"stage":"ENROLLED"}',
    'student_profile {"studentCode":"DIT-STU-0016"}',
  ];

  private scrollWanted = false;

  ngOnInit(): void {
    this.mcp.initialize().subscribe({
      next: (response) => {
        const info = (response.result as { serverInfo?: { title?: string } })?.serverInfo;
        this.connected.set(response.error === undefined);
        this.serverName.set(info?.title ?? 'MCP');
        this.loadTools();
      },
      error: () => this.connected.set(false),
    });
  }

  ngAfterViewChecked(): void {
    if (this.scrollWanted && this.thread) {
      this.thread.nativeElement.scrollTop = this.thread.nativeElement.scrollHeight;
      this.scrollWanted = false;
    }
  }

  private loadTools(): void {
    this.mcp.tools().subscribe({
      next: (tools) => this.tools.set(tools),
      error: () => this.tools.set([]),
    });
  }

  /** Puts a tool's name in the box, with a skeleton of what it needs. */
  useTool(tool: McpTool): void {
    const required = tool.inputSchema.required;
    const skeleton = required.length === 0
      ? tool.name
      : `${tool.name} {${required.map((name) => `"${name}":""`).join(',')}}`;
    this.entry.setValue(skeleton);
  }

  run(line: string): void {
    this.entry.setValue(line);
    this.send();
  }

  /**
   * Runs what is in the box.
   *
   * <p>The line is {@code tool_name} followed by optional JSON arguments.
   * Deliberately literal: this console is for seeing what the server does
   * with a call, and guessing at a tool from a sentence would put a layer of
   * guesswork between the two.
   */
  send(): void {
    const line = (this.entry.value ?? '').trim();
    if (line === '' || this.running()) {
      return;
    }

    const space = line.indexOf(' ');
    const name = space === -1 ? line : line.slice(0, space);
    const rest = space === -1 ? '' : line.slice(space + 1).trim();

    let args: Record<string, unknown> = {};
    if (rest !== '') {
      try {
        args = JSON.parse(rest) as Record<string, unknown>;
      } catch {
        this.say('USER', line);
        this.say('SERVER', this.translations.translate('CI_MCP_BAD_JSON'), { failed: true });
        this.entry.setValue('');
        return;
      }
    }

    this.say('USER', line);
    this.entry.setValue('');
    this.running.set(true);

    this.mcp.call(name, args).subscribe({
      next: (response) => {
        this.running.set(false);

        if (response.error) {
          this.say('SERVER', `${response.error.message} (${response.error.code})`,
            { tool: name, failed: true, raw: JSON.stringify(response, null, 2) });
          return;
        }

        const content = response.result?.content ?? [];
        this.say('SERVER', this.textOf(content), {
          tool: name,
          html: this.resourceOf(content, 'text/html'),
          openUi: this.resourceOf(content, 'application/vnd.openui'),
          raw: JSON.stringify(response, null, 2),
        });
      },
      error: (error: Error) => {
        this.running.set(false);
        this.say('SERVER', error.message
          || this.translations.translate('CI_STATE_FAILED'), { tool: name, failed: true });
      },
    });
  }

  /** The words a reader or a model would take the answer from. */
  private textOf(content: McpContent[]): string {
    return content
      .filter((block) => block.type === 'text' && block.text)
      .map((block) => block.text)
      .join('\n\n') || this.translations.translate('CI_MCP_NO_TEXT');
  }

  /** One of the resources the tool sent, by what it is. */
  private resourceOf(content: McpContent[], mimeType: string): string | undefined {
    const resource = content.find(
      (block) => block.type === 'resource' && block.resource?.mimeType === mimeType);
    return resource?.resource?.text;
  }

  /**
   * Which rendering of an answer is on screen.
   *
   * <p>The drawn one by default where there is a program to draw, because
   * that is the one a reader wants; the frame is what a client without a
   * renderer would show, and the source is for checking what the server
   * actually emitted.
   */
  viewOf(turn: ConsoleTurn): 'OPENUI' | 'HTML' | 'SOURCE' {
    return this.views().get(turn.id) ?? (turn.openUi ? 'OPENUI' : 'HTML');
  }

  showAs(turn: ConsoleTurn, view: 'OPENUI' | 'HTML' | 'SOURCE'): void {
    this.views.update((views) => new Map(views).set(turn.id, view));
  }

  /**
   * A button or form inside a drawn card was used.
   *
   * <p>Put back into the box rather than run: a card that called a tool the
   * moment it was clicked would be a card acting on this institute's records
   * without anybody reading what it was about to do.
   */
  onCardSubmit(submission: { action: string; values?: Record<string, unknown> }): void {
    const args = submission.values && Object.keys(submission.values).length > 0
      ? ` ${JSON.stringify(submission.values)}`
      : '';
    this.entry.setValue(`${submission.action}${args}`);
  }

  private say(author: 'USER' | 'SERVER', text: string,
              extra: Partial<ConsoleTurn> = {}): void {
    this.turns.update((turns) => [...turns, {
      id: `${Date.now()}-${turns.length}`,
      author,
      text,
      sentAt: new Date().toISOString(),
      ...extra,
    }]);
    this.scrollWanted = true;
  }

  /**
   * Hands the server's markup to the frame.
   *
   * <p>Trusted only in the sense that Angular stops stripping it; the frame
   * it goes into is sandboxed with nothing allowed, so it cannot run script,
   * reach this page, or navigate anywhere.
   */
  trust(html: string): SafeHtml {
    return this.sanitizer.bypassSecurityTrustHtml(html);
  }
}
