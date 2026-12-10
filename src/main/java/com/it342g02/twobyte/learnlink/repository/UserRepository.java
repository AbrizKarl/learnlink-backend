package com.it342g02.twobyte.learnlink.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.UserEntity;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    boolean existsByEmail(String email);

    Optional<UserEntity> findByEmail(String email);

    @Query("""
            SELECT u FROM UserEntity u
            WHERE u.role = :role
            AND NOT EXISTS (
                SELECT e FROM ClassEnrollmentEntity e
                WHERE e.student = u
            )
            ORDER BY u.fullName ASC
            """)
    List<UserEntity> findUnenrolledStudentsByRole(@Param("role") String role);
}
