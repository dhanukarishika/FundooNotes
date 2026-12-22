package com.fundoonotes.service;

import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import java.util.List;
import com.fundoonotes.dto.response.NoteReminderResponseDto;
import java.time.Instant;

public interface NoteService {
    NoteResponseDto create(Long userId, NoteRequestDto request);
    NoteResponseDto getById(Long userId, Long noteId);
    List<NoteResponseDto> getAll(Long userId);
    NoteResponseDto update(Long userId, Long noteId, NoteRequestDto request);
    List<NoteResponseDto> search(Long userId, String query);
    NoteReminderResponseDto setReminder(Long userId, Long noteId, Instant reminderAt);
    void clearReminder(Long userId, Long noteId);
    List<NoteReminderResponseDto> upcomingReminders(Long userId);
    void delete(Long userId, Long noteId);
    void deletePermanently(Long userId, Long noteId);
    NoteResponseDto pin(Long userId, Long noteId, boolean pinned);
    NoteResponseDto archive(Long userId, Long noteId, boolean archived);
    NoteResponseDto trash(Long userId, Long noteId);
    NoteResponseDto restore(Long userId, Long noteId);
    List<NoteResponseDto> getArchived(Long userId);
    List<NoteResponseDto> getTrash(Long userId);
}
