package com.fundoonotes.cache;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RedisDisabledByDefaultTest {
    @Autowired ApplicationContext context;

    @Test
    void noOpCacheUsedByDefaultWithoutRedis() {
        assertEquals(1, context.getBeansOfType(NoteCacheStore.class).size());
        assertTrue(context.getBeansOfType(RedisNoteCacheStore.class).isEmpty());
        assertEquals(1, context.getBeansOfType(NoOpNoteCacheStore.class).size());
    }
}
