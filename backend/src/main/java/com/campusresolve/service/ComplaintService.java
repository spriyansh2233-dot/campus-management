package com.campusresolve.service;

import com.campusresolve.dto.*;
import com.campusresolve.entity.*;
import com.campusresolve.repository.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.EnumMap;
import java.util.Locale;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ComplaintService {
    private final ComplaintRepository complaints;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final StaffRepository staff;

    public ComplaintService(ComplaintRepository complaints, UserRepository users,
                            CategoryRepository categories, StaffRepository staff) {
        this.complaints = complaints;
        this.users = users;
        this.categories = categories;
        this.staff = staff;
    }

    private AppUser user(String email) {
        return users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }
    private Complaint find(Long id) {
        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complaint ID must be positive");
        }
        return complaints.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
    }
    private ComplaintResponse map(Complaint c) {
        return new ComplaintResponse(c.getId(), c.getTicketCode(), c.getCategory().getName(),
            c.getLocation(), c.getDescription(), c.getStatus().name(), c.getStudent().getName(),
            c.getAssignedStaff() == null ? null : c.getAssignedStaff().getName(),
            c.getCreatedAt(), c.getUpdatedAt(), c.getResolvedAt());
    }

    @Transactional
    public ComplaintResponse create(String email, ComplaintCreateRequest input) {
        AppUser student = user(email);
        if (student.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can submit complaints");
        }
        Category category = categories.findById(input.categoryId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        Complaint complaint = new Complaint();
        complaint.setStudent(student);
        complaint.setCategory(category);
        complaint.setLocation(input.location().trim());
        complaint.setDescription(input.description().trim());
        // Database-generated numeric ID avoids collisions, even for simultaneous requests.
        complaints.saveAndFlush(complaint);
        complaint.setTicketCode(String.format(Locale.ROOT, "CMP-%d-%06d",
            complaint.getCreatedAt().getYear(), complaint.getId()));
        complaints.flush(); // Run @PreUpdate before capturing updatedAt in the response.
        return map(complaint);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> myComplaints(String email, Pageable pageable) {
        return complaints.findByStudent_IdOrderByCreatedAtDescIdDesc(user(email).getId(), pageable)
            .stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintResponse one(Long id, String email) {
        Complaint complaint = find(id);
        AppUser viewer = user(email);
        if (viewer.getRole() != Role.ADMIN && !complaint.getStudent().getId().equals(viewer.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your complaint");
        }
        return map(complaint);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> all(ComplaintStatus status, Long categoryId, Pageable pageable) {
        return complaints.findForAdmin(status, categoryId, pageable).stream().map(this::map).toList();
    }

    @Transactional
    public ComplaintResponse assign(Long id, AssignStaffRequest input) {
        Complaint complaint = find(id);
        if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resolved complaint cannot be reassigned");
        }
        Staff assignee = staff.findById(input.staffId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));
        complaint.setAssignedStaff(assignee);
        complaints.saveAndFlush(complaint);
        return map(complaint);
    }

    @Transactional
    public ComplaintResponse updateStatus(Long id, StatusUpdateRequest input) {
        Complaint complaint = find(id);
        ComplaintStatus oldStatus = complaint.getStatus();
        ComplaintStatus newStatus = input.status();
        if (oldStatus == newStatus) return map(complaint);
        boolean allowed = (oldStatus == ComplaintStatus.PENDING && newStatus == ComplaintStatus.IN_PROGRESS)
            || (oldStatus == ComplaintStatus.IN_PROGRESS && newStatus == ComplaintStatus.RESOLVED);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Allowed order: PENDING -> IN_PROGRESS -> RESOLVED");
        }
        if (newStatus == ComplaintStatus.IN_PROGRESS && complaint.getAssignedStaff() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Assign maintenance staff first");
        }
        complaint.setStatus(newStatus);
        if (newStatus == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        }
        complaints.saveAndFlush(complaint);
        return map(complaint);
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        var counts = new EnumMap<ComplaintStatus, Long>(ComplaintStatus.class);
        for (var group : complaints.countByStatus()) {
            counts.put(group.getStatus(), group.getAmount());
        }
        long pending = counts.getOrDefault(ComplaintStatus.PENDING, 0L);
        long inProgress = counts.getOrDefault(ComplaintStatus.IN_PROGRESS, 0L);
        long resolved = counts.getOrDefault(ComplaintStatus.RESOLVED, 0L);
        long total = pending + inProgress + resolved;
        double rate = total == 0 ? 0 : Math.round(resolved * 10000.0 / total) / 100.0;
        return new DashboardResponse(total, pending, inProgress, resolved, rate);
    }
}
