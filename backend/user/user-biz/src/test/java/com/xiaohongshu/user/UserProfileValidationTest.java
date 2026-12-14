package com.xiaohongshu.user;

import com.xiaohongshu.user.exception.GlobalExceptionHandler;
import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.controller.UserProfileController;
import com.xiaohongshu.user.controller.UserController;
import com.xiaohongshu.user.mapper.UserProfileMapper;
import com.xiaohongshu.user.rpc.OssRpcService;
import java.util.Map;
import java.util.stream.Stream;

import com.xiaohongshu.user.service.impl.UserProfileServiceImpl;
import com.xiaohongshu.user.service.impl.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserProfileValidationTest {
    private static final long USER_ID = 123;
    private static final String NICKNAME_LENGTH_MESSAGE = "昵称长度必须为2-24个字符";
    private static final String NICKNAME_FORMAT_MESSAGE = "昵称只能包含字母（含中文）、数字、下划线和连字符";

    private final ObjectMapper json = new ObjectMapper();
    private final UserProfileMapper mapper = mock(UserProfileMapper.class);
    private final OssRpcService storage = mock(OssRpcService.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private MockedStatic<StpUtil> login;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        login = mockStatic(StpUtil.class);
        login.when(StpUtil::getLoginIdAsLong).thenReturn(USER_ID);
        UserContext.setUserId(USER_ID);
        when(mapper.findById(USER_ID)).thenReturn(new UserProfile("10000", "用户", null, null, null));
        var profiles = new UserProfileServiceImpl(mapper, storage, redis, json,
                new com.xiaohongshu.user.service.impl.UserInfoCacheWriter(redis));
        var multipartController = new UserController();
        ReflectionTestUtils.setField(multipartController, "userService", new UserServiceImpl(profiles));
        mvc = MockMvcBuilders.standaloneSetup(
                        new UserProfileController(profiles), multipartController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void releaseLoginMock() {
        login.close();
        UserContext.clear();
    }

    static Stream<Arguments> invalidNicknames() {
        return Stream.of(
                Arguments.of("   ", NICKNAME_LENGTH_MESSAGE),
                Arguments.of("小", NICKNAME_LENGTH_MESSAGE),
                Arguments.of("昵称".repeat(12) + "猫", NICKNAME_LENGTH_MESSAGE),
                Arguments.of("小@红", NICKNAME_FORMAT_MESSAGE),
                Arguments.of("小《红", NICKNAME_FORMAT_MESSAGE),
                Arguments.of("小/红", NICKNAME_FORMAT_MESSAGE),
                Arguments.of("小／红", NICKNAME_FORMAT_MESSAGE));
    }

    @ParameterizedTest
    @MethodSource("invalidNicknames")
    void rejectsInvalidNicknameBeforeWritingOrUploading(String nickname, String message) throws Exception {
        expectInvalidProfile(jsonPatch(Map.of("nickname", nickname)), message);
        expectInvalidProfile(multipart("/user/update")
                .file(new MockMultipartFile("avatar", "avatar.png", "image/png", new byte[]{1}))
                .param("nickname", nickname), message);
        verify(mapper, never()).update(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(storage);
    }

    @Test
    void rejectsEmptyUploadUrlsWithoutUpdatingTheProfile() throws Exception {
        when(mapper.findById(USER_ID)).thenReturn(new UserProfile("10000", "用户", null, null, null));
        mvc.perform(multipart("/user/update")
                        .file(new MockMultipartFile("avatar", "avatar.png", "image/png", new byte[]{1})))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("USER-20005"));
        mvc.perform(multipart("/user/update")
                        .file(new MockMultipartFile("backgroundImg", "background.png", "image/png", new byte[]{1})))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("USER-20006"));
        org.mockito.Mockito.verify(mapper, org.mockito.Mockito.never())
                .update(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void acceptsNicknameAtBothLengthBoundaries() throws Exception {
        String longNickname = "𠀀".repeat(20) + "猫A_1";
        var savedProfile = new UserProfile("10000", "小猫", null, null, null);
        when(mapper.findById(USER_ID)).thenReturn(savedProfile);
        mvc.perform(jsonPatch(Map.of("nickname", " 小猫 "))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("小猫"));
        mvc.perform(multipart("/user/update").param("nickname", longNickname)).andExpect(status().isOk());

        verify(mapper).update(USER_ID, new UpdateUserProfile("小猫", null, null, null), null, null);
        verify(mapper).update(USER_ID, new UpdateUserProfile(longNickname, null, null, null), null, null);
    }

    @Test
    void acceptsClearingIntroductionWithoutChangingNickname() throws Exception {
        when(mapper.findById(USER_ID)).thenReturn(new UserProfile("10000", "旧@昵称", null, null, null));
        mvc.perform(jsonPatch(Map.of("introduction", ""))).andExpect(status().isOk());
        verify(mapper).update(USER_ID, new UpdateUserProfile(null, null, null, ""), null, null);
    }

    @Test
    void rejectsEmptyUpdatesAndInvalidProfileFields() throws Exception {
        expectBadRequest(jsonPatch(Map.of()), "至少提供一项要修改的资料");
        expectBadRequest(multipart("/user/update"), "至少提供一项要修改的资料");
        expectInvalidProfile(jsonPatch(Map.of("background_img", "//example.com/background.png")), "背景图地址格式不正确");
        expectInvalidProfile(jsonPatch(Map.of("avatar", "/api/media/" + "a".repeat(120))), "头像地址不能超过120个字符");
        String longIntroduction = "简".repeat(101);
        expectInvalidProfile(jsonPatch(Map.of("introduction", longIntroduction)), "个人简介不能超过100个字符");
        expectInvalidProfile(multipart("/user/update").param("introduction", longIntroduction), "个人简介不能超过100个字符");
        expectBadRequest(get("/user/profile/   "), "用户ID不能为空");
        verify(mapper, never()).update(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(storage);
    }

    private MockHttpServletRequestBuilder jsonPatch(Map<String, String> fields) throws Exception {
        return patch("/user/profile").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(fields));
    }

    private void expectBadRequest(MockHttpServletRequestBuilder request, String message) throws Exception {
        mvc.perform(request).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("COMMON_400"))
                .andExpect(jsonPath("$.message").value(message));
    }

    private void expectInvalidProfile(MockHttpServletRequestBuilder request, String message) throws Exception {
        mvc.perform(request).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("USER-20007"))
                .andExpect(jsonPath("$.message").value(message));
    }
}
