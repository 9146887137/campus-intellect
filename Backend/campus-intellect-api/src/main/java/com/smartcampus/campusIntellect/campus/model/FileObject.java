package com.smartcampus.campusIntellect.campus.model;

import com.enttribe.core.generic.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Where a stored file actually is, and what it is.
 *
 * <p>One row per file the product holds, whatever produced it. The bytes sit wherever the
 * storage provider says - a bucket in the cloud, a directory on this machine - and this row
 * is the only thing that knows which, so the rest of the application can hand around an id
 * rather than a path.
 *
 * <p>The checksum is kept because a file that cannot be shown to be the one that was uploaded
 * is not evidence of anything, and an admissions office is keeping evidence.
 */
@Entity(name = "CampusFileObject")
@Table(name = "FILE_OBJECT")
@Getter
@Setter
public class FileObject extends Base {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @Column(name = "PUBLIC_ID", length = 26)
    private String publicId;

    @Column(name = "CUSTOMER_ID")
    private Long customerId;

    @Column(name = "INSTITUTION_ID")
    private Long institutionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "STORAGE_PROVIDER", length = 20)
    private FileStorageProvider storageProvider;

    @Column(name = "BUCKET", length = 100)
    private String bucket;

    /** Where it is inside that bucket or directory. */
    @Column(name = "OBJECT_KEY", length = 500)
    private String objectKey;

    @Column(name = "ORIGINAL_NAME", length = 255)
    private String originalName;

    @Column(name = "CONTENT_TYPE", length = 120)
    private String contentType;

    @Column(name = "SIZE_BYTES")
    private Long sizeBytes;

    @Column(name = "CHECKSUM_SHA256", length = 64)
    private String checksumSha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "VISIBILITY", length = 20)
    private FileVisibility visibility;

    /** What it was uploaded for, which is how a retention rule finds it later. */
    @Column(name = "PURPOSE", length = 40)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(name = "SCAN_STATUS", length = 20)
    private FileScanStatus scanStatus;

    @Column(name = "UPLOADED_BY")
    private Long uploadedBy;

    @Column(name = "DELETED_AT")
    private LocalDateTime deletedAt;
}
