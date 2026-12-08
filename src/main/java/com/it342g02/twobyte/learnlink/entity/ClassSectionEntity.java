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
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "class_section")
public class ClassSectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "class_id")
    private Long classId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "teacher_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_class_section_teacher"))
    private UserEntity teacher;

    @Min(1)
    @Column(name = "grade_level", nullable = false)
    private int gradeLevel;

    @NotBlank
    @Size(max = 64)
    @Column(name = "section_name", nullable = false, length = 64)
    private String sectionName;

    public ClassSectionEntity() {
    }

    public ClassSectionEntity(UserEntity teacher, int gradeLevel, String sectionName) {
        this.teacher = teacher;
        this.gradeLevel = gradeLevel;
        this.sectionName = sectionName;
    }

    public Long getClassId() {
        return classId;
    }

    public UserEntity getTeacher() {
        return teacher;
    }

    public int getGradeLevel() {
        return gradeLevel;
    }

    public String getSectionName() {
        return sectionName;
    }

    public void setTeacher(UserEntity teacher) {
        this.teacher = teacher;
    }

    public void setGradeLevel(int gradeLevel) {
        this.gradeLevel = gradeLevel;
    }

    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }
}
