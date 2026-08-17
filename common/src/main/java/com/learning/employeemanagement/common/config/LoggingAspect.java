package com.learning.employeemanagement.common.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    // Double-dot wildcard matches the service package under ANY domain module
    // (department.service, employee.service, ...), which is what lets this
    // single aspect keep working as more domain modules are added.
    @Pointcut("execution(* com.learning.employeemanagement..service..*(..))")
    public void serviceLayer() {}

    @Around("serviceLayer()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        String signature = pjp.getSignature().toShortString();
        long start = System.currentTimeMillis();
        log.info("Entering {}", signature);
        try {
            Object result = pjp.proceed();
            log.info("Exiting {} ({} ms)", signature, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable ex) {
            log.warn("Exception in {} ({} ms): {}", signature, System.currentTimeMillis() - start, ex.getMessage());
            throw ex;
        }
    }
}
