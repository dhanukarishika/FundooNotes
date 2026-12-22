package com.fundoonotes.repository;

import com.fundoonotes.entity.Note;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {

    // Always filter by owner; note IDs are not authorization on their own.
    Optional<Note> findByIdAndUserId(Long noteId, Long userId);

    List<Note> findByUserIdAndTrashedFalseAndReminderAtAfterOrderByReminderAtAsc(
            Long userId, Instant now);

    List<Note> findByUserId(Long userId);

    List<Note> findByUserIdAndArchivedFalseAndTrashedFalse(Long userId);

    List<Note> findByUserIdAndArchivedTrueAndTrashedFalse(Long userId);

    List<Note> findByUserIdAndTrashedTrue(Long userId);

    List<Note> findByUserIdAndTitleContainingIgnoreCaseAndTrashedFalse(Long userId, String keyword);
    @Query("select distinct n from Note n where n.user.id = :userId and n.trashed = false " +
            "and (lower(n.title) like lower(concat('%', :term, '%')) " +
            "or lower(coalesce(n.description, '')) like lower(concat('%', :term, '%')))")
    List<Note> searchOwnedNotes(@Param("userId") Long userId, @Param("term") String term);

    @Query("select distinct n from Note n join n.labels l " +
            "where n.user.id = :userId and l.id = :labelId and n.trashed = false")
    List<Note> findByOwnerAndLabel(@Param("userId") Long userId,
            @Param("labelId") Long labelId);

    @Query("select distinct n from Note n join n.labels l " +
            "where n.user.id = :userId and l.id = :labelId")
    List<Note> findAllByOwnerAndLabel(@Param("userId") Long userId,
            @Param("labelId") Long labelId);
}

