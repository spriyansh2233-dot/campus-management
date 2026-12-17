package com.campusresolve.service;

import com.campusresolve.dto.RegisterRequest;
import com.campusresolve.dto.UserResponse;
import com.campusresolve.entity.AppUser;
import com.campusresolve.entity.Role;
import com.campusresolve.repository.UserRepository;
import com.campusresolve.security.CampusPasswordEncoder;
import java.util.Locale;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    public StudentService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (!CampusPasswordEncoder.fitsBcryptLimit(request.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw duplicateEmail();
        }
        AppUser user = new AppUser();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT); // Public registration cannot create an admin.
        AppUser saved = saveStudent(user);
        return new UserResponse(saved.getId(), saved.getName(), saved.getEmail(), saved.getRole().name());
    }

    private AppUser saveStudent(AppUser user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // Email is the only caller-supplied unique key on a new user.
            if (exception instanceof DuplicateKeyException
                    || exception.getCause() instanceof ConstraintViolationException violation
                        && violation.getKind() == ConstraintKind.UNIQUE) {
                throw duplicateEmail();
            }
            throw exception;
        }
    }

    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
    }
}
