package com.fundoonotes.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Observes service operations without logging method arguments, note contents,
 * passwords, JWTs, or other confidential data.
 */
@Aspect
@Component
public class ServiceExecutionAspect {
    private static final Logger log = LoggerFactory.getLogger(ServiceExecutionAspect.class);

    @Around("execution(public * com.fundoonotes.service.impl.*.*(..))")
    public Object measureServiceMethod(ProceedingJoinPoint invocation) throws Throwable {
        long started = System.nanoTime();
        String operation = invocation.getSignature().getDeclaringType().getSimpleName()
                + "." + invocation.getSignature().getName();
        try {
            Object result = invocation.proceed();
            log.debug("Service operation={} result=success durationMs={}",
                    operation, (System.nanoTime() - started) / 1_000_000);
            return result;
        } catch (Throwable failure) {
            // Never log exception messages here: they may contain private data.
            log.warn("Service operation={} result=failure exceptionType={} durationMs={}",
                    operation, failure.getClass().getSimpleName(),
                    (System.nanoTime() - started) / 1_000_000);
            throw failure;
        }
    }
}
