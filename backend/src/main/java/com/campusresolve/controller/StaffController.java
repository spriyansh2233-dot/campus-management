package com.campusresolve.controller;

import com.campusresolve.dto.StaffCreateRequest;
import com.campusresolve.entity.Staff;
import com.campusresolve.repository.StaffRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final StaffRepository staff;
    public StaffController(StaffRepository staff) { this.staff = staff; }
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StaffView(Long id, String name, String department, String email) { }

    private StaffView map(Staff member, boolean showContact) {
        return new StaffView(member.getId(), member.getName(), member.getDepartment(),
            showContact ? member.getEmail() : null);
    }
    @GetMapping
    public List<StaffView> list(Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return staff.findAllByOrderByNameAsc().stream().map(member -> map(member, admin)).toList();
    }
    @PostMapping
    public ResponseEntity<StaffView> create(@Valid @RequestBody StaffCreateRequest input) {
        String email = input.email() == null || input.email().isBlank() ? null : input.email();
        Staff member = staff.save(new Staff(input.name().trim(), input.department().trim(), email));
        return ResponseEntity.status(HttpStatus.CREATED).body(map(member, true));
    }
}
