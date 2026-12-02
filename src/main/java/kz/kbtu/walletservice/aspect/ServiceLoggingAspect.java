package kz.kbtu.walletservice.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class ServiceLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceLoggingAspect.class);

    @Around("execution(* kz.kbtu.walletservice.app.*.*(..))")
    public Object logExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().toShortString();
        String args = Arrays.toString(joinPoint.getArgs());

        long start = System.nanoTime();

        try {
            Object result = joinPoint.proceed();

            long tookMs = (System.nanoTime() - start) / 1_000_000;

            log.info("{} args={} took {} ms", method, args, tookMs);

            return result;
        } catch (Throwable ex) {
            long tookMs = (System.nanoTime() - start) / 1_000_000;

            log.warn("{} args={} failed after {} ms: {}", method, args, tookMs, ex.getMessage());

            throw ex;
        }
    }
}
