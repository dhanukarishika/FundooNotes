package com.fundoonotes.service;

import com.fundoonotes.dto.request.UserRegisterRequestDto;
import com.fundoonotes.entity.User;
import com.fundoonotes.exception.UserAlreadyExistsException;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {
    private UserRepository repository;
    private PasswordEncoder encoder;
    private UserServiceImpl service;

    @BeforeEach
    void setup() {
        repository = mock(UserRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UserServiceImpl(repository, encoder);
    }

    @Test
    void registersUserWithEncodedPasswordAndNormalizedEmail() {
        UserRegisterRequestDto request =
                new UserRegisterRequestDto(" Rishika ", " Dhanuka ", "RISHIKA@Example.com ",
                        "securePassword123");
        when(repository.existsByEmail("rishika@example.com")).thenReturn(false);
        when(encoder.encode("securePassword123")).thenReturn("bcrypt-hash");
        when(repository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(15L);
            return user;
        });

        var response = service.register(request);
        assertEquals(15L, response.id());
        assertEquals("Rishika", response.firstName());
        assertEquals("rishika@example.com", response.email());
        verify(encoder).encode("securePassword123");
        org.mockito.ArgumentCaptor<User> captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        assertEquals("bcrypt-hash", captor.getValue().getPassword());
        assertNotEquals("securePassword123", captor.getValue().getPassword());
    }

    @Test
    void rejectsAlreadyRegisteredEmail() {
        when(repository.existsByEmail("taken@example.com")).thenReturn(true);
        assertThrows(UserAlreadyExistsException.class, () -> service.register(
                new UserRegisterRequestDto("Name", null, "taken@example.com", "secure123")));
    }

    @Test
    void turnsDuplicateDatabaseInsertIntoConflict() {
        when(repository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));
        when(encoder.encode(any())).thenReturn("bcrypt-hash");
        assertThrows(UserAlreadyExistsException.class, () -> service.register(
                new UserRegisterRequestDto("Name", null, "taken@example.com", "secure123")));
    }
}
