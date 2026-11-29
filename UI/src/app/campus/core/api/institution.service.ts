import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from './campus-api.service';

/** An institution of the caller's institute, as the API returns one. */
export interface Institution {
  publicId: string;
  code: string;
  name: string;
  shortName: string | null;
  status: string;
}

/**
 * The institutions this institute runs.
 *
 * <p>Read for the one thing a screen needs them for: putting the right name
 * at the head of a letter. An institution's own name is not something this
 * product should hard-code or ask an operator to type onto an offer.
 */
@Injectable({ providedIn: 'root' })
export class InstitutionService {

  private readonly api = inject(CampusApiService);

  findAll(): Observable<Institution[]> {
    return this.api.get<Institution[]>('/campus/institutions');
  }
}
