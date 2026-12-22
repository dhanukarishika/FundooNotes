package com.fundoonotes.controller;

import com.fundoonotes.dto.request.LabelRequestDto;
import com.fundoonotes.dto.response.LabelResponseDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.service.LabelService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/labels")
public class LabelController {
    private final LabelService service;
    public LabelController(LabelService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<LabelResponseDto> create(@AuthenticationPrincipal Long userId,
            @Valid @RequestBody LabelRequestDto request) {
        LabelResponseDto result = service.create(userId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(result.id()).toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping
    public List<LabelResponseDto> all(@AuthenticationPrincipal Long userId) {
        return service.list(userId);
    }

    @PutMapping("/{labelId}")
    public LabelResponseDto rename(@AuthenticationPrincipal Long userId,
            @PathVariable Long labelId, @Valid @RequestBody LabelRequestDto request) {
        return service.rename(userId, labelId, request);
    }

    @DeleteMapping("/{labelId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId,
            @PathVariable Long labelId) {
        service.delete(userId, labelId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{labelId}/notes/{noteId}")
    public NoteResponseDto attach(@AuthenticationPrincipal Long userId,
            @PathVariable Long labelId, @PathVariable Long noteId) {
        return service.addToNote(userId, noteId, labelId);
    }

    @DeleteMapping("/{labelId}/notes/{noteId}")
    public NoteResponseDto detach(@AuthenticationPrincipal Long userId,
            @PathVariable Long labelId, @PathVariable Long noteId) {
        return service.removeFromNote(userId, noteId, labelId);
    }

    @GetMapping("/{labelId}/notes")
    public List<NoteResponseDto> notes(@AuthenticationPrincipal Long userId,
            @PathVariable Long labelId) {
        return service.notesForLabel(userId, labelId);
    }
}
