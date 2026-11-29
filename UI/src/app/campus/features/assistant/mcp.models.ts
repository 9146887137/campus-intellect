/** One tool, as the server describes itself. */
export interface McpTool {
  name: string;
  title: string;
  description: string;
  inputSchema: {
    type: string;
    properties: Record<string, { type: string; description: string }>;
    required: string[];
  };
}

/** One block of a tool's answer. */
export interface McpContent {
  type: 'text' | 'resource';
  text?: string;
  resource?: { uri: string; mimeType: string; text: string };
}

/** What a tools/call returns. */
export interface McpToolResult {
  content: McpContent[];
  structuredContent?: Record<string, unknown>;
  isError?: boolean;
}

/** The JSON-RPC envelope coming back. */
export interface McpResponse<T> {
  jsonrpc: string;
  id: number | string | null;
  result?: T;
  error?: { code: number; message: string };
}

/** Who said a thing in the console. */
export type ConsoleAuthor = 'USER' | 'SERVER';

/** What the renderer draws, where the tool sent a program for it. */
export interface RenderedAnswer {
  /** The HTML card, for a client with nothing but a frame. */
  html?: string;
  /** OpenUI Lang source, for a client with a renderer. */
  openUi?: string;
}

/** One turn in the console. */
export interface ConsoleTurn {
  id: string;
  author: ConsoleAuthor;
  /** What was typed, or what the server said in words. */
  text: string;
  sentAt: string;
  /** The tool this turn called, where it called one. */
  tool?: string;
  /** The HTML the server sent to render, where it sent any. */
  html?: string;
  /** The OpenUI program the server sent, where it sent one. */
  openUi?: string;
  /** The whole JSON-RPC exchange, for reading when something looks wrong. */
  raw?: string;
  failed?: boolean;
}
