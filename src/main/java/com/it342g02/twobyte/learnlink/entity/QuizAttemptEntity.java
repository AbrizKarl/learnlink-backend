
package com.it342g02.twobyte.learnlink.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "quiz_attempt")
public class QuizAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int attemptId;

    private int studentId;
    private int quizId;
    private int score;
    @Column(name = "total_questions")
    private Integer totalQuestions;
    private LocalDate dateTaken;

    public QuizAttemptEntity() {
    }

    public QuizAttemptEntity(int studentId, int quizId, int score, LocalDate dateTaken) {
        this(studentId, quizId, score, dateTaken, null);
    }

    public QuizAttemptEntity(
            int studentId,
            int quizId,
            int score,
            LocalDate dateTaken,
            Integer totalQuestions) {
        this.studentId = studentId;
        this.quizId = quizId;
        this.score = score;
        this.dateTaken = dateTaken;
        this.totalQuestions = totalQuestions;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public int getStudentId() {
        return studentId;
    }

    public int getQuizId() {
        return quizId;
    }

    public int getScore() {
        return score;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public LocalDate getDateTaken() {
        return dateTaken;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public void setQuizId(int quizId) {
        this.quizId = quizId;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public void setDateTaken(LocalDate dateTaken) {
        this.dateTaken = dateTaken;
    }
}
