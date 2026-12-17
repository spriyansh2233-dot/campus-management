package com.campusresolve.controller;

import com.campusresolve.dto.*;
import com.campusresolve.entity.ComplaintStatus;
import org.springframework.dao.OptimisticLockingFailureException;
import com.campusresolve.service.ComplaintService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    private final ComplaintService service;
    public ComplaintController(ComplaintService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ComplaintResponse> create(@Valid @RequestBody ComplaintCreateRequest input,
                                                    Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(authentication.getName(), input));
    }
    @GetMapping("/my")
    public List<ComplaintResponse> mine(Authentication auth,
                                        @RequestParam(required = false) Integer page,
                                        @RequestParam(required = false) Integer size) {
        return service.myComplaints(auth.getName(), pagination(page, size));
    }

    private Pageable pagination(Integer page, Integer size) {
        if (page == null && size == null) {
            return Pageable.unpaged();
        }
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? 20 : size;
        if (pageNumber < 0 || pageSize < 1 || pageSize > 100
                || (long) pageNumber * pageSize > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return PageRequest.of(pageNumber, pageSize);
    }
    @GetMapping
    public List<ComplaintResponse> all(@RequestParam(required = false) ComplaintStatus status,
                                       @RequestParam(required = false) Long categoryId,
                                       @RequestParam(required = false) Integer page,
                                       @RequestParam(required = false) Integer size) {
        return service.all(status, categoryId, pagination(page, size));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> complaintError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(error.getBody());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail concurrentChange() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "Another update changed this complaint. Reload it before retrying.");
    }
    @GetMapping("/dashboard")
    public DashboardResponse dashboard() { return service.dashboard(); }
    @GetMapping("/{id}")
    public ComplaintResponse one(@PathVariable Long id, Authentication auth) {
        return service.one(id, auth.getName());
    }
    @PutMapping("/{id}/assign")
    public ComplaintResponse assign(@PathVariable Long id, @Valid @RequestBody AssignStaffRequest input) {
        return service.assign(id, input);
    }
    @PutMapping("/{id}/status")
    public ComplaintResponse status(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest input) {
        return service.updateStatus(id, input);
    }
}
