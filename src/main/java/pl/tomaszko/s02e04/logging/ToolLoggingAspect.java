package pl.tomaszko.s02e04.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class ToolLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger("pl.tomaszko.s02e04.tool");

    @Around("@annotation(org.springframework.ai.tool.annotation.Tool)")
    public Object logToolExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String toolName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        log.info("Tool call: {} params={}", toolName, Arrays.toString(args));
        Object result = joinPoint.proceed();
        log.info("Tool result: {} body={}", toolName, result);
        return result;
    }
}
