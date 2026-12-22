package com.fundoonotes.repository;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
class NoteRepositoryTest {

    @Autowired
    private NoteRepository notes;

    @Autowired
    private UserRepository users;

    private User user(String email) {
        User user = new User();
        user.setFirstName("Test");
        user.setEmail(email);
        user.setPassword("encoded-password-for-test");
        return users.saveAndFlush(user);
    }

    private Note note(User owner, String title, boolean archived, boolean trashed) {
        Note note = new Note();
        note.setUser(owner);
        note.setTitle(title);
        note.setDescription("Example content");
        note.setArchived(archived);
        note.setTrashed(trashed);
        return notes.saveAndFlush(note);
    }

    @Test
    void persistsNoteWithOwnerAndTimestamps() {
        User owner = user("owner@example.com");
        Note created = note(owner, "Meeting", false, false);
        assertNotNull(created.getId());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());
        assertFalse(created.isPinned());
        assertEquals(owner.getId(), notes.findById(created.getId()).orElseThrow().getUser().getId());
    }

    @Test
    void isolatesNotesBetweenDifferentUsers() {
        User first = user("first@example.com");
        User second = user("second@example.com");
        Note privateNote = note(first, "Private", false, false);

        assertTrue(notes.findByIdAndUserId(privateNote.getId(), first.getId()).isPresent());
        assertTrue(notes.findByIdAndUserId(privateNote.getId(), second.getId()).isEmpty());
        assertEquals(1, notes.findByUserId(first.getId()).size());
        assertTrue(notes.findByUserId(second.getId()).isEmpty());
    }

    @Test
    void filtersActiveArchivedAndTrashedNotes() {
        User owner = user("status@example.com");
        note(owner, "Active", false, false);
        note(owner, "Archived", true, false);
        note(owner, "Deleted", false, true);

        assertEquals(1, notes.findByUserIdAndArchivedFalseAndTrashedFalse(owner.getId()).size());
        assertEquals(1, notes.findByUserIdAndArchivedTrueAndTrashedFalse(owner.getId()).size());
        assertEquals(1, notes.findByUserIdAndTrashedTrue(owner.getId()).size());
        assertEquals(3, notes.findByUserId(owner.getId()).size());
    }

    @Test
    void searchesTitleCaseInsensitivelyAndExcludesTrash() {
        User owner = user("search@example.com");
        note(owner, "Spring BOOT Notes", false, false);
        note(owner, "Holiday", false, false);
        note(owner, "Spring deleted", false, true);

        var found = notes.findByUserIdAndTitleContainingIgnoreCaseAndTrashedFalse(
                owner.getId(), "spring");
        assertEquals(1, found.size());
        assertEquals("Spring BOOT Notes", found.get(0).getTitle());
    }
}
