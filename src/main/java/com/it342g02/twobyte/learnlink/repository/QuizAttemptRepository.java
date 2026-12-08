
package com.it342g02.twobyte.learnlink.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttemptEntity, Integer> {

    List<QuizAttemptEntity> findAllByStudentIdOrderByDateTakenDesc(int studentId);

    List<QuizAttemptEntity> findAllByStudentIdInOrderByDateTakenDesc(Collection<Integer> studentIds);

    List<QuizAttemptEntity> findAllByStudentIdInAndQuizIdInOrderByDateTakenDesc(
            Collection<Integer> studentIds,
            Collection<Integer> quizIds);
}
