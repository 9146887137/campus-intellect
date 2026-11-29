import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { Batch, BatchRequest } from '../../core/models/campus.models';

/** A code proposed for a batch that does not exist yet. */
export interface BatchCodeSuggestion {
  code: string;
  attemptsTried: number;
}

/**
 * The intake groups a programme takes, from campus-management.
 *
 * A batch is what both ways into the product have to name - an offer puts
 * somebody into one, and entering an existing student picks one - so this is
 * the service every student screen reaches for.
 */
@Injectable({ providedIn: 'root' })
export class BatchService {

  private static readonly PATH = '/campus/batches';

  private readonly api = inject(CampusApiService);

  /**
   * The batches of this institute, newest intake first.
   *
   * @param programPublicId narrow to one programme
   * @param activeOnly      only the ones still running, for a picker
   */
  findAll(programPublicId?: string, activeOnly = false): Observable<Batch[]> {
    return this.api.get<Batch[]>(BatchService.PATH, {
      programPublicId,
      activeOnly,
    });
  }

  findById(publicId: string): Observable<Batch> {
    return this.api.get<Batch>(`${BatchService.PATH}/${publicId}`);
  }

  /** A code this institution does not use yet, built from the programme and the year. */
  suggestCode(programPublicId: string): Observable<BatchCodeSuggestion> {
    return this.api.get<BatchCodeSuggestion>(`${BatchService.PATH}/code-suggestion`, {
      programPublicId,
    });
  }

  create(request: BatchRequest): Observable<Batch> {
    return this.api.post<Batch>(BatchService.PATH, request);
  }

  update(publicId: string, request: BatchRequest): Observable<Batch> {
    return this.api.put<Batch>(`${BatchService.PATH}/${publicId}`, request);
  }

  /** Marks it finished. Not a delete: the students in it still point at it. */
  complete(publicId: string): Observable<Batch> {
    return this.api.delete<Batch>(`${BatchService.PATH}/${publicId}`);
  }
}
