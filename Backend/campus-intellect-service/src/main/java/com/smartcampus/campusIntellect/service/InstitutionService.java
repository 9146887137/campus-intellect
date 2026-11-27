package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.dto.InstituteUpdateWrapper;
import com.smartcampus.campusIntellect.dto.InstitutionListItemDto;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.service.generic.GenericService;
import java.util.List;
import java.util.Optional;

public interface InstitutionService extends GenericService<Integer,Institution>{

    Institution update(InstituteUpdateWrapper institution);

    Institution findByUniqueId(String uniqueId);
    
    Optional<Institution> findByLongId(Long id);

    List<InstitutionListItemDto> listForRegistration();
}
