package com.smartcampus.campusIntellect.utils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class XmlUtils {

    private XmlUtils(){

    }

    public static Map<String, List<String>> getFieldMap(){
        Map<String, List<String>> fieldHeaders = new HashMap<>();
            fieldHeaders.put("name", Arrays.asList("name", "department name", "department", "dept name"));
            fieldHeaders.put("description", Arrays.asList("description", "desc"));
            fieldHeaders.put("hodname", Arrays.asList("hodname", "hod name", "head of department", "hod"));
            fieldHeaders.put("hodemail", Arrays.asList("hodemail", "hod email", "hodemailid", "hod mail"));
            fieldHeaders.put("hodphone", Arrays.asList("hodphone", "hod phone", "hod contact", "hod mobile", "hod phonenumber"));
        return fieldHeaders;
    }
    
}
