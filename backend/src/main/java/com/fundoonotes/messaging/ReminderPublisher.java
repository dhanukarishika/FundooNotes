package com.fundoonotes.messaging;

public interface ReminderPublisher {
    void publish(ReminderMessage message);
}
