package com.fundoonotes.service.impl;

import com.fundoonotes.dto.request.UserRegisterRequestDto;
import com.fundoonotes.dto.response.UserResponseDto;
import com.fundoonotes.entity.User;
import com.fundoonotes.exception.DuplicateResourceException;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.UserService;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserServiceImpl(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public UserResponseDto register(UserRegisterRequestDto request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        User user = new User();
        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName() == null ? null : request.lastName().strip());
        user.setEmail(email);
        user.setPassword(encoder.encode(request.password()));
        try {
            User created = users.saveAndFlush(user);
            return new UserResponseDto(created.getId(), created.getFirstName(),
                    created.getLastName(), created.getEmail());
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException("Email is already registered");
        }
    }
}
