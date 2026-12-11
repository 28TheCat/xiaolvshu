package com.xiaohongshu.auth.service.impl;

import com.xiaohongshu.auth.enums.ResponseCodeEnum;
import com.xiaohongshu.common.BizException;
import com.google.common.base.Preconditions;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.auth.model.vo.verificationcode.SendVerificationCodeReqVO;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.auth.sms.AsyncSmsDispatchService;
import com.xiaohongshu.common.constant.RedisKeyConstants;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;

/**
 * 短信验证码服务实现类。
 * <p>
 * 基于 Redis 原子操作与 Lua 脚本实现验证码的发送失败回滚、
 * 限次尝试校验以及一次性消费。
 * </p>
 */
@Service
public class VerificationCodeServiceImpl implements VerificationCodeService {
    /** 验证码有效时间（3 分钟） */
    private static final Duration TTL = Duration.ofMinutes(3);
    private static final SecureRandom CODE_RANDOM = new SecureRandom();
    /** 仅当缓存值仍是本次验证码时删除，避免清理并发请求写入的新验证码 */
    private static final DefaultRedisScript<Long> DELETE_IF_MATCHES = new DefaultRedisScript<>(
        "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);
    /** Redis Lua 脚本：原子校验并消费验证码；校验失败累加错误次数（与验证码同 TTL），达到 5 次则立即作废验证码 */
    private static final DefaultRedisScript<Long> VERIFY = new DefaultRedisScript<>(
        "local code = redis.call('get', KEYS[1]); " +
        "if not code then return 0 end; " +
        "if code == ARGV[1] then redis.call('del', KEYS[1], KEYS[2]); return 1 end; " +
        "local n = redis.call('incr', KEYS[2]); " +
        "if n == 1 then redis.call('expire', KEYS[2], redis.call('ttl', KEYS[1])) end; " +
        "if n >= 5 then redis.call('del', KEYS[1], KEYS[2]) end; return 0", Long.class);
    /** Redis 字符串操作模板 */
    private final StringRedisTemplate redis;
    /** 短信发送客户端 */
    private final AsyncSmsDispatchService smsDispatch;

    /**
     * 构造短信验证码服务实例。
     *
     * @param redis  Redis 字符串操作模板
     * @param smsDispatch 异步短信发送服务
     */
    public VerificationCodeServiceImpl(StringRedisTemplate redis, AsyncSmsDispatchService smsDispatch) {
        this.redis = redis;
        this.smsDispatch = smsDispatch;
    }

    /**
     * 原子核销指定手机号的短信验证码。
     *
     * @param phone 手机号
     * @param code  用户输入的验证码
     * @return {@code true} 表示验证码匹配且已成功消费；{@code false} 表示不存在、已过期、不匹配或已达错误上限
     */
    @Override
    public boolean consume(String phone, String code) {
        Preconditions.checkArgument(phone != null && !phone.isBlank(), "手机号不能为空");
        Preconditions.checkArgument(code != null && !code.isBlank(), "验证码不能为空");
        String key = RedisKeyConstants.buildVerificationCodeKey(phone);
        // 通过 Lua 脚本在单次原子操作内完成比对、成功销毁及失败计次
        return Long.valueOf(1).equals(redis.execute(VERIFY, java.util.List.of(key, key + ":attempts"), code));
    }

    /**
     * 生成并发送 6 位数字短信验证码。
     *
     * @param sendVerificationCodeReqVO 发送验证码请求参数
     * @return 通用成功响应
     */
    @Override
    public Response<?> send(SendVerificationCodeReqVO sendVerificationCodeReqVO) {
        Preconditions.checkArgument(sendVerificationCodeReqVO != null, "请求参数不能为空");
        String phone = sendVerificationCodeReqVO.getPhone();
        Preconditions.checkArgument(phone != null && !phone.isBlank(), "手机号不能为空");
        if (!smsDispatch.isAvailable()) {
            throw new BizException(ResponseCodeEnum.SMS_UNAVAILABLE);
        }
        String key = RedisKeyConstants.buildVerificationCodeKey(phone);
        String code = String.format(Locale.ROOT, "%06d", CODE_RANDOM.nextInt(1_000_000));
        // Replace any earlier code; the controller enforces the resend cooldown.
        redis.opsForValue().set(key, code, TTL);
        try {
            smsDispatch.send(phone, code, key);
        } catch (TaskRejectedException ex) {
            // 线程池过载拒绝任务时清理占位，避免保留一条不会发送的验证码
            try {
                redis.execute(DELETE_IF_MATCHES, java.util.Collections.singletonList(key), code);
            } catch (RuntimeException cleanup) {
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
        return Response.success();
    }
}
