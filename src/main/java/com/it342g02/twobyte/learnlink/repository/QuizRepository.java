
package com.it342g02.twobyte.learnlink.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.QuizEntity;

@Repository
public interface QuizRepository extends JpaRepository<QuizEntity, Integer> {

    List<QuizEntity> findAllByTopicIdIn(Collection<Integer> topicIds);
}
