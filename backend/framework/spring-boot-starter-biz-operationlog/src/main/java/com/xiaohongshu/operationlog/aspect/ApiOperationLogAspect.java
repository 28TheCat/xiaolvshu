package com.xiaohongshu.operationlog.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * API 操作日志切面，基于 {@link ApiOperationLog} 注解拦截目标方法并委托父类记录操作日志。
 */
@Aspect
public class ApiOperationLogAspect extends OperationLogAspect {
    public ApiOperationLogAspect(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    /**
     * 环绕增强拦截带有 {@link ApiOperationLog} 注解的方法，按注解配置记录耗时与返回值。
     *
     * @param joinPoint    切入点对象
     * @param operationLog 方法上的 API 操作日志注解实例
     * @return 目标方法的正常返回值
     * @throws Throwable 目标方法执行过程中抛出的原始异常
     */
    @Around(value = "@annotation(operationLog)", argNames = "joinPoint,operationLog")
    public Object logApi(ProceedingJoinPoint joinPoint, ApiOperationLog operationLog) throws Throwable {
        return record(joinPoint, operationLog.value(), operationLog.logResult());
    }
}
