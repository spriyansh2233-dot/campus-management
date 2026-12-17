package com.campusresolve.repository;

import com.campusresolve.entity.Complaint;
import com.campusresolve.entity.ComplaintStatus;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    @EntityGraph(attributePaths = {"student", "category", "assignedStaff"})
    List<Complaint> findByStudent_IdOrderByCreatedAtDescIdDesc(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "category", "assignedStaff"})
    @Query("""
        select c from Complaint c
        where (:status is null or c.status = :status)
          and (:categoryId is null or c.category.id = :categoryId)
        order by c.createdAt desc, c.id desc
        """)
    List<Complaint> findForAdmin(ComplaintStatus status, Long categoryId, Pageable pageable);

    interface StatusCount {
        ComplaintStatus getStatus();
        long getAmount();
    }

    @Query("select c.status as status, count(c) as amount from Complaint c group by c.status")
    List<StatusCount> countByStatus();
}
