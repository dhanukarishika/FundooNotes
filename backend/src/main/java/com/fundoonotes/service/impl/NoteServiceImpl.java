package com.fundoonotes.service.impl;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.exception.ResourceNotFoundException;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.NoteService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteServiceImpl implements NoteService {
    private final NoteRepository notes;
    private final UserRepository users;

    public NoteServiceImpl(NoteRepository notes, UserRepository users) {
        this.notes = notes;
        this.users = users;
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
        return toResponse(notes.saveAndFlush(note));
    }

    @Override
    @Transactional(readOnly = true)
    public NoteResponseDto getById(Long userId, Long noteId) {
        return toResponse(findOwnedNote(userId, noteId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> getAll(Long userId) {
        return notes.findByUserId(userId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public NoteResponseDto update(Long userId, Long noteId, NoteRequestDto request) {
        Note note = findOwnedNote(userId, noteId);
        note.setTitle(request.title().trim());
        note.setDescription(request.description());
        return toResponse(notes.saveAndFlush(note));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long noteId) {
        Note note = findOwnedNote(userId, noteId);
        notes.delete(note);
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
