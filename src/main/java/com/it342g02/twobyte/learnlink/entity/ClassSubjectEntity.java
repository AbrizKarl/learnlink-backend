package com.it342g02.twobyte.learnlink.entity;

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
        name = "class_subject",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_class_subject_pair",
                columnNames = {"class_id", "subject_id"}))
public class ClassSubjectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "class_subject_id")
    private Long classSubjectId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "class_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_class_subject_class"))
    private ClassSectionEntity classSection;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "subject_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_class_subject_subject"))
    private SubjectEntity subject;

    public ClassSubjectEntity() {
    }

    public ClassSubjectEntity(ClassSectionEntity classSection, SubjectEntity subject) {
        this.classSection = classSection;
        this.subject = subject;
    }

    public Long getClassSubjectId() {
        return classSubjectId;
    }

    public ClassSectionEntity getClassSection() {
        return classSection;
    }

    public SubjectEntity getSubject() {
        return subject;
    }

    public void setClassSection(ClassSectionEntity classSection) {
        this.classSection = classSection;
    }

    public void setSubject(SubjectEntity subject) {
        this.subject = subject;
    }
}
