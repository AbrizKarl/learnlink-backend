package com.it342g02.twobyte.learnlink.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(
        name = "lesson_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lesson_progress_student_topic",
                columnNames = {"student_id", "topic_id"}))
public class LessonProgressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "progress_id")
    private Long progressId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "student_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_lesson_progress_student"))
    private UserEntity student;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "topic_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_lesson_progress_topic"))
    private TopicEntity topic;

    @NotNull
    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected LessonProgressEntity() {
    }

    public LessonProgressEntity(UserEntity student, TopicEntity topic, Instant completedAt) {
        this.student = student;
        this.topic = topic;
        this.completedAt = completedAt;
    }

    public Long getProgressId() {
        return progressId;
    }

    public UserEntity getStudent() {
        return student;
    }

    public TopicEntity getTopic() {
        return topic;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
