package com.smartcampus.campusIntellect.service;

import org.springframework.web.multipart.MultipartFile;

import com.smartcampus.campusIntellect.model.InstitutionConfig;
import com.smartcampus.campusIntellect.service.generic.GenericService;

public interface InstitutionConfigService extends GenericService<Integer,InstitutionConfig>{

    InstitutionConfig create(InstitutionConfig institutionConfig,String uniqueId,Boolean isDocumnetAttached);
    
}
