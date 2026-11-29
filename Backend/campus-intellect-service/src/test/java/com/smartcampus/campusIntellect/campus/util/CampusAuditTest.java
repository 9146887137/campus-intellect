package com.smartcampus.campusIntellect.campus.util;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusAuthenticationException;
import com.smartcampus.campusIntellect.campus.model.Department;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link CampusAudit}.
 *
 * <p>Department stands in for any campus entity here: the stamper works on the base class, so
 * what holds for one row holds for every table in the schema.
 */
class CampusAuditTest {

    private static final Long INSTITUTE_ID = 21L;
    private static final Long USER_ID = 108L;

    private static final CallerContext CALLER = new CallerContext(USER_ID, INSTITUTE_ID);

    @Test
    @DisplayName("a new row is owned by the caller's institute and signed by the caller")
    void stampNewSetsTenantAndBothUsers() {
        Department row = CampusAudit.stampNew(new Department(), CALLER);

        assertThat(row.getCustomerId()).isEqualTo(INSTITUTE_ID);
        assertThat(row.getCreator()).isEqualTo(USER_ID);
        assertThat(row.getLastModifier()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("a change moves the last modifier and leaves the creator and the institute alone")
    void stampChangeKeepsTheCreator() {
        Department row = new Department();
        row.setCustomerId(99L);
        row.setCreator(7L);
        row.setLastModifier(7L);

        CampusAudit.stampChange(row, CALLER);

        assertThat(row.getCustomerId()).isEqualTo(99L);
        assertThat(row.getCreator()).isEqualTo(7L);
        assertThat(row.getLastModifier()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("a caller with no user cannot sign a row")
    void stampNewRefusesACallerWithoutAUser() {
        assertThatThrownBy(() -> CampusAudit.stampNew(new Department(), new CallerContext(null, INSTITUTE_ID)))
                .isInstanceOf(CampusAuthenticationException.class);
    }

    @Test
    @DisplayName("a caller with no institute cannot own a row")
    void stampNewRefusesACallerWithoutAnInstitute() {
        assertThatThrownBy(() -> CampusAudit.stampNew(new Department(), new CallerContext(USER_ID, null)))
                .isInstanceOf(CampusAuthenticationException.class);
    }

    @Test
    @DisplayName("no caller at all is refused rather than written as an unowned row")
    void stampRefusesNoCaller() {
        assertThatThrownBy(() -> CampusAudit.stampNew(new Department(), null))
                .isInstanceOf(CampusAuthenticationException.class);
        assertThatThrownBy(() -> CampusAudit.stampChange(new Department(), null))
                .isInstanceOf(CampusAuthenticationException.class);
    }
}
