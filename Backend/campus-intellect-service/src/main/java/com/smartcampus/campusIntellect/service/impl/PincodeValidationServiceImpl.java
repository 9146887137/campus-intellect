package com.smartcampus.campusIntellect.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.service.PincodeValidationService;

@Service
// @Slf4j
public class PincodeValidationServiceImpl implements PincodeValidationService {

    private final static String POSTAL_PINCODE_URL="https://api.postalpincode.in/pincode/";
    private final static String USER_AGENT_VALUE="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private final static String USER_AGENT="User-Agent";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PincodeValidationServiceImpl.class);


    private Map<String, Object> fetchAddressesByPincode(Integer pincode) {
        RestTemplate restTemplate = new RestTemplate();
        String url = POSTAL_PINCODE_URL+ pincode;
        HttpHeaders headers = new HttpHeaders();
        headers.set("accept", "application/json");
        headers.set(USER_AGENT, USER_AGENT_VALUE);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        Map<String, Object> result = new java.util.HashMap<>();
        try {
            ResponseEntity<List> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                List.class
            );

            List<?> body = response.getBody();
            if (body != null && !body.isEmpty()) {
                Object firstObj = body.get(0);
                if (firstObj instanceof Map) {
                    Map<?, ?> firstMap = (Map<?, ?>) firstObj;
                    Object postOfficeObj = firstMap.get("PostOffice");
                    if (postOfficeObj instanceof List) {
                        result.put("addresses", postOfficeObj);
                    } else {
                        result.put("addresses", Collections.emptyList());
                    }
                    result.put("message", "success");
                }
            } else {
                result.put("addresses", Collections.emptyList());
                result.put("message", "No data found");
            }
        } catch (ResourceAccessException e) {
            log.error("I/O error on GET request for \"{}\": {}", url, e.getMessage());
            result.put("addresses", Collections.emptyList());
            result.put("message", "I/O error on GET request for \"" + url + "\": " + e.getMessage());
        } catch (Exception e) {
            log.error("Error fetching addresses by pincode: {}", e.getMessage());
            result.put("addresses", Collections.emptyList());
            result.put("message", "Error fetching addresses: " + e.getMessage());
        }
        log.debug("final result is:{}", result);
        return result;
    }

    @Override
    public List<Map<String, Object>> getAddressByPincode(Integer pincode) {
        try {
            if (!isValidPincode(pincode)) {
                throw new BusinessException("Invalid pincode format");
            }
            Map<String, Object> response = fetchAddressesByPincode(pincode);
            List<Map<String, Object>> result = new ArrayList<>();
            result.add(response);
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(e.getMessage());
        }
    }

    private boolean isValidPincode(Integer pincode) {
        if (pincode == null) {
            return false;
        }
        String pincodeStr = String.valueOf(pincode);
        return pincodeStr.matches("^[1-9][0-9]{5}$");
    }
}
