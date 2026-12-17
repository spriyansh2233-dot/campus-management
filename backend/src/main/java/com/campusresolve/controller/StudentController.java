package com.campusresolve.controller;

import com.campusresolve.dto.*;
import com.campusresolve.entity.AppUser;
import com.campusresolve.repository.UserRepository;
import com.campusresolve.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class StudentController {
    private final StudentService students;
    private final UserRepository users;
    public StudentController(StudentService students, UserRepository users) {
        this.students = students; this.users = users;
    }
    @PostMapping("/students/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(students.register(input));
    }
    // With HTTP Basic, successful authentication is verified by calling /api/auth/me.
    @GetMapping("/auth/me")
    public UserResponse me(Authentication authentication) {
        AppUser user = users.findByEmailIgnoreCase(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole().name());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> identityError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(exception.getBody());
    }
}
