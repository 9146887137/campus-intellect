package com.smartcampus.campusIntellect.campus.dto;

import com.smartcampus.campusIntellect.campus.model.CourseStatus;
import com.smartcampus.campusIntellect.campus.model.CourseType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One course the department owns. */
@Getter
@Setter
public class CourseResponse {

    private String publicId;
    private String departmentPublicId;
    private String departmentName;
    private String code;
    private String title;
    private String shortTitle;
    private CourseType courseType;
    private BigDecimal credits;
    private Integer theoryHours;
    private Integer practicalHours;
    private CourseStatus status;
}
