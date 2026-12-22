package com.fundoonotes.repository;

import com.fundoonotes.entity.Note;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {

    // Always filter by owner; note IDs are not authorization on their own.
    Optional<Note> findByIdAndUserId(Long noteId, Long userId);

    List<Note> findByUserId(Long userId);

    List<Note> findByUserIdAndArchivedFalseAndTrashedFalse(Long userId);

    List<Note> findByUserIdAndArchivedTrueAndTrashedFalse(Long userId);

    List<Note> findByUserIdAndTrashedTrue(Long userId);

    List<Note> findByUserIdAndTitleContainingIgnoreCaseAndTrashedFalse(Long userId, String keyword);
}
