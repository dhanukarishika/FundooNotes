package com.fundoonotes.service;

import com.fundoonotes.dto.request.LabelRequestDto;
import com.fundoonotes.dto.response.LabelResponseDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import java.util.List;

public interface LabelService {
    LabelResponseDto create(Long userId, LabelRequestDto request);
    List<LabelResponseDto> list(Long userId);
    LabelResponseDto rename(Long userId, Long labelId, LabelRequestDto request);
    void delete(Long userId, Long labelId);
    NoteResponseDto addToNote(Long userId, Long noteId, Long labelId);
    NoteResponseDto removeFromNote(Long userId, Long noteId, Long labelId);
    List<NoteResponseDto> notesForLabel(Long userId, Long labelId);
}
