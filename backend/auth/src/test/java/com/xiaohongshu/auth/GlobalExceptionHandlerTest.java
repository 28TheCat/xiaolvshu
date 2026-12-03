package com.xiaohongshu.auth;

import com.google.common.base.Preconditions;
import com.xiaohongshu.auth.exception.GlobalExceptionHandler;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTest.TestController.class})
class GlobalExceptionHandlerTest {
    @Autowired MockMvc mvc;
    @MockitoBean com.xiaohongshu.auth.config.SaTokenWebConfig securityConfig;
    @MockitoBean SessionVersionGuard sessionVersionGuard;

    record Input(@NotBlank String name, @NotNull Integer age) {}

    @RestController
    static class TestController {
        @PostMapping("/test-validation")
        Response<String> validate(@Valid @RequestBody Input input) { return Response.success(input.name()); }

        @GetMapping("/test-error/{kind}")
        Response<Void> error(@PathVariable String kind) {
            switch (kind) {
                case "auth" -> throw new BizException(CommonErrorCode.UNAUTHORIZED);
                case "forbidden" -> throw new BizException(CommonErrorCode.FORBIDDEN);
                case "business" -> throw new BizException(CommonErrorCode.BUSINESS_ERROR);
                case "precondition" -> {
                    Preconditions.checkArgument(false, "参数校验失败");
                    return Response.success();
                }
                default -> throw new IllegalStateException("internal secret");
            }
        }
    }

    @Test
    void validatesRequestBodyAndKeepsSuccessfulResponse() throws Exception {
        mvc.perform(post("/test-validation").contentType("application/json").content("{\"name\":\"\",\"age\":null}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("COMMON_400"));
        mvc.perform(post("/test-validation").contentType("application/json").content("{\"name\":\"test\",\"age\":18}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data").value("test"));
        mvc.perform(post("/test-validation").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("COMMON_400"));
    }

    @Test
    void mapsBusinessAndUnexpectedErrors() throws Exception {
        mvc.perform(get("/test-error/auth")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("COMMON_401"));
        mvc.perform(get("/test-error/forbidden")).andExpect(status().isForbidden()).andExpect(jsonPath("$.errorCode").value("COMMON_403"));
        mvc.perform(get("/test-error/business")).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errorCode").value("COMMON_422"));
        mvc.perform(get("/test-error/precondition")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("COMMON_400"))
                .andExpect(jsonPath("$.message").value("参数校验失败"));
        mvc.perform(get("/test-error/unexpected")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("COMMON_500"))
                .andExpect(jsonPath("$.message").value("系统异常，请稍后重试"));
        mvc.perform(get("/test-validation")).andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.errorCode").value("COMMON_405"));
        mvc.perform(get("/missing-resource")).andExpect(status().isNotFound()).andExpect(jsonPath("$.errorCode").value("COMMON_404"));
    }
}
