package com.it342g02.twobyte.learnlink.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;

@Repository
public interface ClassSubjectRepository extends JpaRepository<ClassSubjectEntity, Long> {

    List<ClassSubjectEntity> findAllByClassSection_ClassId(Long classId);

    boolean existsBySubject_SubjectId(int subjectId);
}
