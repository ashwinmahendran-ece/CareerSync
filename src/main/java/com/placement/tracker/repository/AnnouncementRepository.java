package com.placement.tracker.repository;

import com.placement.tracker.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("SELECT a FROM Announcement a WHERE a.isActive = true AND " +
           "(a.isGlobal = true OR a.drive.id = :driveId) ORDER BY a.createdAt DESC")
    List<Announcement> findActiveForDrive(@Param("driveId") Long driveId);

    @Query("SELECT a FROM Announcement a WHERE a.isActive = true AND a.isGlobal = true ORDER BY a.createdAt DESC")
    Page<Announcement> findGlobalAnnouncements(Pageable pageable);
}
