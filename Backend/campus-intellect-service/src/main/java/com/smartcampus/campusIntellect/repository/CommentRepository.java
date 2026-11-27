package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.enums.EntityType;
import com.smartcampus.campusIntellect.model.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("SELECT c FROM Comment c WHERE c.entityType = :entityType AND c.entityId = :entityId ORDER BY c.createdTime ASC")
    List<Comment> findByEntityTypeAndEntityId(
            @Param("entityType") EntityType entityType,
            @Param("entityId") Long entityId);
}
