import { Injectable } from '@angular/core';
import { Subject, BehaviorSubject, Observable, from, throwError } from 'rxjs';
import { filter, take, timeout, switchMap } from 'rxjs/operators';
import { Client, IFrame } from '@stomp/stompjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export type ConnectionState = 'connecting' | 'connected' | 'disconnected' | 'error';

export interface ConnectionStatus {
  state: ConnectionState;
  error?: string;
  lastErrorAt?: Date;
}

export interface AiChatResponse {
  message: string;
  templateRoute: string;
  bindingData?: Record<string, unknown>;
  action?: {
    templateRoute?: string;
    entity?: string;
    intent?: string;
    description?: string;
    bindingData?: Record<string, unknown>;
    missingParams?: string[];
    rawResponse?: string;
  };
}

@Injectable({
  providedIn: 'root'
})
export class AiWebSocketService {
  private stompClient: Client | null = null;
  private wsUrl: string;
  private sessionId = '';
  private reconnectAttempts = 0;
  private readonly maxReconnectAttempts = 5;
  private readonly reconnectDelay = 3000;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private isIntentionalDisconnect = false;
  private connectPromise: Promise<void> | null = null;
  private responseSubscription: { unsubscribe: () => void } | null = null;

  private connectionStatusSubject = new BehaviorSubject<ConnectionStatus>({ state: 'disconnected' });
  private responseSubject = new Subject<AiChatResponse>();
  private inboundSubject = new Subject<AiChatResponse>();

  connectionStatus$: Observable<ConnectionStatus> = this.connectionStatusSubject.asObservable();
  /** @deprecated Prefer sendMessageAndWait for request/response pairs */
  response$: Observable<AiChatResponse> = this.responseSubject.asObservable();

  constructor(private authService: AuthService) {
    this.wsUrl = this.resolveWsUrl();
  }

  /** Use dev-server proxy when on ng serve; otherwise hit campus backend directly */
  private resolveWsUrl(): string {
    if (typeof window !== 'undefined' && window.location?.host) {
      const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
      return `${proto}//${window.location.host}/campusIntellect/ws/ai-native`;
    }
    const base = environment.apiUrl.replace(/\/$/, '');
    return base.replace(/^http/, 'ws') + '/ws/ai-native';
  }

  connect(): void {
    void this.ensureConnected().catch(() => undefined);
  }

  /** Resolves when STOMP is connected and session topic is subscribed */
  ensureConnected(): Promise<void> {
    if (this.stompClient?.connected) {
      return Promise.resolve();
    }
    if (this.connectPromise) {
      return this.connectPromise;
    }
    this.isIntentionalDisconnect = false;
    this.connectionStatusSubject.next({ state: 'connecting' });
    this.connectPromise = new Promise<void>((resolve, reject) => {
      this.createAndConnect(resolve, reject);
    });
    return this.connectPromise;
  }

  disconnect(): void {
    this.isIntentionalDisconnect = true;
    this.clearReconnectTimer();
    this.reconnectAttempts = 0;
    this.connectPromise = null;
    this.unsubscribeResponseTopic();
    if (this.stompClient) {
      this.stompClient.deactivate();
      this.stompClient = null;
    }
    this.sessionId = '';
    this.connectionStatusSubject.next({ state: 'disconnected' });
  }

  /**
   * Send chat message and wait for the matching session response (avoids take(1) races).
   */
  sendMessageAndWait(payload: { text: string; [key: string]: unknown }): Observable<AiChatResponse> {
    return from(this.ensureConnected()).pipe(
      switchMap(
        () =>
          new Observable<AiChatResponse>((observer) => {
            const sessionAtSend = this.sessionId;
            const sub = this.inboundSubject
              .pipe(
                filter((r) => !!sessionAtSend),
                take(1),
                timeout(45000)
              )
              .subscribe({
                next: (r) => {
                  observer.next(r);
                  observer.complete();
                },
                error: (err) => observer.error(err),
              });

            const sent = this.sendMessage(payload);
            if (!sent) {
              sub.unsubscribe();
              observer.error(new Error('WebSocket not connected'));
            }
            return () => sub.unsubscribe();
          })
      )
    );
  }

