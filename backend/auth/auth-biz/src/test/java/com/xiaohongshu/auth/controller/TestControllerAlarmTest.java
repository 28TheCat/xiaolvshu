package com.xiaohongshu.auth.controller;

import com.xiaohongshu.auth.alarm.AlarmInterface;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * {@link TestController} 告警接口单元测试。
 * <p>
 * 通过独立构建的 {@code MockMvc} 隔离外部依赖，验证 {@code /alarm} 接口是否正确委托给配置的 {@link AlarmInterface} 实现。
 * </p>
 */
class TestControllerAlarmTest {
    @Test
    void testEndpointShowsCurrentLimitAndAlarmType() throws Exception {
        AlarmInterface helper = mock(AlarmInterface.class);
        when(helper.getAlarmType()).thenReturn("sms");
        TestController controller = new TestController(helper);
        ReflectionTestUtils.setField(controller, "limit", 25);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();

        mvc.perform(get("/test"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("25")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("sms")));
    }

    /**
     * 测试访问 {@code GET /alarm} 端点时，控制器是否调用注入的告警助手并返回发送结果。
     * <p>
     * 预期结果：HTTP 200，响应体 {@code $.data} 为 {@code true}，且 {@link AlarmInterface#send(String)} 被调用一次。
     * </p>
     *
     * @throws Exception MockMvc 请求执行异常
     */
    @Test
    void alarmEndpointInvokesConfiguredHelperAndReturnsResult() throws Exception {
        // 构造 Mock 告警助手并预设固定测试消息的返回值
        AlarmInterface helper = mock(AlarmInterface.class);
        when(helper.send("这是一条测试告警信息")).thenReturn(true);
        var mvc = MockMvcBuilders.standaloneSetup(new TestController(helper)).build();

        // 发起请求并校验 JSON 结果字段
        mvc.perform(get("/alarm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
        // 确认控制器确实触发了告警发送调用
        verify(helper).send("这是一条测试告警信息");
    }
}
