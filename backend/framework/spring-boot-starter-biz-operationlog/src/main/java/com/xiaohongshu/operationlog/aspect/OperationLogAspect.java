package com.xiaohongshu.operationlog.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

/**
 * 通用操作日志切面基类，负责拦截 {@link OperationLog} 注解方法并统一输出执行耗时、结果或异常日志。
 */
public class OperationLogAspect {
    /** 操作日志切面统一日志记录器 */
    private static final Logger LOGGER = LoggerFactory.getLogger(OperationLogAspect.class);
    private final ObjectMapper objectMapper;

    public OperationLogAspect(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 环绕拦截带有 {@link OperationLog} 注解的方法并记录默认格式的操作日志。
     *
     * @param joinPoint    切入点对象
     * @param operationLog 方法上的操作日志注解实例
     * @return 目标方法的执行结果
     * @throws Throwable 目标方法执行过程中抛出的原始异常
     */
    @Around(value = "@annotation(operationLog)", argNames = "joinPoint,operationLog")
    public Object log(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        return record(joinPoint, operationLog.value());
    }

    /**
     * 执行目标方法并记录操作日志（默认输出返回值）。
     *
     * @param joinPoint 切入点对象
     * @param operation 操作描述名称
     * @return 目标方法的执行结果
     * @throws Throwable 目标方法执行过程中抛出的原始异常
     */
    protected Object record(ProceedingJoinPoint joinPoint, String operation) throws Throwable {
        return record(joinPoint, operation, true);
    }

    /**
     * 执行目标方法，统计耗时并在异常或正常返回时按需记录操作日志。
     *
     * @param joinPoint 切入点对象
     * @param operation 操作描述名称
     * @param logResult 是否在日志中输出序列化后的返回值
     * @return 目标方法的执行结果
     * @throws Throwable 目标方法执行过程中抛出的原始异常
     */
    protected Object record(ProceedingJoinPoint joinPoint, String operation, boolean logResult) throws Throwable {
        // 使用纳秒计时以精确统计方法调用耗时
        long start = System.nanoTime();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable error) {
            // 方法抛出异常时记录 WARN 日志并原样抛出，避免掩盖真实业务异常
            LOGGER.warn("operation={} method={} durationMs={} exception={}",
                    operation, joinPoint.getSignature().toShortString(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start),
                    error.getClass().getSimpleName());
            throw error;
        }

        // 仅在 INFO 级别启用时才进行返回值序列化，避免无日志输出时的额外性能开销
        if (LOGGER.isInfoEnabled()) {
            String output;
            try {
                output = logResult ? objectMapper.writeValueAsString(result) : "<omitted>";
            } catch (Exception error) {
                // 序列化失败（例如对象存在循环引用）时降级记录异常类名，保障主流程不受日志影响
                output = "<serialization failed: " + error.getClass().getSimpleName() + ">";
            }
            LOGGER.info("operation={} method={} durationMs={} result={}",
                    operation, joinPoint.getSignature().toShortString(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), output);
        }
        return result;
    }
}
