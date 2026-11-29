import { DestroyRef, inject, signal } from '@angular/core';

/**
 * A demonstration that plays itself.
 *
 * <p>Each demo on the landing page is a short sequence of steps with a pause
 * between them. This holds which step is showing, moves to the next on a
 * timer, and stops cleanly when the page goes away - three things every one
 * of them needs and none of them should write again.
 *
 * <p>Where the reader has asked for less motion, the sequence does not play:
 * it jumps to the last step, which is the finished state. A demonstration
 * that only makes sense in motion would leave those readers with nothing.
 */
export class DemoPlayer {

  /** Which step is on screen, counted from zero. */
  readonly step = signal(0);

  /** Whether the sequence is running. */
  readonly playing = signal(false);

  /** Whether it has reached the end at least once. */
  readonly finished = signal(false);

  private timer: ReturnType<typeof setTimeout> | null = null;

  private readonly reduced =
    typeof window !== 'undefined'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  constructor(
    /** How many steps the sequence has. */
    private readonly steps: number,
    /** How long each step holds, in milliseconds. */
    private readonly hold: number[],
  ) {
    inject(DestroyRef).onDestroy(() => this.stop());
  }

  /** Starts from the beginning, or shows the end where motion is unwanted. */
  play(): void {
    this.stop();

    if (this.reduced) {
      this.step.set(this.steps - 1);
      this.finished.set(true);
      return;
    }

    this.step.set(0);
    this.finished.set(false);
    this.playing.set(true);
    this.queue();
  }

  stop(): void {
    if (this.timer !== null) {
      clearTimeout(this.timer);
      this.timer = null;
    }
    this.playing.set(false);
  }

  /** True once the sequence has passed the step with this number. */
  past(step: number): boolean {
    return this.step() > step;
  }

  /** True while the sequence is on this step. */
  at(step: number): boolean {
    return this.step() === step;
  }

  /** True once the sequence has reached this step, and from then on. */
  reached(step: number): boolean {
    return this.step() >= step;
  }

  private queue(): void {
    const current = this.step();
    if (current >= this.steps - 1) {
      this.playing.set(false);
      this.finished.set(true);
      return;
    }

    this.timer = setTimeout(() => {
      this.step.set(current + 1);
      this.queue();
    }, this.hold[current] ?? 1200);
  }
}
