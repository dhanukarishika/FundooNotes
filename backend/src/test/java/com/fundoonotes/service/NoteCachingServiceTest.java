package com.fundoonotes.service;

import com.fundoonotes.cache.NoteCacheStore;
import com.fundoonotes.dto.request.NoteRequestDto;
import com.fundoonotes.dto.response.NoteResponseDto;
import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.exception.ResourceNotFoundException;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.service.impl.NoteServiceImpl;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NoteCachingServiceTest {
    private NoteRepository notes;
    private UserRepository users;
    private NoteCacheStore cache;
    private NoteServiceImpl service;
    private Note note;

    @BeforeEach
    void init() {
        notes = mock(NoteRepository.class);
        users = mock(UserRepository.class);
        cache = mock(NoteCacheStore.class);
        service = new NoteServiceImpl(notes, users, cache);
        note = new Note();
        note.setId(7L);
        note.setTitle("Original");
        User owner = new User();
        owner.setId(3L);
        note.setUser(owner);
    }

    private NoteResponseDto response() {
        return new NoteResponseDto(7L, "Cached", "Text", false, false, false, null, null);
    }

    @Test
    void cacheHitDoesNotQueryDatabase() {
        when(cache.get(3L, 7L)).thenReturn(Optional.of(response()));
        assertEquals("Cached", service.getById(3L, 7L).title());
        verifyNoInteractions(notes);
        verify(cache, never()).put(anyLong(), any());
    }

    @Test
    void cacheMissQueriesDatabaseAndPopulatesCache() {
        when(cache.get(3L, 7L)).thenReturn(Optional.empty());
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        NoteResponseDto result = service.getById(3L, 7L);
        assertEquals("Original", result.title());
        verify(notes).findByIdAndUserId(7L, 3L);
        verify(cache).put(3L, result);
    }

    @Test
    void cacheCannotRevealOtherUsersNote() {
        when(cache.get(9L, 7L)).thenReturn(Optional.empty());
        when(notes.findByIdAndUserId(7L, 9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getById(9L, 7L));
        verify(cache, never()).put(anyLong(), any());
    }

    @Test
    void updatesInvalidateCachedNote() {
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        when(notes.saveAndFlush(note)).thenReturn(note);
        service.update(3L, 7L, new NoteRequestDto("Changed", "body"));
        assertEquals("Changed", note.getTitle());
        verify(cache).evict(3L, 7L);
    }

    @Test
    void archiveAndPinInvalidateCachedNote() {
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        when(notes.saveAndFlush(note)).thenReturn(note);
        service.pin(3L, 7L, true);
        service.archive(3L, 7L, true);
        assertTrue(note.isArchived());
        assertFalse(note.isPinned());
        verify(cache, times(2)).evict(3L, 7L);
    }

    @Test
    void trashAndRestoreInvalidateCachedNote() {
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        when(notes.saveAndFlush(note)).thenReturn(note);
        service.trash(3L, 7L);
        service.restore(3L, 7L);
        assertFalse(note.isTrashed());
        verify(cache, times(2)).evict(3L, 7L);
    }

    @Test
    void reminderChangesInvalidateCachedNote() {
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        when(notes.saveAndFlush(note)).thenReturn(note);
        service.setReminder(3L, 7L, Instant.now().plusSeconds(3600));
        service.clearReminder(3L, 7L);
        verify(cache, times(2)).evict(3L, 7L);
    }

    @Test
    void softAndPermanentDeleteInvalidateCachedNote() {
        when(notes.findByIdAndUserId(7L, 3L)).thenReturn(Optional.of(note));
        when(notes.saveAndFlush(note)).thenReturn(note);
        service.delete(3L, 7L);
        service.deletePermanently(3L, 7L);
        verify(notes).delete(note);
        verify(cache, times(2)).evict(3L, 7L);
    }
}
