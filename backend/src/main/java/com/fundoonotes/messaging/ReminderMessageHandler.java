package com.fundoonotes.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * UC14 demonstration handler. External delivery (email, push, etc.)
 * will be integrated in subsequent notification use cases.
 */
@Service
public class ReminderMessageHandler {
    private static final Logger log = LoggerFactory.getLogger(ReminderMessageHandler.class);

    public void handle(ReminderMessage message) {
        log.info("Received reminder eventId={} userId={} noteId={}",
                message.eventId(), message.userId(), message.noteId());
    }
}
