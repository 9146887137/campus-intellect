package com.smartcampus.campusIntellect.campus.service.impl;

import com.smartcampus.campusIntellect.campus.dto.ApplicationDocumentResponse;
import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.dto.DocumentVerificationRequest;
import com.smartcampus.campusIntellect.campus.exception.CampusDataAccessException;
import com.smartcampus.campusIntellect.campus.exception.CampusException;
import com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException;
import com.smartcampus.campusIntellect.campus.exception.ResourceNotFoundException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import com.smartcampus.campusIntellect.campus.model.ApplicationDocument;
import com.smartcampus.campusIntellect.campus.model.DocumentVerification;
import com.smartcampus.campusIntellect.campus.model.FileObject;
import com.smartcampus.campusIntellect.campus.model.FileScanStatus;
import com.smartcampus.campusIntellect.campus.model.FileStorageProvider;
import com.smartcampus.campusIntellect.campus.model.FileVisibility;
import com.smartcampus.campusIntellect.campus.repository.AdmissionApplicationRepository;
import com.smartcampus.campusIntellect.campus.repository.ApplicationDocumentRepository;
import com.smartcampus.campusIntellect.campus.repository.FileObjectRepository;
import com.smartcampus.campusIntellect.campus.service.AdmissionApplicationService;
import com.smartcampus.campusIntellect.campus.service.ApplicationDocumentService;
import com.smartcampus.campusIntellect.campus.service.InstitutionService;
import com.smartcampus.campusIntellect.campus.service.StudentService;
import com.smartcampus.campusIntellect.campus.util.CampusAudit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation of {@link ApplicationDocumentService}.
 *
 * <p>The checklist is configuration: {@code campus.admissions.required-documents} says what
 * this institution asks every applicant for, and anything else produced is listed after it.
 * A list written into this class would be the product deciding somebody's admissions policy.
 *
 * <p>Files are written under {@code campus.files.local-root}, one directory per institute and
 * application, with a generated name. The uploaded name is kept in the row rather than used
 * on disk: a filename an applicant chose is not something to pass to the filesystem.
 */
@Service("campusApplicationDocumentService")
public class ApplicationDocumentServiceImpl implements ApplicationDocumentService {

    private static final Logger logger = LogManager.getLogger(ApplicationDocumentServiceImpl.class);

    private static final String NOT_FOUND = "No document with id %s at this institute.";
    private static final String READ_FAILED = "The documents could not be read.";
    private static final String SAVE_FAILED = "The document could not be saved.";
    private static final String EMPTY_FILE = "There is nothing in that file.";
    private static final String TOO_LARGE = "That file is larger than %s MB.";
    private static final String WRONG_TYPE =
            "This institution accepts %s. That file is a %s.";
    private static final String REASON_NEEDED =
            "Say why the document was not accepted; the applicant has to know what to do.";
    private static final String NO_TYPE = "Say which document this is.";

    /** The states that are a refusal, and so have to be explained. */
    private static final Set<DocumentVerification> REFUSALS =
            Set.of(DocumentVerification.REJECTED, DocumentVerification.RESUBMIT);

    private final ApplicationDocumentRepository documents;
    private final FileObjectRepository files;
    private final AdmissionApplicationService applications;
    private final AdmissionApplicationRepository applicationRepository;
    private final StudentService students;
    private final InstitutionService institutions;
    private final CoreUserIntegrationService coreUsers;
    private final CoreUserDirectoryService userNames;

    /** What this institution asks every applicant for, in the order it asks. */
    private final List<String> required;

    /** Where the bytes go. */
    private final String storageRoot;

    private final long maximumBytes;
    private final List<String> acceptedTypes;

