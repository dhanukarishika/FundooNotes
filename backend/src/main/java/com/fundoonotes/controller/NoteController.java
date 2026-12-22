package com.fundoonotes.controller;

import com.fundoonotes.dto.request.NoteRequestDto;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @GetMapping("/{id}")
    public NoteResponseDto get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notes.getById(userId, id);
    }

    @PutMapping("/{id}")
    public NoteResponseDto update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                  @Valid @RequestBody NoteRequestDto request) {
        return notes.update(userId, id, request);
    }

    // UC9 uses permanent deletion; UC10 will introduce reversible trash.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        notes.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
