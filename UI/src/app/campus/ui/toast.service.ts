import { inject, Injectable, signal } from '@angular/core';
import { EmbeddingService } from '../core/embedding.service';

export type ToastTone = 'success' | 'danger' | 'info';

/** One message on screen. */
export interface Toast {
  id: number;
  tone: ToastTone;
  message: string;
}

/**
 * Short confirmations about an action that has just finished.
 *
 * A save that succeeds has to say so somewhere. Without this, the only signal
 * is the list redrawing, which looks the same as nothing having happened.
 *
 * Failures that belong to a field stay on the field; this is for the ones that
 * belong to the action, such as a delete that the server refused.
 *
 * Where the message is drawn depends on who is hosting us. Standalone, it goes
 * in our own stack at the top of the page. Inside the campus-core shell the
 * message is handed to the shell instead, so it appears beside the user's
 * profile with core's own messages: a confirmation drawn inside the frame
 * looks like part of the form that was just submitted, and a form that has
 * closed cannot report anything.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {

  /** How long a message stays, in milliseconds. */
  private static readonly LIFETIME_MS = 4000;

  /** The contract the shell listens for. Changing it means changing both. */
  private static readonly SHELL_MESSAGE = 'shell:notify';

  private readonly embedding = inject(EmbeddingService);

  private readonly items = signal<readonly Toast[]>([]);

  /** The messages currently on screen, oldest first. Empty while embedded. */
  readonly toasts = this.items.asReadonly();

  private nextId = 1;

  /** The shell's origin, or null when we are not framed by it. */
  private readonly shellOrigin: string | null;

  constructor() {
    this.shellOrigin = this.embedding.embedded ? ToastService.hostOrigin() : null;
  }

  success(message: string): void {
    this.show(message, 'success');
  }

  failure(message: string): void {
    this.show(message, 'danger');
  }

  show(message: string, tone: ToastTone = 'info'): void {
    if (this.handedToShell(message, tone)) {
      return;
    }
    this.draw(message, tone);
  }

  dismiss(id: number): void {
    this.items.update((current) => current.filter((toast) => toast.id !== id));
  }

  /**
   * Asks the shell to show the message in its own area.
   *
   * Returns false when there is no shell to ask - standalone, or framed by
   * something whose origin we cannot work out - so the caller falls back to
   * drawing it here rather than losing it.
   */
  private handedToShell(message: string, tone: ToastTone): boolean {
    if (!this.shellOrigin) {
      return false;
    }
    try {
      window.parent.postMessage({
        type: ToastService.SHELL_MESSAGE,
        tone: tone === 'danger' ? 'error' : 'success',
        message,
      }, this.shellOrigin);
      return true;
    } catch {
      // A cross-origin parent that refuses the message is not worth failing
      // the action over; show it here instead.
      return false;
    }
  }

  /** Puts the message in our own stack, and takes it away again on its own. */
  private draw(message: string, tone: ToastTone): void {
    const id = this.nextId++;
    this.items.update((current) => [...current, { id, tone, message }]);
    setTimeout(() => this.dismiss(id), ToastService.LIFETIME_MS);
  }

  /**
   * The origin of the page that framed us.
   *
   * postMessage needs an exact origin: `*` would hand the message to whatever
   * happens to be hosting the frame, and these messages are the user's.
   * The referrer is the shell's own URL, since the shell is what navigated
   * this frame.
   */
  private static hostOrigin(): string | null {
    try {
      if (window.parent === window || !document.referrer) {
        return null;
      }
      return new URL(document.referrer).origin;
    } catch {
      return null;
    }
  }
}
