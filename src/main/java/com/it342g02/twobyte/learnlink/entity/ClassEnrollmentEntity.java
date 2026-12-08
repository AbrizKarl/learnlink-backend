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
        name = "class_enrollment",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_class_enrollment_student",
                columnNames = "student_id"))
public class ClassEnrollmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "enrollment_id")
    private Long enrollmentId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "class_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_class_enrollment_class"))
    private ClassSectionEntity classSection;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "student_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_class_enrollment_student"))
    private UserEntity student;

    public ClassEnrollmentEntity() {
    }

    public ClassEnrollmentEntity(ClassSectionEntity classSection, UserEntity student) {
        this.classSection = classSection;
        this.student = student;
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public ClassSectionEntity getClassSection() {
        return classSection;
    }

    public UserEntity getStudent() {
        return student;
    }

    public void setClassSection(ClassSectionEntity classSection) {
        this.classSection = classSection;
    }

    public void setStudent(UserEntity student) {
        this.student = student;
    }
}
