package com.xiaohongshu.common.feign;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.constant.GlobalConstants;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class UserIdFeignAutoConfigurationTest {
    private final RequestInterceptor interceptor = new UserIdFeignAutoConfiguration().userIdFeignRequestInterceptor();

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    @Test
    void replacesAnExistingHeaderWithTheCurrentUserId() {
        var template = new RequestTemplate().header(GlobalConstants.USER_ID_HEADER, "99");
        UserContext.setUserId(42L);

        interceptor.apply(template);

        assertEquals(List.of("42"), List.copyOf(template.headers().get(GlobalConstants.USER_ID_HEADER)));
    }

    @Test
    void removesAnExistingHeaderWhenThereIsNoCurrentUser() {
        var template = new RequestTemplate().header(GlobalConstants.USER_ID_HEADER, "99");

        interceptor.apply(template);

        assertFalse(template.headers().containsKey(GlobalConstants.USER_ID_HEADER));
    }
}
