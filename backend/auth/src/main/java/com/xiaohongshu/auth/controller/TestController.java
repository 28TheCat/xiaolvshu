package com.xiaohongshu.auth.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.alibaba.nacos.api.config.annotation.NacosValue;
import com.xiaohongshu.auth.alarm.AlarmInterface;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;


/**
 * 诊断与测试控制器。
 * <p>
 * 提供配置热更新验证、告警通道测试、全局异常捕获及参数校验等调试端点；
 * 涉及系统诊断的能力均受管理员诊断权限约束。
 */
@RestController
@RefreshScope
public class TestController {
    /** 告警发送辅助组件。 */
    private final AlarmInterface alarmHelper;

    /**
     * 构造测试控制器。
     *
     * @param alarmHelper 告警发送辅助组件
     */
    public TestController(AlarmInterface alarmHelper) {
        this.alarmHelper = alarmHelper;
    }

    /** 验证码发送接口的 IP 限流阈值，支持通过配置中心热更新。 */
    @NacosValue(value = "${auth.rate-limit.send.ip-max:${rate-limit.api.limit:30}}", autoRefreshed = true)
    private Integer limit;

    /**
     * 读取当前限流阈值和告警渠道，用于验证配置动态刷新是否生效。
     *
     * @return 包含当前限流阈值和告警渠道的提示文本
     */
    @GetMapping("/test")
    @ApiOperationLog("测试接口")
    public String test() {
        return "当前限流阈值为: " + limit + ", 当前告警类型为: " + alarmHelper.getAlarmType();
    }

    /**
     * 触发测试告警消息发送，需具备管理员诊断权限。
     *
     * @return 告警发送是否成功
     */
    @SaCheckPermission("admin:diagnostics")
    @GetMapping("/alarm")
    @ApiOperationLog("告警测试")
    public Response<Boolean> alarm() {
        return Response.success(alarmHelper.send("这是一条测试告警信息"));
    }

    /**
     * 主动触发算术异常以验证全局异常处理器的兜底拦截能力，需具备管理员诊断权限。
     *
     * @return 正常情况下不会返回，执行期间将抛出除零异常
     */
    @SaCheckPermission("admin:diagnostics")
    @GetMapping("/test2")
    @ApiOperationLog("异常处理测试")
    public Response<Integer> test2() {
        // 故意制造除零异常，用于验证全局异常处理及统一错误响应封装
        int result = 1 / 0;
        return Response.success(result);
    }

    /**
     * 验证请求体 JSR-303 参数校验与全局参数校验异常响应，需具备管理员诊断权限。
     *
     * @param user 待校验的用户测试对象
     * @return 校验通过后原样返回的用户对象
     */
    @SaCheckPermission("admin:diagnostics")
    @PostMapping("/test2")
    @ApiOperationLog("参数校验测试")
    public Response<User> validateUser(@Validated @RequestBody User user) {
        return Response.success(user);
    }

    /**
     * 用于验证参数校验与时间序列化格式的测试请求体对象。
     */
    public static class User {
        @NotBlank(message = "昵称不能为空")
        private String nickName;

        private LocalDateTime createTime;

        public String getNickName() {
            return nickName;
        }

        public void setNickName(String nickName) {
            this.nickName = nickName;
        }

        public LocalDateTime getCreateTime() {
            return createTime;
        }

        public void setCreateTime(LocalDateTime createTime) {
            this.createTime = createTime;
        }
    }
}
