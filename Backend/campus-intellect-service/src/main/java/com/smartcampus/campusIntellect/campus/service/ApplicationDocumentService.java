package com.smartcampus.campusIntellect.campus.service;

import com.smartcampus.campusIntellect.campus.dto.ApplicationDocumentResponse;
import com.smartcampus.campusIntellect.campus.dto.DocumentVerificationRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * The documents an applicant has to produce, and what became of each.
 *
 * <p>A checklist rather than a list of uploads: every line the institution asks for appears
 * whether or not anything has arrived, because the point of the screen is to show what is
 * missing. What is asked for is configuration, not code - institutions ask for different
 * things, and a hard-coded list would be this product deciding their admissions policy.
 */
public interface ApplicationDocumentService {

    /**
     * The checklist for one application.
     *
     * @param applicationPublicId the application
     * @return one line per document the institution asks for, plus any other that was
     *         produced anyway, in the order the institution lists them
     */
    List<ApplicationDocumentResponse> forApplication(String applicationPublicId);

    /**
     * The documents in a student's file, from the admission they came through.
     *
     * <p>The same rows, not copies: a certificate produced at admission is the certificate the
     * institution holds, and duplicating it into a second table would give the registry two
     * answers to "has this been verified?" the first time one was updated.
     *
     * @param studentPublicId the student
     * @return the checklist as it stood at admission, or empty where the student was not
     *         admitted through an application in this product
     */
    List<ApplicationDocumentResponse> forStudent(String studentPublicId);

    /**
     * Takes a document in against one line of the checklist.
     *
     * <p>Uploading again against the same line replaces what is there: an admissions officer
     * looking at two mark sheets cannot tell which one counts.
     *
     * @param applicationPublicId the application
     * @param documentType        the line of the checklist
     * @param documentNumber      the number on the certificate, where it has one
     * @param file                what was produced
     * @return the checklist as it now stands
     * @throws com.smartcampus.campusIntellect.campus.exception.InvalidReferenceException
     *         if the file is empty, too large, or of a type the institution does not accept
     */
    List<ApplicationDocumentResponse> upload(String applicationPublicId, String documentType,
                                             String documentNumber, MultipartFile file);

    /**
     * Records what an officer made of a document.
     *
     * @param documentPublicId the document
     * @param request          the verdict, and the reason where it is not a pass
     * @return the checklist as it now stands
     */
    List<ApplicationDocumentResponse> verify(String documentPublicId,
                                             DocumentVerificationRequest request);

    /**
     * Removes a document that should not have been taken in.
     *
     * @param documentPublicId the document
     * @return the checklist as it now stands
     */
    List<ApplicationDocumentResponse> remove(String documentPublicId);

    /**
     * The bytes of one document, for showing or downloading it.
     *
     * @param documentPublicId the document
     * @return the file, with the name and type it was uploaded under
     */
    StoredFile read(String documentPublicId);

    /** A file as it comes back out of storage. */
    record StoredFile(String fileName, String contentType, byte[] content) {
    }
}
