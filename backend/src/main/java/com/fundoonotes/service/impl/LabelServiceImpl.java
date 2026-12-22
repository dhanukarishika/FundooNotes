package com.fundoonotes.service.impl;

import com.fundoonotes.dto.request.LabelRequestDto;
import com.fundoonotes.dto.response.LabelResponseDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.entity.Label;
import com.fundoonotes.entity.Note;
import com.fundoonotes.exception.DuplicateResourceException;
import com.fundoonotes.exception.InvalidNoteStateException;
import com.fundoonotes.exception.ResourceNotFoundException;
import com.fundoonotes.repository.LabelRepository;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.LabelService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LabelServiceImpl implements LabelService {
    private final LabelRepository labels;
    private final NoteRepository notes;
    private final UserRepository users;

    public LabelServiceImpl(LabelRepository labels, NoteRepository notes,
                            UserRepository users) {
        this.labels = labels;
        this.notes = notes;
        this.users = users;
    }

    private Label ownedLabel(Long userId, Long labelId) {
        return labels.findByIdAndUserId(labelId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Label not found"));
    }

    private Note ownedNote(Long userId, Long noteId) {
        return notes.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found"));
    }

    private String normalizedName(LabelRequestDto request) {
        String name = request.name().trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Label name is required");
        return name;
    }

    @Override
    @Transactional
    public LabelResponseDto create(Long userId, LabelRequestDto request) {
        String name = normalizedName(request);
        if (labels.existsByUserIdAndName(userId, name)) {
            throw new DuplicateResourceException("Label already exists");
        }
        Label label = new Label();
        label.setName(name);
        label.setUser(users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found")));
        try {
            return toResponse(labels.saveAndFlush(label));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("Label already exists");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabelResponseDto> list(Long userId) {
        return labels.findByUserIdOrderByNameAsc(userId).stream()
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public LabelResponseDto rename(Long userId, Long labelId, LabelRequestDto request) {
        Label label = ownedLabel(userId, labelId);
        String name = normalizedName(request);
        if (!label.getName().equals(name) && labels.existsByUserIdAndName(userId, name)) {
            throw new DuplicateResourceException("Label already exists");
        }
        label.setName(name);
        try {
            return toResponse(labels.saveAndFlush(label));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("Label already exists");
        }
    }

    @Override
    @Transactional
    public void delete(Long userId, Long labelId) {
        Label label = ownedLabel(userId, labelId);
        for (Note note : notes.findAllByOwnerAndLabel(userId, labelId)) {
            note.getLabels().remove(label);
            notes.save(note);
        }
        notes.flush();
        labels.delete(label);
    }

    @Override
    @Transactional
    public NoteResponseDto addToNote(Long userId, Long noteId, Long labelId) {
        Note note = ownedNote(userId, noteId);
        Label label = ownedLabel(userId, labelId);
        if (note.isTrashed()) throw new InvalidNoteStateException("Restore note before labeling");
        note.getLabels().add(label);
        return toNoteResponse(notes.saveAndFlush(note));
    }

    @Override
    @Transactional
    public NoteResponseDto removeFromNote(Long userId, Long noteId, Long labelId) {
        Note note = ownedNote(userId, noteId);
        Label label = ownedLabel(userId, labelId);
        note.getLabels().remove(label);
        return toNoteResponse(notes.saveAndFlush(note));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResponseDto> notesForLabel(Long userId, Long labelId) {
        ownedLabel(userId, labelId);
        return notes.findByOwnerAndLabel(userId, labelId).stream()
                .map(this::toNoteResponse).toList();
    }

    private LabelResponseDto toResponse(Label label) {
        return new LabelResponseDto(label.getId(), label.getName());
    }

    private NoteResponseDto toNoteResponse(Note note) {
        return new NoteResponseDto(note.getId(), note.getTitle(), note.getDescription(),
                note.isPinned(), note.isArchived(), note.isTrashed(),
                note.getCreatedAt(), note.getUpdatedAt());
    }
}
