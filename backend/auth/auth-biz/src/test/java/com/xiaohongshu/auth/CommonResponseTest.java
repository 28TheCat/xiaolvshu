package com.xiaohongshu.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommonResponseTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void commonResponsesCanBeSerializedInAuth() throws Exception {
        Response<String> success = Response.success("认证成功");
        JsonNode successJson = objectMapper.readTree(objectMapper.writeValueAsString(success));
        assertTrue(successJson.path("success").asBoolean());
        assertEquals("认证成功", successJson.path("data").asText());

        Response<Void> failure = Response.fail("AUTH_001", "认证失败");
        JsonNode failureJson = objectMapper.readTree(objectMapper.writeValueAsString(failure));
        assertFalse(failureJson.path("success").asBoolean());
        assertEquals("AUTH_001", failureJson.path("errorCode").asText());
        assertEquals("认证失败", failureJson.path("message").asText());
    }
}
