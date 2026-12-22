package com.fundoonotes.service.impl;

import com.fundoonotes.cache.NoteCacheStore;
import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.exception.ResourceNotFoundException;
import com.fundoonotes.exception.InvalidNoteStateException;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.NoteService;
import java.time.Instant;
import java.util.List;
import com.fundoonotes.dto.response.NoteReminderResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteServiceImpl implements NoteService {
    private final NoteRepository notes;
    private final UserRepository users;
    private final NoteCacheStore cache;

    public NoteServiceImpl(NoteRepository notes, UserRepository users, NoteCacheStore cache) {
        this.notes = notes;
        this.users = users;
        this.cache = cache;
    }

    @Override
    @Transactional
    public NoteResponseDto create(Long userId, NoteRequestDto request) {
        User owner = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Note note = new Note();
        note.setUser(owner);
        note.setTitle(request.title().trim());
        note.setDescription(request.description());
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, saved.getId());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public NoteResponseDto getById(Long userId, Long noteId) {
        return cache.get(userId, noteId).orElseGet(() -> {
            NoteResponseDto response = toResponse(findOwnedNote(userId, noteId));
            cache.put(userId, response);
            return response;
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getAll(Long userId) {
        return notes.findByUserIdAndArchivedFalseAndTrashedFalse(userId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> search(Long userId, String query) {
        String term = query.trim();
        if (term.isBlank()) return getAll(userId);
        return notes.searchOwnedNotes(userId, term).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public NoteResponseDto update(Long userId, Long noteId, NoteRequestDto request) {
        Note note = findOwnedNote(userId, noteId);
        note.setTitle(request.title().trim());
        note.setDescription(request.description());
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public NoteReminderResponseDto setReminder(Long userId, Long noteId, Instant reminderAt) {
        Note note = findOwnedNote(userId, noteId);
        ensureNotTrashed(note);
        if (reminderAt == null || !reminderAt.isAfter(Instant.now())) {
            throw new InvalidNoteStateException("Reminder must be scheduled in the future");
        }
        note.setReminderAt(reminderAt);
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toReminderResponse(saved);
    }

    @Override
    @Transactional
    public void clearReminder(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        note.setReminderAt(null);
        notes.saveAndFlush(note);
        cache.evict(userId, noteId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteReminderResponseDto> upcomingReminders(Long userId) {
        return notes.findByUserIdAndTrashedFalseAndReminderAtAfterOrderByReminderAtAsc(
                userId, Instant.now()).stream().map(this::toReminderResponse).toList();
    }

    private NoteReminderResponseDto toReminderResponse(Note note) {
        return new NoteReminderResponseDto(note.getId(), note.getTitle(), note.getReminderAt());
    }

    @Override
    @Transactional
    public void delete(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        note.setTrashed(true);
        note.setPinned(false);
        note.setReminderAt(null);
        notes.saveAndFlush(note);
        cache.evict(userId, noteId);
    }

    @Override
    @Transactional
    public void deletePermanently(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        if (!note.isTrashed()) {
            throw new InvalidNoteStateException("Move note to trash before permanent deletion");
        }
        notes.delete(note);
        cache.evict(userId, noteId);
    }

    @Override
    @Transactional
    public NoteResponseDto pin(Long userId, Long noteId, boolean pinned) {
        Note note = findOwnedNote(userId, noteId);
        ensureNotTrashed(note);
        if (pinned && note.isArchived()) {
            note.setArchived(false);
        }
        note.setPinned(pinned);
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public NoteResponseDto archive(Long userId, Long noteId, boolean archived) {
        Note note = findOwnedNote(userId, noteId);
        ensureNotTrashed(note);
        note.setArchived(archived);
        if (archived) note.setPinned(false);
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public NoteResponseDto trash(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        note.setTrashed(true);
        note.setPinned(false);
        // A trashed note must not retain a scheduled notification.
        note.setReminderAt(null);
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public NoteResponseDto restore(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        if (!note.isTrashed()) {
            throw new InvalidNoteStateException("Only trashed notes can be restored");
        }
        note.setTrashed(false);
        Note saved = notes.saveAndFlush(note);
        cache.evict(userId, noteId);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getArchived(Long userId) {
        return notes.findByUserIdAndArchivedTrueAndTrashedFalse(userId).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getTrash(Long userId) {
        return notes.findByUserIdAndTrashedTrue(userId).stream()
                .map(this::toResponse).toList();
    }

    private void ensureNotTrashed(Note note) {
        if (note.isTrashed()) {
            throw new InvalidNoteStateException("Cannot modify a trashed note before restoring it");
        }
    }

    private Note findOwnedNote(Long userId, Long noteId) {
        return notes.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found"));
    }

    private NoteResponseDto toResponse(Note note) {
        return new NoteResponseDto(note.getId(), note.getTitle(), note.getDescription(),
                note.isPinned(), note.isArchived(), note.isTrashed(),
                note.getCreatedAt(), note.getUpdatedAt());
    }
}
