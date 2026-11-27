package com.smartcampus.campusIntellect.utils;

import com.smartcampus.campusIntellect.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Utility class for automatic data filtering based on current user's institute and department
 */
@Component
public class DataFilteringUtils {

    @Autowired
    private SecurityContextUtils securityContextUtils;

    /**
     * Get the institution ID that should be used for filtering
     * Returns null if user is SUPER_ADMIN (can see all)
     */
    public Long getFilterInstitutionId() {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            return null;
        }
        
        // Super admins can see all institutions
        if (currentUser.getRoles().contains(User.Role.SUPER_ADMIN)) {
            return null; // null means no filtering
        }
        
        return securityContextUtils.getCurrentUserInstitutionId();
    }

    /**
     * Get the department ID that should be used for filtering
     * Returns null if user is not department-level
     */
    public Long getFilterDepartmentId() {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            return null;
        }
        
        // Only department-level users should be filtered by department
        if (securityContextUtils.isDepartmentLevelUser()) {
            return securityContextUtils.getCurrentUserDepartmentId();
        }
        
        return null; // null means no department filtering
    }

    /**
     * Check if current user should see all data (super admin)
     */
    public boolean canSeeAllData() {
        User currentUser = securityContextUtils.getCurrentUser();
        return currentUser != null && currentUser.getRoles().contains(User.Role.SUPER_ADMIN);
    }

    /**
     * Check if current user is department-level
     */
    public boolean isDepartmentLevel() {
        return securityContextUtils.isDepartmentLevelUser();
    }

    /**
     * Check if current user is institution-level
     */
    public boolean isInstitutionLevel() {
        User currentUser = securityContextUtils.getCurrentUser();
        if (currentUser == null) {
            return false;
        }
        
        Long institutionId = securityContextUtils.getCurrentUserInstitutionId();
        Long departmentId = securityContextUtils.getCurrentUserDepartmentId();
        
        // Has institution but no department = institution level
        return institutionId != null && departmentId == null;
    }
}
