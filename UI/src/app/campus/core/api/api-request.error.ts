/**
 * A failed API call, with everything a screen needs to react to it.
 *
 * A plain Error carries only a message, which is enough to show a banner and
 * nothing else. A form needs to know *which* fields the server rejected so it
 * can mark them, and a caller sometimes needs the status to tell "not found"
 * from "you may not". Both are kept here rather than parsed back out of the
 * message text.
 */
export class ApiRequestError extends Error {

  /** HTTP status, or 0 when the server could not be reached. */
  readonly status: number;

  /** The server's own code, such as DUPLICATE_RESOURCE. Empty when it sent none. */
  readonly errorCode: string;

  /** Field name to message, on a validation failure. Empty otherwise. */
  readonly fields: Readonly<Record<string, string>>;

  constructor(message: string, status: number, errorCode = '', fields: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiRequestError';
    this.status = status;
    this.errorCode = errorCode;
    this.fields = fields;
  }

  /** Whether the server rejected particular fields, rather than the request as a whole. */
  get hasFieldErrors(): boolean {
    return Object.keys(this.fields).length > 0;
  }
}
