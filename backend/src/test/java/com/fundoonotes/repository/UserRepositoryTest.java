package com.fundoonotes.repository;

import com.fundoonotes.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User createUser(String email) {
        User user = new User();
        user.setFirstName("Rishika");
        user.setLastName("Dhanuka");
        user.setEmail(email);
        user.setPassword("encoded-password-placeholder-for-repository-test");
        return user;
    }

    @Test
    void savesAndFindsUserByEmail() {
        User saved = userRepository.saveAndFlush(createUser("rishika@example.com"));

        assertTrue(saved.getId() != null);
        User found = userRepository.findByEmail("rishika@example.com").orElseThrow();
        assertEquals("Rishika", found.getFirstName());
        assertEquals("Dhanuka", found.getLastName());
    }

    @Test
    void detectsExistingAndMissingEmail() {
        userRepository.saveAndFlush(createUser("known@example.com"));

        assertTrue(userRepository.existsByEmail("known@example.com"));
        assertFalse(userRepository.existsByEmail("missing@example.com"));
        assertTrue(userRepository.findByEmail("missing@example.com").isEmpty());
    }

    @Test
    void rejectsDuplicateEmail() {
        userRepository.saveAndFlush(createUser("duplicate@example.com"));

        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(createUser("duplicate@example.com")));
    }
}
