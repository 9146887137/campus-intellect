package com.smartcampus.campusIntellect.controller.impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.smartcampus.campusIntellect.service.PincodeValidationService;
import com.smartcampus.campusIntellect.controller.PinCodevalidationController;

@RestController
@RequestMapping("/Pincode")
public class PincodeValidationControllerImpl implements PinCodevalidationController{

    @Autowired
    private PincodeValidationService PincodeValidationService;

    @Override
    public List<Map<String, Object>> getAddressByPincode(Integer pincode) {
        return PincodeValidationService.getAddressByPincode(pincode);
    }
    
}
