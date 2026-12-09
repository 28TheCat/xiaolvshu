package com.xiaohongshu.user.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.base.Preconditions;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.common.utils.ParamUtils;
import com.xiaohongshu.user.UserProfileValidator;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.api.UserSummary;
import com.xiaohongshu.user.enums.ResponseCodeEnum;
import com.xiaohongshu.user.mapper.UserProfileMapper;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.user.rpc.OssRpcService;
import com.xiaohongshu.user.service.UserProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.concurrent.TimeUnit;

@Service
public class UserProfileServiceImpl implements UserProfileService {
    private static final Logger LOG = LoggerFactory.getLogger(UserProfileServiceImpl.class);
    private final Cache<Long, FindUserByIdRspDTO> localUserInfoCache = Caffeine.newBuilder()
            .initialCapacity(10_000)
            .maximumSize(10_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .build();
    private final UserProfileMapper profiles;
    private final OssRpcService images;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final UserInfoCacheWriter cacheWriter;

    public UserProfileServiceImpl(UserProfileMapper profiles, OssRpcService images, StringRedisTemplate redis,
            ObjectMapper objectMapper, UserInfoCacheWriter cacheWriter) {
        this.profiles = profiles;
        this.images = images;
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.cacheWriter = cacheWriter;
    }

    @Override
    public UserProfile current(long userId) {
        UserProfile profile = profiles.findById(userId);
        if (profile == null) {
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        return profile;
    }

    @Override
    public UserProfile find(long viewerId, String userId) {
        ParamUtils.validateUserId(userId);
        current(viewerId);
        UserProfile profile = profiles.findByUserId(userId);
        if (profile == null) {
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        return profile;
    }

    @Override
    public UserSummary findSummary(long viewerId, long userId) {
        ParamUtils.require(userId > 0, "用户 ID 必须大于 0");
        current(viewerId);
        UserSummary summary = profiles.findSummaryById(userId);
        if (summary == null) {
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        return summary;
    }

    @Override
    public FindUserByIdRspDTO findById(long viewerId, long userId) {
        ParamUtils.require(userId > 0, "用户 ID 必须大于 0");
        current(viewerId);
        FindUserByIdRspDTO localCached = localUserInfoCache.getIfPresent(userId);
        if (localCached != null) {
            return localCached;
        }
        String key = RedisKeyConstants.buildUserInfoKey(userId);
        String cached = null;
        try {
            cached = redis.opsForValue().get(key);
        } catch (RuntimeException ex) {
            LOG.warn("读取用户信息缓存失败，将回源查询，userId={}", userId, ex);
        }
        if (cached != null) {
            if (cached.isEmpty()) {
                throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
            }
            try {
                FindUserByIdRspDTO result = objectMapper.readValue(cached, FindUserByIdRspDTO.class);
                localUserInfoCache.put(userId, result);
                return result;
            } catch (JsonProcessingException ex) {
                LOG.warn("用户信息缓存格式无效，将回源查询，userId={}", userId, ex);
                try {
                    redis.delete(key);
                } catch (RuntimeException redisEx) {
                    LOG.warn("删除无效用户信息缓存失败，userId={}", userId, redisEx);
                }
            }
        }

        UserSummary summary = profiles.findSummaryById(userId);
        if (summary == null) {
            cacheWriter.cacheNotFound(userId);
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        FindUserByIdRspDTO result = new FindUserByIdRspDTO(summary.id(), summary.nickname(), summary.avatar());
        try {
            cacheWriter.cacheUserInfo(userId, objectMapper.writeValueAsString(result));
        } catch (JsonProcessingException ex) {
            LOG.warn("用户信息缓存序列化失败，userId={}", userId, ex);
        }
        localUserInfoCache.put(userId, result);
        return result;
    }

    @Transactional
    @Override
    public UserProfile update(long userId, UpdateUserProfile profile) {
        Preconditions.checkArgument(profile != null, "个人资料参数不能为空");
        ParamUtils.require(profile.nickname() != null || profile.avatar() != null
                || profile.backgroundImg() != null || profile.introduction() != null, "至少提供一项要修改的资料");
        UserProfileValidator.validateText(profile.nickname(), profile.introduction());
        UserProfileValidator.validateImageUrl(profile.avatar(), "头像");
        UserProfileValidator.validateImageUrl(profile.backgroundImg(), "背景图");
        profiles.update(userId, profile, null, null);
        localUserInfoCache.invalidate(userId);
        redis.delete(RedisKeyConstants.buildUserInfoKey(userId));
        return current(userId);
    }

    @Override
    public void updateInfo(long userId, UpdateUserInfoReqVO request) {
        Preconditions.checkArgument(request != null, "请求参数不能为空");
        ParamUtils.require(request.nickname() != null || request.introduction() != null
                || request.sex() != null || request.birthday() != null
                || request.avatar() != null || request.backgroundImg() != null, "至少提供一项要修改的资料");
        UserProfileValidator.validateText(request.nickname(), request.introduction());
        validateImageSize(request.avatar(), "头像");
        validateImageSize(request.backgroundImg(), "背景图");
        current(userId);

        String avatar = uploadImage(request.avatar(), ResponseCodeEnum.UPLOAD_AVATAR_FAIL);
        String background = uploadImage(request.backgroundImg(), ResponseCodeEnum.UPLOAD_BACKGROUND_IMG_FAIL);
        var profile = new UpdateUserProfile(request.nickname(), avatar, background, request.introduction());
        if (profiles.update(userId, profile, request.sex(), request.birthday()) == 0) {
            current(userId);
        }
        localUserInfoCache.invalidate(userId);
        redis.delete(RedisKeyConstants.buildUserInfoKey(userId));
    }

    private String uploadImage(MultipartFile file, ResponseCodeEnum failureCode) {
        if (file == null) {
            return null;
        }
        try {
            String url = images.uploadFile(file);
            if (url == null || url.isBlank()) {
                throw new BizException(failureCode);
            }
            LOG.info("图片上传成功，类型={}，url={}",
                    failureCode == ResponseCodeEnum.UPLOAD_AVATAR_FAIL ? "头像" : "背景图", url);
            return url;
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() != HttpStatus.BAD_GATEWAY.value()) {
                throw ex;
            }
            var failure = new BizException(failureCode);
            failure.initCause(ex);
            throw failure;
        }
    }

    private static void validateImageSize(MultipartFile file, String fieldName) {
        if (file == null) {
            return;
        }
        ParamUtils.require(!file.isEmpty(), fieldName + "文件不能为空");
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "图片大小不能超过 10 MB");
        }
    }
}
