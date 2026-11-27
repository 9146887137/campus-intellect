package com.smartcampus.campusIntellect.identity.service;

import com.smartcampus.campusIntellect.dto.DepartmentIdentityWrapper;
import com.smartcampus.campusIntellect.dto.InstituteIdentityWrapper;
import com.smartcampus.campusIntellect.dto.TeacherIdentityWrapper;

public interface IdentityService {

    String getInstituteIdentity(InstituteIdentityWrapper identityWrapper);

    String getDepartmentIdentity(DepartmentIdentityWrapper identityWrapper);

    String getTeacherIdentity(TeacherIdentityWrapper identityWrapper);
    
}
