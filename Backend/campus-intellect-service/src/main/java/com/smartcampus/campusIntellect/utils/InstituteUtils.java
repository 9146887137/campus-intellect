package com.smartcampus.campusIntellect.utils;

import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;

public final class InstituteUtils {

    private InstituteUtils(){
        throw new BusinessException("cannot be instantiated");
    }

    public static void validateRequiredFields(Institution institution){
        if(institution.getName()==null || institution.getPincode()==null ||institution.getCity()==null){
            throw new BusinessException("Required parameter cannot be null");
        }else if(institution.getType()==null ||institution.getStatus()==null){
            throw new BusinessException("Institute type or status cannot be null");
        }else if(institution.getEmail()==null &&institution.getPhoneNumber()==null){
            throw new BusinessException("Institute email and phone number cannot be null it is required to provide mandatory information to institute");
        }
    }
    
}
