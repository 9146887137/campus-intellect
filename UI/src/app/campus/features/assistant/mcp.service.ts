import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { McpResponse, McpTool, McpToolResult } from './mcp.models';

/**
 * This institute's Model Context Protocol server, as the browser sees it.
 *
 * <p>JSON-RPC, so there is one endpoint and the method travels in the body.
 * The id is counted up here rather than being random: a console that shows
 * the raw exchange is easier to read when the ids are 1, 2, 3.
 */
@Injectable({ providedIn: 'root' })
export class McpService {

  private static readonly PATH = '/campus/mcp';

  private readonly api = inject(CampusApiService);

  private nextId = 1;

  /** What the server is, and what it says it can do. */
  initialize(): Observable<McpResponse<unknown>> {
    return this.rpc('initialize', {
      protocolVersion: '2024-11-05',
      capabilities: {},
      clientInfo: { name: 'campus-intellect-console', version: '1.0.0' },
    });
  }

  /** The tools on offer. */
  tools(): Observable<McpTool[]> {
    return this.rpc<{ tools: McpTool[] }>('tools/list', {}).pipe(
      map((response) => response.result?.tools ?? []),
    );
  }

  /** Runs one, with the arguments as the caller gave them. */
  call(name: string, args: Record<string, unknown>): Observable<McpResponse<McpToolResult>> {
    return this.rpc<McpToolResult>('tools/call', { name, arguments: args });
  }

  /**
   * One JSON-RPC call.
   *
   * <p>An error comes back inside a 200, because that is what the protocol
   * says: the transport succeeded and the method failed. Callers read
   * {@code error} rather than catching.
   */
  private rpc<T>(method: string, params: Record<string, unknown>): Observable<McpResponse<T>> {
    return this.api.post<McpResponse<T>>(McpService.PATH, {
      jsonrpc: '2.0',
      id: this.nextId++,
      method,
      params,
    });
  }
}
