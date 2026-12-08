package com.it342g02.twobyte.learnlink.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.TopicEntity;

@Repository
public interface TopicRepository extends JpaRepository<TopicEntity, Integer> {

    List<TopicEntity> findAllBySubjectIdIn(Collection<Integer> subjectIds);
}
