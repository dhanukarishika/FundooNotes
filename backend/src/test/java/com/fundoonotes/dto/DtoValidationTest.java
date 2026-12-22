package com.fundoonotes.dto;

import com.fundoonotes.dto.request.LabelRequestDto;
import com.fundoonotes.dto.request.LoginRequestDto;
import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.request.UserRegisterRequestDto;
import com.fundoonotes.dto.response.UserResponseDto;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void prepareValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void acceptsValidRegistration() {
        var request = new UserRegisterRequestDto(
                "Rishika", "Dhanuka", "rishika@example.com", "aSecurePassword123");
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsInvalidRegistrationFields() {
        var request = new UserRegisterRequestDto(" ", "Dhanuka", "wrong-email", "short");
        var violations = validator.validate(request);
        assertEquals(3, violations.size());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("firstName")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("email")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("password")));
    }

    @Test
    void rejectsLoginWithBlankCredentials() {
        assertFalse(validator.validate(new LoginRequestDto("", "")).isEmpty());
        assertTrue(validator.validate(new LoginRequestDto("rishika@example.com", "password")).isEmpty());
    }

    @Test
    void checksNotesAndLabels() {
        assertFalse(validator.validate(new NoteRequestDto(" ", "Body")).isEmpty());
        assertTrue(validator.validate(new NoteRequestDto("Meeting", "")).isEmpty());
        assertFalse(validator.validate(new LabelRequestDto("")).isEmpty());
        assertTrue(validator.validate(new LabelRequestDto("Work")).isEmpty());
    }

    @Test
    void userResponseDoesNotExposePasswordField() {
        var names = java.util.Arrays.stream(UserResponseDto.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName)
                .toList();
        assertFalse(names.contains("password"));
        assertEquals(4, names.size());
    }
}
