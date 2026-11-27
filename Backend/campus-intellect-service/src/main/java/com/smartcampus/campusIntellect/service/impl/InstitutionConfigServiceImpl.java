package com.smartcampus.campusIntellect.service.impl;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.smartcampus.campusIntellect.constants.NotificationTemplatePathConstants;
import com.smartcampus.campusIntellect.dto.InstitutionConfigNotificationWrapper;
import com.smartcampus.campusIntellect.enums.ConfigType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.InstitutionConfig;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionConfigRepository;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import com.smartcampus.campusIntellect.service.InstitutionConfigService;
import com.smartcampus.campusIntellect.service.InstitutionService;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;

@Service
public class InstitutionConfigServiceImpl extends AbstractService<Integer,InstitutionConfig> implements InstitutionConfigService{

    private final static String INSIDE_CLASS_METHOD = "Inside @class InstitutionConfigServiceImpl @method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DepartmentServiceImpl.class);
    private static final String HOLIDAY_NOTICE_EMAIL_SUBJECT="Holidays notice published";
    private static final String EVENT_NOTICE_EMAIL_SUBJECT="Event notice published";
    private static final String ANNUAL_CLANDER_NOTICE_EMAIL_SUBJECT="Annual Calender published";
    private static final String EXAMINATION_TIMETABLE_NOTICE_EMAIL_SUBJECT="Examination Timetable published";
    private static final String INSTITUTE_EVENT_NOTICE_EMAIL_SUBJECT="Institute event published";


    @Autowired
    private InstitutionService institutionService;

    @Autowired
    private InstitutionConfigRepository institutionConfigRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private NotificationIntegrationService notificationIntegrationService;


    protected InstitutionConfigServiceImpl(GenericRepository<InstitutionConfig> genericRepository) {
        super(genericRepository, InstitutionConfig.class);
    }

    @Override
    public InstitutionConfig create(InstitutionConfig institutionConfig, String uniqueId,
        Boolean isDocumnetAttached) {
        try {
            log.info(INSIDE_CLASS_METHOD,"create");
            Institution institution=institutionService.findByUniqueId(uniqueId);
            if(institution==null){
                throw new BusinessException("NO Institution Found with uniqueId:"+uniqueId);
            }
            if(!institutionConfig.getValidTill().isAfter(institutionConfig.getValidFrom())){
                throw new BusinessException("End Date should not be greater than data from");
            }
            institutionConfig.setUniqueId(UUID.randomUUID().toString());
            institutionConfig.setInstitute(institution);
            processIsDocumentAttached(isDocumnetAttached, null, institutionConfig);
            institutionConfig=institutionConfigRepository.save(institutionConfig);

            sendNotification(institutionConfig);
            log.info("Notification sent successfully");
            return institutionConfig;

        } catch (Exception e) {
            e.printStackTrace();
           throw new BusinessException("Failed to create InstitutionConfig :"+e.getMessage());
        }
    }

    private void sendNotification(InstitutionConfig institutionConfig){
        List<Teacher> emails=departmentRepository.findActiveHodOfAllDepartments(institutionConfig.getInstitute().getUniqueId());
        for(Teacher teacher: emails){
            InstitutionConfigNotificationWrapper configNotificationWrapper=buidConfigNotificationWrapper(institutionConfig,
            institutionConfig.getConfigType());
            log.info("emails to send the email:{}",teacher.getEmail());
            configNotificationWrapper.setEmail(teacher.getEmail());
            notificationIntegrationService.sendInstitutionConfigEmailNotificationToDepartments(configNotificationWrapper);
        }
    }

    private void processIsDocumentAttached(Boolean isDocumnetAttached, MultipartFile file, InstitutionConfig institutionConfig) {
        if (isDocumnetAttached != null && isDocumnetAttached && file != null && !file.isEmpty()) {
            try {
                // Build the upload directory and make sure it exists
                String uploadDir = "resources/uploads";
                java.io.File dir = new java.io.File(uploadDir);
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                
                // Create the file name from the config type and institution config unique ID
                String documentName = institutionConfig.getConfigType() + "_" + institutionConfig.getUniqueId() + ".pdf";
                String filePath = uploadDir + java.io.File.separator + documentName;

                // Save the file
                java.io.File destFile = new java.io.File(filePath);
                file.transferTo(destFile);

                institutionConfig.setDocumentPath(filePath);

            } catch (Exception e) {
                log.error("Failed to process and save attached document: {}", e.getMessage());
                throw new BusinessException("Failed to process and save attached document: " + e.getMessage());
            }
        }
    }

    private InstitutionConfigNotificationWrapper buidConfigNotificationWrapper(InstitutionConfig institutionConfig,String configType){
        InstitutionConfigNotificationWrapper configNotificationWrapper=new InstitutionConfigNotificationWrapper();
        configNotificationWrapper.setTitle(institutionConfig.getTitle());
        configNotificationWrapper.setDescription(institutionConfig.getDescription());
        configNotificationWrapper.setValidFrom(institutionConfig.getValidFrom());
        configNotificationWrapper.setValidTill(institutionConfig.getValidTill());
        configNotificationWrapper.setInstitutionName(institutionConfig.getInstitute().getName());
        configNotificationWrapper.setConfigType(configType);
        updateEmailTemplateAndSubject(institutionConfig, configType, configNotificationWrapper);
        return configNotificationWrapper;
    }

    private void updateEmailTemplateAndSubject(InstitutionConfig institutionConfig,String configType,InstitutionConfigNotificationWrapper configNotificationWrapper){
        switch (configType) {

            case "ANNUAL_CALENDAR":
                configNotificationWrapper.setTemplatePath(NotificationTemplatePathConstants.ANNUAL_CALENDER_EMAIL_TEMPLATE);
                configNotificationWrapper.setSubject(ANNUAL_CLANDER_NOTICE_EMAIL_SUBJECT);
                break;
            case "HOLIDAY_NOTICE":
                configNotificationWrapper.setTemplatePath(NotificationTemplatePathConstants.HOLIDAY_NOTICE_EMAIL_TEMPLATE);
                configNotificationWrapper.setSubject(HOLIDAY_NOTICE_EMAIL_SUBJECT);
                break;
            case "EVENT_NOTICE":
                configNotificationWrapper.setTemplatePath(NotificationTemplatePathConstants.EVENT_NOTICE_EMAIL_TEMPLATE);
                configNotificationWrapper.setSubject(EVENT_NOTICE_EMAIL_SUBJECT);
                break;
            case "SEMESTER_TIMETABLE":
                configNotificationWrapper.setTemplatePath(NotificationTemplatePathConstants.EXAMINATION_TIMETABLE_EMAIL_TEMPLATE);
                configNotificationWrapper.setSubject(EXAMINATION_TIMETABLE_NOTICE_EMAIL_SUBJECT);
                break;
            default:
                configNotificationWrapper.setTemplatePath(NotificationTemplatePathConstants.INSTITUTE_ACTIVITY_EMAIL_TEMPLATE);
                configNotificationWrapper.setSubject(INSTITUTE_EVENT_NOTICE_EMAIL_SUBJECT);
                break;
        }
    }

    
}
