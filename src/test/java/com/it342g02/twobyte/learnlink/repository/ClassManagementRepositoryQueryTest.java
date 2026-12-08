package com.it342g02.twobyte.learnlink.repository;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.query.parser.PartTree;

import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.QuestionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;

class ClassManagementRepositoryQueryTest {

    @Test
    void nestedRepositoryQueryPropertiesResolve() {
        assertDoesNotThrow(() -> new PartTree("findAllByTeacher_UserId", ClassSectionEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByClassSection_ClassId", ClassSubjectEntity.class));
        assertDoesNotThrow(() -> new PartTree("findByStudent_UserId", ClassEnrollmentEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByClassSection_ClassId", ClassEnrollmentEntity.class));
        assertDoesNotThrow(() -> new PartTree("existsBySubject_SubjectId", ClassSubjectEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByTeacherId", SubjectEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllBySubjectIdIn", TopicEntity.class));
        assertDoesNotThrow(() -> new PartTree(
                "findByStudent_UserIdAndTopic_TopicId",
                LessonProgressEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByStudent_UserId", LessonProgressEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByTopic_TopicIdIn", LessonProgressEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByTopicIdIn", QuizEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByQuizIdIn", QuestionEntity.class));
        assertDoesNotThrow(() -> new PartTree("findAllByStudentIdInOrderByDateTakenDesc", QuizAttemptEntity.class));
        assertDoesNotThrow(() -> new PartTree(
                "findAllByStudentIdInAndQuizIdInOrderByDateTakenDesc",
                QuizAttemptEntity.class));
    }
}
