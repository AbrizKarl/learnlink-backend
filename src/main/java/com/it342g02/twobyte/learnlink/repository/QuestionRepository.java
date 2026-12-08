package com.it342g02.twobyte.learnlink.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.QuestionEntity;

@Repository
public interface QuestionRepository extends JpaRepository<QuestionEntity, Integer> {
    List<QuestionEntity> findAllByQuizId(int quizId);

    List<QuestionEntity> findAllByQuizIdIn(Collection<Integer> quizIds);
}