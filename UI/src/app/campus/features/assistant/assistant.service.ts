import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { ChatMessage, ChatReply } from './assistant.models';

/**
 * Asks campus-management a question in plain language.
 *
 * The institute is never sent: the server takes it from the access token, so
 * the assistant can only ever answer about the institute the asker belongs to.
 */
@Injectable({ providedIn: 'root' })
export class AssistantService {

  private readonly api = inject(CampusApiService);

  /**
   * Puts a question to the assistant.
   *
   * The history goes with it because the endpoint is stateless - it has to be,
   * or two browser tabs would share one conversation.
   *
   * @param question what was typed
   * @param history  the conversation so far, oldest first
   */
  ask(question: string, history: ChatMessage[]): Observable<ChatReply> {
    return this.api.post<ChatReply>('/campus/assistant/ask', {
      question,
      history: history.map((message) => ({ author: message.author, text: message.text })),
    });
  }
}
