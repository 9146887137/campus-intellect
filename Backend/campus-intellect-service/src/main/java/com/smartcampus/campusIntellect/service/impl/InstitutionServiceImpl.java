package com.smartcampus.campusIntellect.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.smartcampus.campusIntellect.constants.NotificationTemplatePathConstants;
import com.smartcampus.campusIntellect.dto.InstituteIdentityWrapper;
import com.smartcampus.campusIntellect.dto.InstituteNotificationWrapper;
import com.smartcampus.campusIntellect.dto.InstituteUpdateWrapper;
import com.smartcampus.campusIntellect.enums.InstitutionStatus;
import com.smartcampus.campusIntellect.enums.InstitutionType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.identity.service.IdentityService;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import com.smartcampus.campusIntellect.service.InstitutionService;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;
import com.smartcampus.campusIntellect.utils.InstituteUtils;

import jakarta.transaction.Transactional;

@Service
// @Slf4j
public class InstitutionServiceImpl extends AbstractService<Integer, Institution> implements InstitutionService {

    private static final String INSIDE_CLASS_METHOD = "Inside @class InstitutionServiceImpl @method :{}";
    private static final String REGISTER="register";
    private static final String UPDATE="update";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InstitutionServiceImpl.class);


    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private IdentityService identityService;

    @Autowired
    private NotificationIntegrationService notificationIntegrationService;

    @Autowired
    public InstitutionServiceImpl(GenericRepository<Institution> genericRepository,
                                 InstitutionRepository institutionRepository,
                                 IdentityService identityService) {
        super(genericRepository, Institution.class);
        this.institutionRepository = institutionRepository;
        this.identityService = identityService;
    }

    @Override
    @Transactional
    public Institution create(Institution entity) {
        log.info(INSIDE_CLASS_METHOD, "create");
        try {
            InstituteUtils.validateRequiredFields(entity);
            entity.setUniqueId(UUID.randomUUID().toString());
            InstituteIdentityWrapper identityWrapper=buildInstituteIdentityWrapper(entity);
            String instituteCode=identityService.getInstituteIdentity(identityWrapper);
            if(instituteCode==null || instituteCode.isBlank()){
                throw new BusinessException("Instituet code is null");
            }
            entity.setInstitutionCode(instituteCode);
            Institution dbInstitution=institutionRepository.save(entity);
            try {
                InstituteNotificationWrapper wrapper =buildNotificationParameter(dbInstitution,REGISTER);
                notificationIntegrationService.sendEmailNotificationToInstitute(wrapper);
            } catch (Exception e) {
                // Log but don't fail the transaction if notification fails
                log.warn("Failed to send notification email, but institution was created successfully: {}", e.getMessage());
            }
            
            return dbInstitution;
        } catch (Exception e) {
            log.error("Failed to create institution:{}",e.getMessage());
            throw new BusinessException(e.getMessage());
        }
    }

    private InstituteIdentityWrapper buildInstituteIdentityWrapper(Institution entity){
        InstituteIdentityWrapper identityWrapper=new InstituteIdentityWrapper();
        identityWrapper.setInstituteName(entity.getName());
        identityWrapper.setCity(entity.getCity() != null ? entity.getCity() : "");
        if (entity.getPincode() != null && !entity.getPincode().trim().isEmpty()) {
            try {
                identityWrapper.setPincode(Integer.parseInt(entity.getPincode()));
            } catch (NumberFormatException e) {
                log.warn("Invalid pincode format: {}, using default 0", entity.getPincode());
                identityWrapper.setPincode(0);
            }
        } else {
            identityWrapper.setPincode(0);
        }
        return identityWrapper;
    }

    private InstituteNotificationWrapper buildNotificationParameter(Institution dbInstitution,String operation) {
        InstituteNotificationWrapper wrapper = new InstituteNotificationWrapper();
        wrapper.setInstituteName(dbInstitution.getName());
        wrapper.setInstituteCode(dbInstitution.getInstitutionCode());
        wrapper.setAddress(dbInstitution.getAddress());
        wrapper.setContactNumber(dbInstitution.getPhoneNumber() != null ? Long.valueOf(dbInstitution.getPhoneNumber()) : null);
        wrapper.setInstituteEmail(dbInstitution.getEmail());
        wrapper.setPrincipalemail(dbInstitution.getPrincipalEmail());
        if(operation.equalsIgnoreCase(REGISTER)){
            wrapper.setTemplatePath(NotificationTemplatePathConstants.INSTITUTE_REGISTRATION_EMAIL_TEMPLATE);
            wrapper.setMailSubject(NotificationTemplatePathConstants.REGISTER_SUBJECT);
        }else if(operation.equalsIgnoreCase(UPDATE)){
            wrapper.setTemplatePath(NotificationTemplatePathConstants.INSTITUTE_UPDATE_EMAIL_TEMPLATE);
            wrapper.setMailSubject(NotificationTemplatePathConstants.UPDATE_SUBJECT);
        }
        log.debug("final NOtification wrapper:{}",wrapper);
        return wrapper;
    }

    @Override
    @Transactional
    public Institution update(InstituteUpdateWrapper institution) {
        try {
            log.info(INSIDE_CLASS_METHOD,"update");
            String uniqueId=institution.getUniqueId();
            log.debug("Instituet uniqueId:{}",uniqueId);
            
            if (uniqueId == null || uniqueId.trim().isEmpty()) {
                throw new BusinessException("Institution uniqueId is required for update");
            }
            
            // Verify institution exists first
            Institution existingInstitute = institutionRepository.findByUniqueId(uniqueId);
            if (existingInstitute == null) {
                throw new BusinessException("Institution not found with uniqueId: " + uniqueId);
            }
            
            // Build JPQL update query dynamically based on what fields are provided
            // This avoids the "shared references to a collection" error by bypassing entity collections
            StringBuilder queryBuilder = new StringBuilder("UPDATE Institution i SET ");
            boolean hasFields = false;
            
            if (institution.getName() != null) {
                queryBuilder.append("i.name = :name, ");
                hasFields = true;
            }
            if (institution.getAddress() != null) {
                queryBuilder.append("i.address = :address, ");
                hasFields = true;
            }
            if (institution.getCity() != null) {
                queryBuilder.append("i.city = :city, ");
                hasFields = true;
            }
            if (institution.getDivision() != null) {
                queryBuilder.append("i.division = :division, ");
                hasFields = true;
            }
            if (institution.getRegion() != null) {
                queryBuilder.append("i.region = :region, ");
                hasFields = true;
            }
            if (institution.getPostOffice() != null) {
                queryBuilder.append("i.postOffice = :postOffice, ");
                hasFields = true;
            }
            if (institution.getState() != null) {
                queryBuilder.append("i.state = :state, ");
                hasFields = true;
            }
            if (institution.getCountry() != null) {
                queryBuilder.append("i.country = :country, ");
                hasFields = true;
            }
            if (institution.getWebsite() != null) {
                queryBuilder.append("i.website = :website, ");
                hasFields = true;
            }
            if (institution.getPrincipalName() != null) {
                queryBuilder.append("i.principalName = :principalName, ");
                hasFields = true;
            }
            if (institution.getPrincipalEmail() != null) {
                queryBuilder.append("i.principalEmail = :principalEmail, ");
                hasFields = true;
            }
            if (institution.getPrincipalPhone() != null) {
                queryBuilder.append("i.principalPhone = :principalPhone, ");
                hasFields = true;
            }
            if (institution.getDescription() != null) {
                queryBuilder.append("i.description = :description, ");
                hasFields = true;
            }
            if (institution.getLogoPath() != null) {
                queryBuilder.append("i.logoPath = :logoPath, ");
                hasFields = true;
            }
            if (institution.getType() != null) {
                queryBuilder.append("i.type = :type, ");
                hasFields = true;
            }
            if (institution.getStatus() != null) {
                queryBuilder.append("i.status = :status, ");
                hasFields = true;
            }
            
            if (!hasFields) {
                throw new BusinessException("No fields provided for update");
            }
            
            // Remove trailing comma and space
            queryBuilder.setLength(queryBuilder.length() - 2);
            queryBuilder.append(" WHERE i.uniqueId = :uniqueId");
            
            jakarta.persistence.Query updateQuery = entityManager.createQuery(queryBuilder.toString());
            
            // Set parameters
            if (institution.getName() != null) updateQuery.setParameter("name", institution.getName());
            if (institution.getAddress() != null) updateQuery.setParameter("address", institution.getAddress());
            if (institution.getCity() != null) updateQuery.setParameter("city", institution.getCity());
            if (institution.getDivision() != null) updateQuery.setParameter("division", institution.getDivision());
            if (institution.getRegion() != null) updateQuery.setParameter("region", institution.getRegion());
            if (institution.getPostOffice() != null) updateQuery.setParameter("postOffice", institution.getPostOffice());
            if (institution.getState() != null) updateQuery.setParameter("state", institution.getState());
            if (institution.getCountry() != null) updateQuery.setParameter("country", institution.getCountry());
            if (institution.getWebsite() != null) updateQuery.setParameter("website", institution.getWebsite());
            if (institution.getPrincipalName() != null) updateQuery.setParameter("principalName", institution.getPrincipalName());
            if (institution.getPrincipalEmail() != null) updateQuery.setParameter("principalEmail", institution.getPrincipalEmail());
            if (institution.getPrincipalPhone() != null) updateQuery.setParameter("principalPhone", institution.getPrincipalPhone());
            if (institution.getDescription() != null) updateQuery.setParameter("description", institution.getDescription());
            if (institution.getLogoPath() != null) updateQuery.setParameter("logoPath", institution.getLogoPath());
            if (institution.getType() != null) {
                try {
                    InstitutionType type = InstitutionType.valueOf(institution.getType());
                    updateQuery.setParameter("type", type);
                } catch (IllegalArgumentException e) {
                    throw new BusinessException("Invalid type value: " + institution.getType());
                }
            }
            if (institution.getStatus() != null) {
                try {
                    InstitutionStatus status = InstitutionStatus.valueOf(institution.getStatus());
                    updateQuery.setParameter("status", status);
                } catch (IllegalArgumentException e) {
                    throw new BusinessException("Invalid status value: " + institution.getStatus());
                }
            }
            updateQuery.setParameter("uniqueId", uniqueId);
            
            int updated = updateQuery.executeUpdate();
            if (updated == 0) {
                throw new BusinessException("No institution was updated. Institution may not exist.");
            }
            
            entityManager.flush();
            entityManager.clear(); // Clear persistence context to avoid stale entities
            
            // Fetch the updated entity fresh
            Institution updatedInstitute = institutionRepository.findByUniqueId(uniqueId);
            
            try {
                InstituteNotificationWrapper wrapper = buildNotificationParameter(updatedInstitute, UPDATE);
                notificationIntegrationService.sendEmailNotificationToInstitute(wrapper);
            } catch (Exception e) {
                // Log but don't fail the update if notification fails (e.g. Gmail API not configured)
                log.warn("Failed to send notification email, but institution was updated successfully: {}", e.getMessage());
            }
            return updatedInstitute;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating institution with uniqueId: {}", institution.getUniqueId(), e);
            throw new BusinessException("Failed to update Institute: " + e.getMessage());
        }
    }

    private void setFieldsToUpdate(Institution dbInstitute, InstituteUpdateWrapper institution) {
        dbInstitute.setName(institution.getName());
        if (institution.getType() != null) {
            try {
                dbInstitute.setType(InstitutionType.valueOf(institution.getType()));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Invalid status value: " + institution.getType());
            }
        }
        dbInstitute.setAddress(institution.getAddress());
        dbInstitute.setCity(institution.getCity());
        dbInstitute.setDivision(institution.getDivision());
        dbInstitute.setRegion(institution.getRegion());
        dbInstitute.setPostOffice(institution.getPostOffice());
        dbInstitute.setState(institution.getState());
        dbInstitute.setCountry(institution.getCountry());
        dbInstitute.setWebsite(institution.getWebsite());
        dbInstitute.setPrincipalName(institution.getPrincipalName());
        dbInstitute.setPrincipalEmail(institution.getPrincipalEmail());
        dbInstitute.setPrincipalPhone(institution.getPrincipalPhone());
        if (institution.getStatus() != null) {
            try {
                dbInstitute.setStatus(InstitutionStatus.valueOf(institution.getStatus()));
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Invalid status value: " + institution.getStatus());
            }
        }
        dbInstitute.setDescription(institution.getDescription());
        dbInstitute.setLogoPath(institution.getLogoPath());

        log.info("successfully set the fields into updatable object");
    }


    @Override
    public Institution findByUniqueId(String uniqueId) {
        try {
            log.info(INSIDE_CLASS_METHOD, "findByUniqueId");
            Institution institution = institutionRepository.findByUniqueId(uniqueId);
            if (institution == null) {
                throw new BusinessException("Institution not found with uniqueId: " + uniqueId);
            }
            return institution;
        } catch (Exception e) {
            throw new BusinessException("Failed to fetch Institution by uniqueId: " + e.getMessage());
        }
    }

    @Override
    public java.util.Optional<Institution> findByLongId(Long id) {
        return institutionRepository.findByLongId(id);
    }

    @Override
    public java.util.List<com.smartcampus.campusIntellect.dto.InstitutionListItemDto> listForRegistration() {
        List<Institution> list = institutionRepository.findAll();
        return list.stream()
            .filter(i -> i.getStatus() != null && i.getStatus() == com.smartcampus.campusIntellect.enums.InstitutionStatus.ACTIVE)
            .map(i -> com.smartcampus.campusIntellect.dto.InstitutionListItemDto.builder()
                .id(i.getId())
                .name(i.getName())
                .build())
            .collect(java.util.stream.Collectors.toList());
    }
}
