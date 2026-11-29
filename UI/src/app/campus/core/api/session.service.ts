import { Injectable, inject, signal } from '@angular/core';
import { RoleKey, SessionUser } from '../models/campus.models';
import { CoreApiService } from './core-api.service';

/** One institute a person holds a role at, as campus-core reports it. */
interface InstituteMembership {
  instituteId: number;
  instituteCode: string;
  instituteName: string;
  role: string;
  roleCode: string;
  roleStatus: string;
  departmentName: string | null;
  primaryRole: boolean;
}

/** The body campus-core returns from /campus/users/me/institutes. */
interface UserInstitutesResponse {
  userId: number;
  keycloakId: string;
  fullName: string;
  primaryInstituteId: number | null;
  primaryInstituteCode: string | null;
  institutes: InstituteMembership[];
}

/**
 * Who is signed in, and which institute they are working in.
 *
 * Both come from campus-core, which owns users and roles: this application
 * stores no person, no password and no role of its own. The institute comes
 * from the access token by way of core, so there is no institute picker in the
 * interface and no request carries an institute id the browser chose.
 */
@Injectable({ providedIn: 'root' })
export class SessionService {

  private readonly core = inject(CoreApiService);

  private readonly currentUser = signal<SessionUser | null>(null);
  private readonly loadFailure = signal<string | null>(null);
  private readonly inFlight = signal(false);

  /** The signed-in user, or null until the first load succeeds. */
  readonly user = this.currentUser.asReadonly();

  /** Why the user could not be loaded, if that is what happened. */
  readonly failure = this.loadFailure.asReadonly();

  /** Whether a load is running right now. */
  readonly loading = this.inFlight.asReadonly();

  /**
   * Loads the signed-in user from campus-core.
   *
   * A failure is recorded rather than thrown. The frame still has to render,
   * and saying plainly that the user could not be identified is more useful
   * than a blank page with an error in the console.
   */
  load(): void {
    this.inFlight.set(true);
    this.core.get<UserInstitutesResponse>('/campus/users/me/institutes').subscribe({
      next: (response) => {
        this.currentUser.set(this.toSessionUser(response));
        this.loadFailure.set(null);
        this.inFlight.set(false);
      },
      error: (error: Error) => {
        this.currentUser.set(null);
        this.loadFailure.set(error.message);
        this.inFlight.set(false);
      },
    });
  }

  /** Builds the shape the interface uses from the shape core returns. */
  private toSessionUser(response: UserInstitutesResponse): SessionUser {
    const primary = this.primaryMembership(response);
    const roles = response.institutes.map((membership) => membership.role);

    return {
      userId: String(response.userId),
      name: response.fullName,
      email: null,
      instituteId: primary ? String(primary.instituteId) : null,
      instituteName: primary ? primary.instituteName : null,
      roles,
      primaryRole: this.resolvePrimaryRole(roles),
    };
  }

  /**
   * The membership the interface works in.
   *
   * The one core marks primary, or the first active one if it marks none -
   * somebody with exactly one revoked role should not appear to be working at
   * that institute.
   */
  private primaryMembership(response: UserInstitutesResponse): InstituteMembership | null {
    const memberships = response.institutes ?? [];
    return memberships.find((m) => m.primaryRole)
      ?? memberships.find((m) => m.roleStatus === 'ACTIVE')
      ?? memberships[0]
      ?? null;
  }

  /**
   * Picks the one role the navigation is built for.
   *
   * Somebody can hold several - a head of department is also a teacher - and
   * the menu has to be one menu. The most capable role wins, so a person never
   * finds a section missing that another of their roles grants.
   */
  private resolvePrimaryRole(roles: string[]): RoleKey {
    const order: RoleKey[] = ['PRINCIPAL', 'INSTITUTE_ADMIN', 'HOD', 'TEACHER', 'STUDENT', 'PARENT'];
    const held = new Set<RoleKey>();
    for (const role of roles) {
      const key = this.toRoleKey(role);
      if (key) {
        held.add(key);
      }
    }
    for (const candidate of order) {
      if (held.has(candidate)) {
        return candidate;
      }
    }
    return 'STUDENT';
  }

  /** Maps a campus-core role onto one of the roles the navigation knows. */
  private toRoleKey(role: string): RoleKey | null {
    const value = (role ?? '').toUpperCase();
    if (value.includes('PRINCIPAL')) return 'PRINCIPAL';
    if (value.includes('ADMIN')) return 'INSTITUTE_ADMIN';
    if (value.includes('HOD')) return 'HOD';
    if (value.includes('TEACHER')) return 'TEACHER';
    if (value.includes('PARENT') || value.includes('GUARDIAN')) return 'PARENT';
    if (value.includes('STUDENT')) return 'STUDENT';
    return null;
  }
}
