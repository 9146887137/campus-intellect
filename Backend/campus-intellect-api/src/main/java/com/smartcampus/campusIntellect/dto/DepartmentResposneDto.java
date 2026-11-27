package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.model.Institution;
import lombok.Data;



@Data
public class DepartmentResposneDto {

    private Long id;
    private String uniqueId;
    private Institution institution;
    private String name;
    private String departmentCode;
    private String description;
    
}
