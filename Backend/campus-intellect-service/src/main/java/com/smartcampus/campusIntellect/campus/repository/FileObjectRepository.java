package com.smartcampus.campusIntellect.campus.repository;

import com.smartcampus.campusIntellect.campus.model.FileObject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Data access for {@link FileObject}.
 *
 * <p>Owned by {@code FileStorageService}, which is the only thing that should know where the
 * bytes of a file are.
 */
@Repository("campusFileObjectRepository")
public interface FileObjectRepository extends JpaRepository<FileObject, Long> {

    Optional<FileObject> findByPublicIdAndCustomerId(String publicId, Long customerId);
}
