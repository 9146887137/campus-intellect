package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * What came of inviting somebody to sign in.
 *
 * <p>Never carries a password, a link or a token: the invitation goes from campus-core's
 * identity provider straight to the person. This says only whether that happened, so the
 * administrator who asked knows whether to tell them another way.
 */
@Getter
@Setter
public class AccountInvitationResponse {

    /** The member of staff who was invited. */
    private String staffPublicId;

    /** Whether they have a sign-in account at all. */
    private boolean hasAccount;

    /** Whether the invitation was sent. */
    private boolean invitationSent;

    /** A sentence for the administrator, in campus-core's words. */
    private String message;
}
