package com.smartcampus.campusIntellect.audit;

import com.smartcampus.campusIntellect.model.Base;
import com.smartcampus.campusIntellect.model.User;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

/**
 * Entity listener for Base entities.
 * Uses reflection to access SpringContext and SecurityContextUtils at runtime.
 */
public class BaseEntityListener {

    @PrePersist
    public void prePersist(Base entity) {
        User currentUser = getCurrentUser();
        if (currentUser != null && entity.getCreator() == null) {
            entity.setCreator(currentUser);
        }
        if (currentUser != null) {
            entity.setLastModifier(currentUser);
        }
    }

    @PreUpdate
    public void preUpdate(Base entity) {
        User currentUser = getCurrentUser();
        if (currentUser != null) {
            entity.setLastModifier(currentUser);
        }
    }

    private User getCurrentUser() {
        try {
            Class<?> springContextClass = Class.forName("com.smartcampus.campusIntellect.audit.SpringContext");
            Class<?> securityContextUtilsClass = Class.forName("com.smartcampus.campusIntellect.utils.SecurityContextUtils");

            Object securityContextUtils = springContextClass.getMethod("getBean", Class.class)
                    .invoke(null, securityContextUtilsClass);

            if (securityContextUtils != null) {
                Object currentUser = securityContextUtilsClass.getMethod("getCurrentUser").invoke(securityContextUtils);
                return (User) currentUser;
            }
        } catch (Exception e) {
            // Spring context not available (e.g. tests)
        }
        return null;
    }
}
