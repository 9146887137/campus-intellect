import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { ApiRequestError } from '../../core/api/api-request.error';

/** One person, as campus-core holds them. */
export interface CoreUser {
  userId: number;
  sourceSystem: string | null;
  firstName: string | null;
  middleName: string | null;
  lastName: string | null;
  fullName: string | null;
  dateOfBirth: string | null;
  gender: string | null;
  keycloakId: string | null;
  status: string | null;
  contactDetails: { email?: string | null; mobileNumber?: string | null } | null;
  institutionRoles: CoreRole[];
  createdDate: string | null;
  updatedDate: string | null;
}

/** One role a person holds at one institution. */
export interface CoreRole {
  institutionRoleId: number;
  baseUserId: number | null;
  role: string | null;
  roleCode: string | null;
  institutionCode: string | null;
  institutionName: string | null;
  departmentName: string | null;
  designation: string | null;
  roleStatus: string | null;
  primaryRole: boolean | null;
  appointmentDate: string | null;
}

/** What core returns for a page of anything. */
export interface CorePage<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** The filters the roles list accepts. Core narrows on these and no others. */
export interface CoreRoleQuery {
  role?: string;
  institutionCode?: string;
  departmentName?: string;
  roleStatus?: string;
  page?: number;
  size?: number;
}

/** The filters the people list accepts. */
export interface CoreUserQuery {
  name?: string;
  role?: string;
  status?: string;
  sourceSystem?: string;
  page?: number;
  size?: number;
}

/**
 * What core accepts when a role is granted or changed.
 *
 * <p>{@code baseUserId} and {@code role} are required by core on both verbs,
 * even on an update that changes neither: the role type decides which status
 * values are legal, so the server resolves it before validating the rest.
 * Every other field left undefined is left as it stands - core applies a
 * partial payload rather than clearing what it was not sent.
 */
export interface CoreRoleRequest {
  baseUserId: number;
  role: string;
  roleCode?: string | null;
  institutionCode?: string | null;
  institutionName?: string | null;
  departmentName?: string | null;
  className?: string | null;
  roleStatus?: string | null;
  designation?: string | null;
  qualification?: string | null;
  specialization?: string | null;
  experience?: string | null;
  appointmentDate?: string | null;
  primaryRole?: boolean | null;
}

/** One institute the signed-in person holds a role at. */
export interface CoreMembership {
  instituteId: number;
  instituteCode: string | null;
  instituteName: string | null;
  role: string | null;
  roleCode: string | null;
  roleStatus: string | null;
  departmentName: string | null;
  primaryRole: boolean | null;
}

/** Who the caller is, and where they belong. */
export interface CoreMyInstitutes {
  userId: number;
  keycloakId: string | null;
  fullName: string | null;
  primaryInstituteId: number | null;
  primaryInstituteCode: string | null;
  institutes: CoreMembership[];
}

/**
 * The people and roles campus-core holds.
 *
 * <p>A separate service from {@code CampusApiService} because it talks to a
 * separate product: core owns who a person is and what they may do, and
 * campus-management owns what the institute does with them. Pointing one
 * client at both addresses would blur a line that the two services keep
 * carefully.
 */
@Injectable({ providedIn: 'root' })
export class CoreAdminService {

  private readonly http = inject(HttpClient);
  private readonly base = environment.coreApiBaseUrl.replace(/\/+$/, '');

  /** The people at this institute, newest first by default. */
  users(query: CoreUserQuery = {}): Observable<CorePage<CoreUser>> {
    return this.get<CorePage<CoreUser>>('/campus/users', {
      name: query.name,
      role: query.role,
      status: query.status,
      sourceSystem: query.sourceSystem,
      page: query.page ?? 0,
      size: query.size ?? 25,
    });
  }

  user(userId: number): Observable<CoreUser> {
    return this.get<CoreUser>(`/campus/users/${userId}`);
  }

  /** Every role a person holds, across institutions. */
  rolesFor(userId: number): Observable<CoreRole[]> {
    return this.get<CoreRole[]>(`/campus/institution-roles/by-user/${userId}`);
  }

  /** The roles on record, narrowed the way core allows. */
  roles(query: CoreRoleQuery = {}): Observable<CorePage<CoreRole>> {
    return this.get<CorePage<CoreRole>>('/campus/institution-roles', {
      role: query.role,
      institutionCode: query.institutionCode,
      departmentName: query.departmentName,
      roleStatus: query.roleStatus,
      page: query.page ?? 0,
      size: query.size ?? 100,
      sortBy: 'institutionRoleId',
      sortDir: 'desc',
    });
  }

  /** Which institutes the signed-in person belongs to. */
  myInstitutes(): Observable<CoreMyInstitutes> {
    return this.get<CoreMyInstitutes>('/campus/users/me/institutes');
  }

  // =====================================================================
  // Writes
  //
  // A role is what one person may do, so these three calls are the whole of
  // "update permissions". Core keeps no separate permission table: the role,
  // the institute it is held at and its status together decide what every
  // application in the platform shows that person.
  // =====================================================================

  /**
   * Grants a role.
   *
   * <p>Core reactivates a role the person previously held and had revoked
   * rather than failing on the unique key, so re-granting is safe. Granting
   * one they already hold live is a 409, and the message names the role to
   * edit instead.
   */
  grantRole(request: CoreRoleRequest): Observable<CoreRole> {
    return this.send<CoreRole>('POST', '/campus/institution-roles', request);
  }

  /** Changes a role in place. The role type itself is never moved. */
  updateRole(institutionRoleId: number, request: CoreRoleRequest): Observable<CoreRole> {
    return this.send<CoreRole>('PUT', `/campus/institution-roles/${institutionRoleId}`, request);
  }

  /**
   * Revokes a role.
   *
   * <p>A soft delete in core: the row stays, so the history of who held what
   * survives, and granting the same role again brings this one back.
   */
  revokeRole(institutionRoleId: number): Observable<void> {
    return this.send<void>('DELETE', `/campus/institution-roles/${institutionRoleId}`);
  }

  private get<T>(path: string,
                 query?: Record<string, string | number | boolean | null | undefined>):
      Observable<T> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(query ?? {})) {
      if (value !== null && value !== undefined && value !== '') {
        params = params.set(key, String(value));
      }
    }

    return this.http.get<T>(`${this.base}${path}`, { params }).pipe(
      catchError(this.explain),
    );
  }

  private send<T>(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown): Observable<T> {
    return this.http.request<T>(method, `${this.base}${path}`, { body }).pipe(
      catchError(this.explain),
    );
  }

  /**
   * Turns core's failure into one this application can show.
   *
   * <p>A 403 is worth naming on its own here. Every other screen in this
   * application reads; these three calls write to another product, and the
   * reason a write is refused is almost always that the signed-in person
   * holds the read scope and not the write one. A bare "Forbidden" sends
   * somebody looking for a bug in the form.
   */
  private readonly explain = (error: HttpErrorResponse) => throwError(() => new ApiRequestError(
    error.status === 0
      ? 'campus-core is not answering. It runs on its own port.'
      : error.status === 403
        ? 'campus-core refused the change. Managing roles needs the institution-role write permission.'
        : (error.error?.message ?? error.message),
    error.status,
    error.error?.errorCode ?? '',
  ));
}
