package com.smartcampus.campusIntellect.service;

import java.util.List;
import java.util.Map;

public interface PincodeValidationService {

    List<Map<String,Object>> getAddressByPincode(Integer pincode);
    
}
