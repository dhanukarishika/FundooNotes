package com.fundoonotes.service;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import java.util.List;

public interface NoteService {
    NoteResponseDto create(Long userId, NoteRequestDto request);
    NoteResponseDto getById(Long userId, Long noteId);
    List<NoteResponseDto> getAll(Long userId);
    NoteResponseDto update(Long userId, Long noteId, NoteRequestDto request);
    void delete(Long userId, Long noteId);
}
