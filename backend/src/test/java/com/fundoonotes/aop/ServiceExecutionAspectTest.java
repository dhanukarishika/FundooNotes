package com.fundoonotes.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServiceExecutionAspectTest {
    private ServiceExecutionAspect aspect;
    private ProceedingJoinPoint invocation;
    private Signature signature;

    @BeforeEach
    void setUp() {
        aspect = new ServiceExecutionAspect();
        invocation = mock(ProceedingJoinPoint.class);
        signature = mock(Signature.class);
        when(invocation.getSignature()).thenReturn(signature);
        when(signature.getDeclaringType()).thenReturn((Class) SampleService.class);
        when(signature.getName()).thenReturn("execute");
    }

    @Test
    void returnsOriginalServiceResult() throws Throwable {
        when(invocation.proceed()).thenReturn("done");
        assertEquals("done", aspect.measureServiceMethod(invocation));
        verify(invocation, times(1)).proceed();
    }

    @Test
    void supportsVoidServiceOperations() throws Throwable {
        when(invocation.proceed()).thenReturn(null);
        assertNull(aspect.measureServiceMethod(invocation));
        verify(invocation).proceed();
    }

    @Test
    void propagatesFailuresWithoutSuppressingThem() throws Throwable {
        IllegalStateException failure = new IllegalStateException("test-only");
        when(invocation.proceed()).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> aspect.measureServiceMethod(invocation)));
    }

    @Test
    void doesNotCallServiceMoreThanOnce() throws Throwable {
        when(invocation.proceed()).thenReturn(42);
        assertEquals(42, aspect.measureServiceMethod(invocation));
        verify(invocation, times(1)).proceed();
    }

    private static final class SampleService { }
}
