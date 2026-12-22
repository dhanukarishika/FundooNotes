package com.fundoonotes.controller;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.request.NoteReminderRequestDto;
import com.fundoonotes.dto.response.NoteReminderResponseDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.service.NoteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/notes")
public class NoteController {
    private final NoteService notes;

    public NoteController(NoteService notes) {
        this.notes = notes;
    }

    @PostMapping
    public ResponseEntity<NoteResponseDto> create(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody NoteRequestDto request) {
        NoteResponseDto created = notes.create(userId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<NoteResponseDto> all(@AuthenticationPrincipal Long userId) {
        return notes.getAll(userId);
    }

    @GetMapping("/search")
    public List<NoteResponseDto> search(@AuthenticationPrincipal Long userId,
            @RequestParam(name = "q") String query) {
        return notes.search(userId, query);
    }

    @GetMapping("/reminders")
    public List<NoteReminderResponseDto> reminders(@AuthenticationPrincipal Long userId) {
        return notes.upcomingReminders(userId);
    }

    @PutMapping("/{id}/reminder")
    public NoteReminderResponseDto setReminder(@AuthenticationPrincipal Long userId,
            @PathVariable Long id, @Valid @RequestBody NoteReminderRequestDto request) {
        return notes.setReminder(userId, id, request.reminderAt());
    }

    @DeleteMapping("/{id}/reminder")
    public ResponseEntity<Void> clearReminder(@AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        notes.clearReminder(userId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public NoteResponseDto get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.getById(userId, id);
    }

    @PutMapping("/{id}")
    public NoteResponseDto update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                  @Valid @RequestBody NoteRequestDto request) {
        return notes.update(userId, id, request);
    }

    // DELETE now moves a note to trash. Permanent deletion is a separate endpoint.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        notes.delete(userId, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/permanent")
    public ResponseEntity<Void> permanentlyDelete(
            @AuthenticationPrincipal Long userId, @PathVariable Long id) {
        notes.deletePermanently(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/pin")
    public NoteResponseDto pin(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.pin(userId, id, true);
    }

    @PatchMapping("/{id}/unpin")
    public NoteResponseDto unpin(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.pin(userId, id, false);
    }

    @PatchMapping("/{id}/archive")
    public NoteResponseDto archive(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.archive(userId, id, true);
    }

    @PatchMapping("/{id}/unarchive")
    public NoteResponseDto unarchive(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.archive(userId, id, false);
    }

    @PatchMapping("/{id}/trash")
    public NoteResponseDto moveToTrash(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.trash(userId, id);
    }

    @PatchMapping("/{id}/restore")
    public NoteResponseDto restore(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.restore(userId, id);
    }

    @GetMapping("/archived")
    public List<NoteResponseDto> archived(@AuthenticationPrincipal Long userId) {
        return notes.getArchived(userId);
    }

    @GetMapping("/trash")
    public List<NoteResponseDto> trash(@AuthenticationPrincipal Long userId) {
        return notes.getTrash(userId);
    }
}