    public ApplicationDocumentServiceImpl(
            ApplicationDocumentRepository documents,
            FileObjectRepository files,
            AdmissionApplicationService applications,
            AdmissionApplicationRepository applicationRepository,
            StudentService students,
            InstitutionService institutions,
            CoreUserIntegrationService coreUsers,
            CoreUserDirectoryService userNames,
            @Value("${campus.admissions.required-documents:PHOTO,ID_PROOF,MARK_SHEET_10,MARK_SHEET_12}")
            List<String> required,
            @Value("${campus.files.local-root:./.campus-files}") String storageRoot,
            @Value("${campus.files.max-size-mb:10}") long maximumMegabytes,
            @Value("${campus.files.accepted-types:application/pdf,image/jpeg,image/png}")
            List<String> acceptedTypes) {
        this.documents = documents;
        this.files = files;
        this.applications = applications;
        this.applicationRepository = applicationRepository;
        this.students = students;
        this.institutions = institutions;
        this.coreUsers = coreUsers;
        this.userNames = userNames;
        this.required = required;
        this.storageRoot = storageRoot;
        this.maximumBytes = maximumMegabytes * 1024L * 1024L;
        this.acceptedTypes = acceptedTypes;
    }

    // ---------------------------------------------------------------------
    // Reading
    // ---------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationDocumentResponse> forApplication(String applicationPublicId) {
        logger.info("Inside ApplicationDocumentServiceImpl method forApplication for {}",
                applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            return checklistOf(caller, applicationId);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the documents of application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationDocumentResponse> forStudent(String studentPublicId) {
        logger.info("Inside ApplicationDocumentServiceImpl method forStudent for {}",
                studentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long studentId = students.requireIdByPublicId(studentPublicId);

            /* A student admitted before this product was in use, or added by hand, has no
               application behind them. That is an empty file, not an error. */
            return applicationRepository
                    .findByCustomerIdAndEnrolledStudentId(caller.getInstituteId(), studentId)
                    .map(application -> checklistOf(caller, application.getId()))
                    .orElseGet(List::of);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to read the documents of student {}", studentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    /**
     * The checklist: what is asked for, then anything else that arrived.
     *
     * <p>Every required line appears even when nothing has been produced against it, because
     * the question the screen answers is "what is still missing?".
     */
    private List<ApplicationDocumentResponse> checklistOf(CallerContext caller, Long applicationId) {
        List<ApplicationDocument> held = documents
                .findByCustomerIdAndApplicationIdOrderByIdAsc(caller.getInstituteId(), applicationId);

        Map<Long, FileObject> byId = filesOf(held);
        Map<Long, String> names = userNames.namesByIdFor(held.stream()
                .map(ApplicationDocument::getVerifiedBy)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet()));

        Map<String, ApplicationDocument> byType = new LinkedHashMap<>();
        for (ApplicationDocument document : held) {
            byType.put(document.getDocumentType(), document);
        }

        List<ApplicationDocumentResponse> checklist = new ArrayList<>();
        for (String type : required) {
            checklist.add(lineFor(type, byType.remove(type), byId, names, true));
        }
        /* Anything produced that nobody asked for still belongs on the list. */
        for (Map.Entry<String, ApplicationDocument> extra : byType.entrySet()) {
            checklist.add(lineFor(extra.getKey(), extra.getValue(), byId, names, false));
        }
        return checklist;
    }

    private ApplicationDocumentResponse lineFor(String type, ApplicationDocument document,
                                                Map<Long, FileObject> byId,
                                                Map<Long, String> names, boolean isRequired) {
        ApplicationDocumentResponse line = new ApplicationDocumentResponse();
        line.setDocumentType(type);
        line.setLabel(labelOf(type));
        line.setRequired(isRequired);

        if (document == null) {
            line.setUploaded(false);
            return line;
        }

        line.setUploaded(true);
        line.setDocumentNumber(document.getDocumentNumber());
        line.setVerificationStatus(document.getVerificationStatus());
        line.setVerifiedByName(document.getVerifiedBy() == null
                ? null : names.get(document.getVerifiedBy()));
        line.setVerifiedAt(document.getVerifiedAt());
        line.setRejectionReason(document.getRejectionReason());
        line.setUploadedAt(document.getCreatedTime());

        FileObject file = byId.get(document.getFileId());
        if (file != null) {
            line.setPublicId(file.getPublicId());
            line.setFileName(file.getOriginalName());
            line.setContentType(file.getContentType());
            line.setSizeBytes(file.getSizeBytes());
        }
        return line;
    }

    private Map<Long, FileObject> filesOf(Collection<ApplicationDocument> held) {
        List<Long> ids = held.stream()
                .map(ApplicationDocument::getFileId)
                .filter(java.util.Objects::nonNull)
                .toList();

        Map<Long, FileObject> byId = new HashMap<>();
        for (FileObject file : files.findAllById(ids)) {
            byId.put(file.getId(), file);
        }
        return byId;
    }

    /** {@code MARK_SHEET_12} as "Mark sheet 12", for a screen that should not decode codes. */
    private String labelOf(String type) {
        String words = type.replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return words.isEmpty() ? type : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    // ---------------------------------------------------------------------
    // Taking one in
    // ---------------------------------------------------------------------

    @Override
    @Transactional
    public List<ApplicationDocumentResponse> upload(String applicationPublicId, String documentType,
                                                    String documentNumber, MultipartFile file) {
        logger.info("Inside ApplicationDocumentServiceImpl method upload of {} for application {}",
                documentType, applicationPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            Long applicationId = applications.requireIdByPublicId(applicationPublicId);

            String type = refuseBlankType(documentType);
            refuseUnusableFile(file);

            FileObject stored = store(caller, applicationPublicId, file);
            ApplicationDocument document = documents
                    .findByCustomerIdAndApplicationIdAndDocumentType(
                            caller.getInstituteId(), applicationId, type)
                    .orElseGet(ApplicationDocument::new);

            boolean replacing = document.getId() != null;
            document.setApplicationId(applicationId);
            document.setDocumentType(type);
            document.setFileId(stored.getId());
            document.setDocumentNumber(trimmed(documentNumber));

            /* A replacement starts again: whatever was decided about the file that was there
               was decided about that file, not this one. */
            document.setVerificationStatus(DocumentVerification.PENDING);
            document.setVerifiedBy(null);
            document.setVerifiedAt(null);
            document.setRejectionReason(null);

            documents.save(replacing
                    ? CampusAudit.stampChange(document, caller)
                    : CampusAudit.stampNew(document, caller));

            logger.info("Took in {} for application {}", type, applicationPublicId);
            return checklistOf(caller, applicationId);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to take in a document for application {}",
                    applicationPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    /**
     * Writes the bytes and records where they went.
     *
     * <p>The name on disk is generated. A filename an applicant chose is not something to
     * hand to the filesystem, and two applicants both calling it "photo.jpg" is the normal
     * case rather than a clash to resolve.
     */
    private FileObject store(CallerContext caller, String applicationPublicId, MultipartFile file) {
        String publicId = UUID.randomUUID().toString().replace("-", "").substring(0, 26);
        String bucket = "admissions/" + caller.getInstituteId() + "/" + applicationPublicId;

        try {
            byte[] content = file.getBytes();
            Path directory = Paths.get(storageRoot, bucket);
            Files.createDirectories(directory);
            Files.write(directory.resolve(publicId), content);

            FileObject stored = new FileObject();
            stored.setPublicId(publicId);
            stored.setInstitutionId(institutions.resolveForCaller());
            stored.setStorageProvider(FileStorageProvider.LOCAL);
            stored.setBucket(bucket);
            stored.setObjectKey(publicId);
            stored.setOriginalName(trimmed(file.getOriginalFilename()));
            stored.setContentType(file.getContentType());
            stored.setSizeBytes((long) content.length);
            stored.setChecksumSha256(checksumOf(content));
            stored.setVisibility(FileVisibility.PRIVATE);
            stored.setPurpose("ADMISSION_DOCUMENT");
            /* Nobody has scanned it, and saying CLEAN would be a claim this product
               cannot make. SKIPPED says exactly what happened. */
            stored.setScanStatus(FileScanStatus.SKIPPED);
            stored.setUploadedBy(caller.getUserId());

            return files.save(CampusAudit.stampNew(stored, caller));

        } catch (IOException unwritable) {
            logger.error("Could not write an uploaded file under {}", storageRoot, unwritable);
            throw new CampusDataAccessException(SAVE_FAILED, unwritable);
        }
    }

    private String checksumOf(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte part : digest.digest(content)) {
                hex.append(String.format("%02x", part));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            logger.error("SHA-256 is missing from this JRE", impossible);
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // Checking one
    // ---------------------------------------------------------------------

    @Override
    @Transactional
    public List<ApplicationDocumentResponse> verify(String documentPublicId,
                                                    DocumentVerificationRequest request) {
        logger.info("Inside ApplicationDocumentServiceImpl method verify for {} to {}",
                documentPublicId, request.getStatus());
        try {
            CallerContext caller = coreUsers.resolveCaller();
            ApplicationDocument document = requireDocument(documentPublicId, caller);

            if (REFUSALS.contains(request.getStatus()) && blank(request.getReason())) {
                throw new InvalidReferenceException("reason", REASON_NEEDED);
            }

            document.setVerificationStatus(request.getStatus());
            document.setVerifiedBy(caller.getUserId());
            document.setVerifiedAt(LocalDateTime.now());
            document.setRejectionReason(blank(request.getReason())
                    ? null : request.getReason().trim());

            documents.save(CampusAudit.stampChange(document, caller));
            return checklistOf(caller, document.getApplicationId());

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to record a verdict on document {}", documentPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional
    public List<ApplicationDocumentResponse> remove(String documentPublicId) {
        logger.info("Inside ApplicationDocumentServiceImpl method remove for {}", documentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            ApplicationDocument document = requireDocument(documentPublicId, caller);
            Long applicationId = document.getApplicationId();

            documents.delete(document);
            /* The file row is marked gone rather than deleted: an institution that threw the
               record away could not answer what it once held. */
            files.findByPublicIdAndCustomerId(documentPublicId, caller.getInstituteId())
                    .ifPresent(file -> {
                        file.setDeletedAt(LocalDateTime.now());
                        files.save(CampusAudit.stampChange(file, caller));
                    });

            return checklistOf(caller, applicationId);

        } catch (CampusException expected) {
            throw expected;
        } catch (RuntimeException unexpected) {
            logger.error("Failed to remove document {}", documentPublicId, unexpected);
            throw new CampusDataAccessException(SAVE_FAILED, unexpected);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile read(String documentPublicId) {
        logger.info("Inside ApplicationDocumentServiceImpl method read for {}", documentPublicId);
        try {
            CallerContext caller = coreUsers.resolveCaller();
            FileObject file = files
                    .findByPublicIdAndCustomerId(documentPublicId, caller.getInstituteId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            String.format(NOT_FOUND, documentPublicId)));

            Path path = Paths.get(storageRoot, file.getBucket(), file.getObjectKey());
            return new StoredFile(file.getOriginalName(), file.getContentType(),
                    Files.readAllBytes(path));

        } catch (CampusException expected) {
            throw expected;
        } catch (IOException | RuntimeException unexpected) {
            logger.error("Failed to read the bytes of document {}", documentPublicId, unexpected);
            throw new CampusDataAccessException(READ_FAILED, unexpected);
        }
    }

    // ---------------------------------------------------------------------
    // Refusals
    // ---------------------------------------------------------------------

    private void refuseUnusableFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidReferenceException("file", EMPTY_FILE);
        }
        if (file.getSize() > maximumBytes) {
            throw new InvalidReferenceException("file",
                    String.format(TOO_LARGE, maximumBytes / (1024 * 1024)));
        }
        String type = file.getContentType();
        if (type == null || !acceptedTypes.contains(type)) {
            throw new InvalidReferenceException("file",
                    String.format(WRONG_TYPE, String.join(", ", acceptedTypes), type));
        }
    }

    private String refuseBlankType(String documentType) {
        if (blank(documentType)) {
            throw new InvalidReferenceException("documentType", NO_TYPE);
        }
        return documentType.trim().toUpperCase(Locale.ENGLISH);
    }

    /**
     * One document of this institute, by the public id of its file.
     *
     * <p>The row has no identifier of its own in the schema, and a document is one file, so
     * the file's is what the API exposes.
     */
    private ApplicationDocument requireDocument(String documentPublicId, CallerContext caller) {
        FileObject file = files
                .findByPublicIdAndCustomerId(documentPublicId, caller.getInstituteId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(NOT_FOUND, documentPublicId)));

        return documents.findByCustomerIdAndFileId(caller.getInstituteId(), file.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format(NOT_FOUND, documentPublicId)));
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String trimmed(String value) {
        return blank(value) ? null : value.trim();
    }
}
