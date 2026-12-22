package com.fundoonotes.aop;

import com.fundoonotes.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.aop.support.AopUtils;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AopIntegrationTest {
    @Autowired NoteService noteService;
    @Autowired ServiceExecutionAspect aspect;

    @Test
    void serviceBeanIsProxiedForCrossCuttingAdvice() {
        assertTrue(AopUtils.isAopProxy(noteService));
    }

    @Test
    void serviceAspectIsRegistered() {
        assertTrue(aspect != null);
    }
}
