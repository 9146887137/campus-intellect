/**
 * What a page knows about a request it has made.
 *
 * A list is never just an array. It is loading, or it failed, or it succeeded
 * and happens to be empty, or it succeeded with rows - and those four look
 * different on screen. Modelling them as one type means a page cannot
 * accidentally render an empty table while the request is still in flight, or
 * show "no students" when what actually happened is that the server returned
 * 500.
 */
export type AsyncState<T> =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'loaded'; value: T }
  | { status: 'failed'; message: string };

export const idle = (): AsyncState<never> => ({ status: 'idle' });
export const loading = (): AsyncState<never> => ({ status: 'loading' });
export const loaded = <T>(value: T): AsyncState<T> => ({ status: 'loaded', value });
export const failed = (message: string): AsyncState<never> => ({ status: 'failed', message });
