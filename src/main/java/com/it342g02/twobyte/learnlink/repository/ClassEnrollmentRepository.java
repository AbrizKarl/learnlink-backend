package com.it342g02.twobyte.learnlink.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;

@Repository
public interface ClassEnrollmentRepository extends JpaRepository<ClassEnrollmentEntity, Long> {

    Optional<ClassEnrollmentEntity> findByStudent_UserId(Long userId);

    List<ClassEnrollmentEntity> findAllByClassSection_ClassId(Long classId);
}
