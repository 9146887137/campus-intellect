package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    @Query("SELECT u.id FROM User u WHERE u.username = :username")
    Optional<Long> findIdByUsername(@Param("username") String username);

    @Query("SELECT u.username FROM User u WHERE u.id = :userId")
    Optional<String> findUsernameById(@Param("userId") Long userId);
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    @Query("SELECT DISTINCT u FROM User u JOIN u.roles r WHERE u.institution.id = :institutionId AND r IN :roles")
    List<User> findInstitutionAdminsByInstitutionId(@Param("institutionId") Long institutionId, @Param("roles") java.util.List<com.smartcampus.campusIntellect.model.User.Role> roles);

    /** Get only admin user IDs - avoids loading User.roles (prevents shared collection error) */
    @Query("SELECT DISTINCT u.id FROM User u JOIN u.roles r WHERE u.institution.id = :institutionId AND r IN :roles")
    List<Long> findInstitutionAdminIdsByInstitutionId(@Param("institutionId") Long institutionId, @Param("roles") java.util.List<com.smartcampus.campusIntellect.model.User.Role> roles);
}

