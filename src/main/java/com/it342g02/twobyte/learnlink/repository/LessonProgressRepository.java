package com.it342g02.twobyte.learnlink.repository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;

@Repository
public interface LessonProgressRepository extends JpaRepository<LessonProgressEntity, Long> {

    Optional<LessonProgressEntity> findByStudent_UserIdAndTopic_TopicId(Long studentId, int topicId);

    List<LessonProgressEntity> findAllByStudent_UserId(Long studentId);

    List<LessonProgressEntity> findAllByTopic_TopicIdIn(Collection<Integer> topicIds);
}
