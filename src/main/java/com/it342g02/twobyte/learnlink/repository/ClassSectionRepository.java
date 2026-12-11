package com.it342g02.twobyte.learnlink.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;

@Repository
public interface ClassSectionRepository extends JpaRepository<ClassSectionEntity, Long> {

    List<ClassSectionEntity> findAllByTeacher_UserId(Long userId);

    boolean existsByGradeLevelAndSectionNameIgnoreCase(
            int gradeLevel,
            String sectionName);
}
