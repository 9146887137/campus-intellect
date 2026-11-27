package com.smartcampus.campusIntellect.dto;


import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Teacher;

import lombok.Data;

@Data
public class DepartmentUpdateWrapper {

   private Department department;
   private Teacher newHod;

}