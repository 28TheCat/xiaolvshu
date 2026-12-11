package com.xiaohongshu.auth;

import com.xiaohongshu.operationlog.aspect.OperationLogAspect;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口操作日志切面、全局异常处理与请求参数校验集成测试。
 * <p>
 * 基于完整 Spring Boot 测试上下文验证 {@link OperationLogAspect} 对控制器的日志采集能力，
 * 以及 Sa-Token 鉴权会话下的参数校验、日期序列化与异常兜底响应。
 * </p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ApiOperationLogTest {
    /** 模拟 HTTP 请求入口。 */
    @Autowired
    private MockMvc mvc;
    /** Mock 权限查询接口，为测试账号授予诊断接口访问权限。 */
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.xiaohongshu.auth.config.DatabaseStpInterface permissions;
    /** Mock 会话版本守卫，避免测试期间因数据库/缓存无会话版本记录而被拦截。 */
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.xiaohongshu.common.SessionVersionGuard sessionVersions;
    /** 当前测试用例使用的 Sa-Token 登录凭证。 */
    private String token;

    /**
     * 每个测试方法执行前准备已登录的 Sa-Token 会话并放行所需权限。
     */
    @org.junit.jupiter.api.BeforeEach
    void login() {
        // 授予管理员诊断权限，确保受保护的测试端点可正常访问
        org.mockito.Mockito.when(permissions.getPermissionList(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(java.util.List.of("admin:diagnostics"));
        org.mockito.Mockito.when(sessionVersions.isCurrent(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        // 创建独立测试会话并记录 token，供请求头携带
        token = cn.dev33.satoken.stp.StpUtil.createLoginSession(1L);
    }
    /**
     * 每个测试方法执行后注销对应 Sa-Token 会话，防止污染后续用例。
     */
    @org.junit.jupiter.api.AfterEach
    void logout() { cn.dev33.satoken.stp.StpUtil.logoutByTokenValue(token); }


    /** 操作日志 AOP 切面组件，用于确认切面已正常装配进容器。 */
    @Autowired
    private OperationLogAspect aspect;

    /**
     * 测试正常请求 {@code GET /test} 时操作日志切面是否成功输出操作描述、方法签名与响应内容。
     * <p>
     * 预期结果：HTTP 200 且返回限流阈值和告警类型，控制台日志包含操作名称与返回值。
     * </p>
     *
     * @param output Spring Boot 捕获的标准输出内容
     * @throws Exception MockMvc 请求执行异常
     */
    @Test
    void testEndpointEmitsOperationLog(CapturedOutput output) throws Exception {
        // 确认日志切面 Bean 已被 Spring 容器正确加载
        assertThat(aspect).isNotNull();
        mvc.perform(get("/test").header("satoken", token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("当前限流阈值为: 30, 当前告警类型为: mail"));
        // 断言控制台日志已记录操作描述、目标方法与响应结果
        assertThat(output.getOut()).contains("operation=测试接口", "TestController.test()", "当前限流阈值为: 30, 当前告警类型为: mail");
    }

    /**
     * 测试接口抛出未捕获运行时异常（{@link ArithmeticException}）时的全局兜底处理与日志输出。
     * <p>
     * 预期结果：HTTP 500，统一响应 {@code COMMON_500} 且隐藏内部异常细节，同时日志记录异常类型。
     * </p>
     *
     * @param output Spring Boot 捕获的标准输出内容
     * @throws Exception MockMvc 请求执行异常
     */
    @Test
    void testEndpointHandlesArithmeticException(CapturedOutput output) throws Exception {
        mvc.perform(get("/test2").header("satoken", token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("COMMON_500"))
                .andExpect(jsonPath("$.message").value("系统异常，请稍后重试"));
        // 验证异常栈/类型信息已记录至服务端日志，便于排查问题
        assertThat(output.getOut()).contains("TestController.test2()", "ArithmeticException");
    }
    /**
     * 测试 {@code POST /test2} 对请求体字段的 Bean Validation 校验及正常参数回显。
     * <p>
     * 预期结果：昵称为空时返回 HTTP 400（{@code COMMON_400}）；合法请求体返回 HTTP 200 并回显昵称。
     * </p>
     *
     * @throws Exception MockMvc 请求执行异常
     */
    @Test
    void testUserValidation() throws Exception {
        // 空昵称应触发参数校验异常并返回 400 错误码
        mvc.perform(post("/test2").header("satoken", token).contentType(MediaType.APPLICATION_JSON).content("{\"nickName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("COMMON_400"))
                .andExpect(jsonPath("$.message").value("昵称不能为空"));
        // 合法昵称应正常通过校验并返回封装结果
        mvc.perform(post("/test2").header("satoken", token).contentType(MediaType.APPLICATION_JSON).content("{\"nickName\":\"测试用户\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickName").value("测试用户"));
    }
    /**
     * 测试 {@link java.time.LocalDateTime} 字段的 JSON 反序列化与序列化格式是否保持一致。
     * <p>
     * 预期结果：传入 {@code yyyy-MM-dd HH:mm:ss} 格式时间字符串后，响应体中保持原格式返回。
     * </p>
     *
     * @throws Exception MockMvc 请求执行异常
     */
    @Test
    void testLocalDateTimeJsonRoundTrip() throws Exception {
        mvc.perform(post("/test2").header("satoken", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickName\":\"user\",\"createTime\":\"2026-11-28 12:30:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createTime").value("2026-11-28 12:30:00"));
    }
}
