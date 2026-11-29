/** Who said a thing. */
export type ChatAuthor = 'USER' | 'ASSISTANT';

/** One turn in a conversation. */
export interface ChatMessage {
  id: string;
  author: ChatAuthor;
  text: string;
  /** ISO timestamp, as the server records it. */
  sentAt: string;
  /**
   * Where the answer came from, when the assistant cites its working. Empty
   * for a question, and for an answer that cited nothing.
   */
  sources?: ChatSource[];
}

/** A record the assistant used to answer. */
export interface ChatSource {
  label: string;
  /** Route into this application, when the record has a page. */
  route?: string;
}

/** What the API returns for one question. */
export interface ChatReply {
  message: ChatMessage;
}
