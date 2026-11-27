package com.smartcampus.campusIntellect.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotNull;


@RestController
@RequestMapping("/Pincode")
public interface PinCodevalidationController {

    @GetMapping("generate/{pincode}")
    List<Map<String,Object>> getAddressByPincode(@PathVariable("pincode") @NotNull(message = "pincode cannot be null") Integer pincode);

}