  sendMessage(payload: { text: string; [key: string]: unknown }): boolean {
    if (!this.stompClient?.connected) {
      this.setError('Not connected. Please wait or try again.');
      return false;
    }
    const token = this.authService.getToken();
    const body = { ...payload, sessionId: this.sessionId };
    this.stompClient.publish({
      destination: '/app/ai.chat',
      body: JSON.stringify(body),
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    return true;
  }

  sendPrompt(payload: Record<string, unknown>): boolean {
    if (!this.stompClient?.connected) {
      this.setError('Not connected. Please wait or try again.');
      return false;
    }
    const token = this.authService.getToken();
    const body = { ...payload, sessionId: this.sessionId };
    this.stompClient.publish({
      destination: '/app/ai.prompt',
      body: JSON.stringify(body),
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    return true;
  }

  getSessionId(): string {
    return this.sessionId;
  }

  getConnectionStatus(): ConnectionStatus {
    return this.connectionStatusSubject.getValue();
  }

  isConnected(): boolean {
    return this.stompClient?.connected ?? false;
  }

  private createAndConnect(resolve: () => void, reject: (err: Error) => void): void {
    const token = this.authService.getToken();
    const headers: Record<string, string> = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    if (this.stompClient) {
      this.stompClient.deactivate();
      this.stompClient = null;
    }

    this.stompClient = new Client({
      brokerURL: this.wsUrl,
      reconnectDelay: 0,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      connectHeaders: headers,
      onConnect: () => {
        this.onConnect();
        this.connectPromise = null;
        resolve();
      },
      onStompError: (frame: IFrame) => {
        const msg = frame.headers['message'] || frame.body || 'STOMP error';
        this.connectPromise = null;
        this.setError(msg);
        reject(new Error(msg));
        this.scheduleReconnect();
      },
      onWebSocketClose: () => this.onWebSocketClose(),
      onWebSocketError: () => this.onWebSocketError(),
    });

    this.stompClient.activate();
  }

  private onConnect(): void {
    this.reconnectAttempts = 0;
    this.sessionId = this.generateSessionId();
    this.connectionStatusSubject.next({ state: 'connected' });
    this.subscribeResponseTopic();
  }

  private subscribeResponseTopic(): void {
    this.unsubscribeResponseTopic();
    if (!this.stompClient?.connected || !this.sessionId) {
      return;
    }
    const responseTopic = `/topic/ai.response.${this.sessionId}`;
    this.responseSubscription = this.stompClient.subscribe(responseTopic, (message) => {
      try {
        const body = JSON.parse(message.body);
        const mapped = this.mapInbound(body);
        this.responseSubject.next(mapped);
        this.inboundSubject.next(mapped);
      } catch (e) {
        console.error('Failed to parse AI WebSocket response:', e);
      }
    });
  }

  private unsubscribeResponseTopic(): void {
    this.responseSubscription?.unsubscribe();
    this.responseSubscription = null;
  }

  private mapInbound(body: Record<string, unknown>): AiChatResponse {
    const action = body['action'] as AiChatResponse['action'] | undefined;
    const bindingFromAction = action?.bindingData;
    const bindingFromRoot = body['bindingData'];
    const bindingData =
      (bindingFromRoot && typeof bindingFromRoot === 'object' ? bindingFromRoot : null) ??
      (bindingFromAction && typeof bindingFromAction === 'object' ? bindingFromAction : null) ??
      undefined;

    return {
      message: String(body['message'] ?? ''),
      templateRoute: String(body['templateRoute'] ?? ''),
      bindingData: bindingData as Record<string, unknown> | undefined,
      action: action
        ? {
            ...action,
            bindingData: (action.bindingData ?? bindingData) as Record<string, unknown> | undefined,
          }
        : undefined,
    };
  }

  private generateSessionId(): string {
    return 'ci-' + Date.now().toString(36) + '-' + Math.random().toString(36).substring(2, 11);
  }

  private onWebSocketClose(): void {
    this.connectPromise = null;
    this.unsubscribeResponseTopic();
    if (!this.isIntentionalDisconnect) {
      this.connectionStatusSubject.next({
        state: 'disconnected',
        error: 'Connection closed',
        lastErrorAt: new Date(),
      });
      this.scheduleReconnect();
    }
  }

  private onWebSocketError(): void {
    this.setError('WebSocket connection failed — check campus backend on port 8081');
  }

  private setError(message: string): void {
    this.connectionStatusSubject.next({
      state: 'error',
      error: message,
      lastErrorAt: new Date(),
    });
  }

  private scheduleReconnect(): void {
    if (this.isIntentionalDisconnect || this.reconnectAttempts >= this.maxReconnectAttempts) {
      if (this.reconnectAttempts >= this.maxReconnectAttempts) {
        this.setError('WebSocket unavailable — using REST fallback');
      }
      return;
    }
    this.clearReconnectTimer();
    this.reconnectAttempts++;
    this.connectionStatusSubject.next({
      state: 'connecting',
      error: `Reconnecting (${this.reconnectAttempts}/${this.maxReconnectAttempts})…`,
      lastErrorAt: new Date(),
    });
    this.reconnectTimer = setTimeout(() => {
      void this.ensureConnected().catch(() => undefined);
    }, this.reconnectDelay);
  }

  private clearReconnectTimer(): void {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }
}
