package com.it342g02.twobyte.learnlink.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;

class ClassEnrollmentEntitiesTest {

    @Test
    void classSectionRequiresTeacherPositiveGradeAndSectionName() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            ClassSectionEntity invalid = new ClassSectionEntity(null, 0, " ");
            Set<ConstraintViolation<ClassSectionEntity>> violations = validator.validate(invalid);

            assertEquals(3, violations.size());
        }
    }

    @Test
    void classSubjectRequiresBothRelationships() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            ClassSubjectEntity invalid = new ClassSubjectEntity(null, null);

            assertEquals(2, validator.validate(invalid).size());
        }
    }

    @Test
    void enrollmentRequiresClassAndStudent() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            ClassEnrollmentEntity invalid = new ClassEnrollmentEntity(null, null);

            assertEquals(2, validator.validate(invalid).size());
        }
    }

    @Test
    void validClassSectionPassesValidation() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            UserEntity teacher = new UserEntity("Teacher One", "teacher@example.com", "hash", "Teacher");
            ClassSectionEntity valid = new ClassSectionEntity(teacher, 6, "6-A");

            assertFalse(validator.validate(valid).iterator().hasNext());
        }
    }
}
