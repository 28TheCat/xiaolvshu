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
import com.xiaohongshu.user.service.UserProfileValidator;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.api.UserSummary;
import com.xiaohongshu.user.enums.ResponseCodeEnum;
import com.xiaohongshu.user.mapper.UserProfileMapper;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserProfileRspDTO;
import com.xiaohongshu.user.rpc.OssRpcService;
import com.xiaohongshu.user.service.UserProfileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class UserProfileServiceImpl implements UserProfileService {
    private static final Logger LOG = LoggerFactory.getLogger(UserProfileServiceImpl.class);
    private final Cache<Long, FindUserByIdRspDTO> localUserInfoCache = Caffeine.newBuilder()
            .initialCapacity(10_000)
            .maximumSize(10_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .build();
    private final Cache<String, UserProfile> localPublicProfileCache = Caffeine.newBuilder()
            .initialCapacity(10_000)
            .maximumSize(10_000)
            .expireAfterWrite(5, TimeUnit.MINUTES)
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
        UserProfile localCached = localPublicProfileCache.getIfPresent(userId);
        if (localCached != null) {
            return localCached;
        }
        String key = RedisKeyConstants.buildUserProfileKey(userId);
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                if (cached.isEmpty()) {
                    throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
                }
                try {
                    UserProfile result = objectMapper.readValue(cached, UserProfile.class);
                    localPublicProfileCache.put(userId, result);
                    return result;
                } catch (JsonProcessingException ex) {
                    LOG.warn("用户主页资料缓存格式无效，将回源查询，xiaohongshuId={}", userId, ex);
                    redis.delete(key);
                }
            }
        } catch (BizException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            LOG.warn("读取用户主页资料缓存失败，将回源查询，xiaohongshuId={}", userId, ex);
        }
        UserProfile profile = profiles.findByUserId(userId);
        if (profile == null) {
            cacheWriter.cacheMissingPublicProfile(userId);
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        try {
            cacheWriter.cachePublicProfile(userId, objectMapper.writeValueAsString(profile));
        } catch (JsonProcessingException ex) {
            LOG.warn("用户主页资料缓存序列化失败，xiaohongshuId={}", userId, ex);
        }
        localPublicProfileCache.put(userId, profile);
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
        FindUserByIdRspDTO result = new FindUserByIdRspDTO(summary.id(), summary.nickname(), summary.avatar(), summary.introduction());
        try {
            cacheWriter.cacheUserInfo(userId, objectMapper.writeValueAsString(result));
        } catch (JsonProcessingException ex) {
            LOG.warn("用户信息缓存序列化失败，userId={}", userId, ex);
        }
        localUserInfoCache.put(userId, result);
        return result;
    }

    @Override
    public FindUserProfileRspDTO findPublicProfile(long viewerId, long userId) {
        ParamUtils.require(userId > 0, "用户 ID 必须大于 0");
        current(viewerId);
        FindUserProfileRspDTO profile = profiles.findPublicProfileById(userId);
        if (profile == null) {
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        return profile;
    }

    @Override
    public List<FindUserByIdRspDTO> findByIds(long viewerId, List<Long> userIds) {
        ParamUtils.require(userIds != null && !userIds.isEmpty(), "用户 ID 列表不能为空");
        ParamUtils.require(userIds.size() <= 100, "单次最多查询 100 个用户");
        current(viewerId);

        Set<Long> ids = new LinkedHashSet<>(userIds);
        for (Long id : ids) {
            ParamUtils.require(id != null && id > 0, "用户 ID 必须大于 0");
        }

        Map<Long, FindUserByIdRspDTO> found = new LinkedHashMap<>();
        List<Long> redisCandidates = new ArrayList<>();
        for (Long id : ids) {
            FindUserByIdRspDTO localCached = localUserInfoCache.getIfPresent(id);
            if (localCached != null) {
                found.put(id, localCached);
            } else {
                redisCandidates.add(id);
            }
        }

        List<String> cacheKeys = redisCandidates.stream()
                .map(RedisKeyConstants::buildUserInfoKey)
                .toList();
        List<Object> cachedValues = List.of();
        if (!cacheKeys.isEmpty()) {
            try {
                cachedValues = redis.executePipelined((RedisCallback<Object>) connection -> {
                    for (String key : cacheKeys) {
                        connection.get(redis.getStringSerializer().serialize(key));
                    }
                    return null;
                });
            } catch (RuntimeException ex) {
                LOG.warn("批量读取用户信息缓存失败，将回源查询，count={}", cacheKeys.size(), ex);
            }
        }

        List<Long> databaseMisses = new ArrayList<>();
        Map<String, String> cacheBackfill = new LinkedHashMap<>();
        for (int index = 0; index < redisCandidates.size(); index++) {
            Long id = redisCandidates.get(index);
            Object raw = index < cachedValues.size() ? cachedValues.get(index) : null;
            String cached = raw instanceof byte[] bytes
                    ? new String(bytes, java.nio.charset.StandardCharsets.UTF_8)
                    : raw == null ? null : raw.toString();
            if (cached == null) {
                databaseMisses.add(id);
                continue;
            }
            if (cached.isEmpty()) {
                continue;
            }
            try {
                FindUserByIdRspDTO result = objectMapper.readValue(cached, FindUserByIdRspDTO.class);
                found.put(id, result);
                localUserInfoCache.put(id, result);
            } catch (JsonProcessingException ex) {
                LOG.warn("用户信息缓存格式无效，将回源查询，userId={}", id, ex);
                databaseMisses.add(id);
                cacheBackfill.put(RedisKeyConstants.buildUserInfoKey(id), "");
            }
        }

        if (!databaseMisses.isEmpty()) {
            List<UserSummary> summaries = profiles.findSummariesByIds(databaseMisses);
            Map<Long, UserSummary> summariesById = new LinkedHashMap<>();
            if (summaries != null) {
                for (UserSummary summary : summaries) {
                    summariesById.put(summary.id(), summary);
                }
            }
            for (Long id : databaseMisses) {
                UserSummary summary = summariesById.get(id);
                String key = RedisKeyConstants.buildUserInfoKey(id);
                if (summary == null) {
                    cacheBackfill.put(key, "");
                    continue;
                }
                FindUserByIdRspDTO result = new FindUserByIdRspDTO(
                        summary.id(), summary.nickname(), summary.avatar(), summary.introduction());
                found.put(id, result);
                localUserInfoCache.put(id, result);
                try {
                    cacheBackfill.put(key, objectMapper.writeValueAsString(result));
                } catch (JsonProcessingException ex) {
                    LOG.warn("用户信息缓存序列化失败，userId={}", id, ex);
                }
            }
        }

        cacheWriter.cacheUsers(cacheBackfill);

        List<FindUserByIdRspDTO> ordered = new ArrayList<>();
        for (Long id : ids) {
            FindUserByIdRspDTO result = found.get(id);
            if (result != null) {
                ordered.add(result);
            }
        }
        return ordered;
    }

    @Override
    public List<FindUserByIdRspDTO> findPublicSummariesByIds(List<Long> userIds) {
        ParamUtils.require(userIds != null && !userIds.isEmpty(), "用户 ID 列表不能为空");
        ParamUtils.require(userIds.size() <= 100, "单次最多查询 100 个用户");
        List<Long> ids = userIds.stream().distinct().toList();
        for (Long id : ids) ParamUtils.require(id != null && id > 0, "用户 ID 必须大于 0");
        return profiles.findSummariesByIds(ids).stream()
                .map(summary -> new FindUserByIdRspDTO(summary.id(), summary.nickname(), summary.avatar(), null))
                .toList();
    }

    @Transactional
    @Override
    public UserProfile update(long userId, UpdateUserProfile profile) {
        String xiaohongshuId = current(userId).userId();
        Preconditions.checkArgument(profile != null, "个人资料参数不能为空");
        ParamUtils.require(profile.nickname() != null || profile.avatar() != null
                || profile.backgroundImg() != null || profile.introduction() != null, "至少提供一项要修改的资料");
        UserProfileValidator.validateText(profile.nickname(), profile.introduction());
        UserProfileValidator.validateImageUrl(profile.avatar(), "头像");
        UserProfileValidator.validateImageUrl(profile.backgroundImg(), "背景图");
        profiles.update(userId, profile, null, null);
        localUserInfoCache.invalidate(userId);
        redis.delete(RedisKeyConstants.buildUserInfoKey(userId));
        invalidatePublicProfile(xiaohongshuId);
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
        String xiaohongshuId = current(userId).userId();

        String avatar = uploadImage(request.avatar(), ResponseCodeEnum.UPLOAD_AVATAR_FAIL);
        String background = uploadImage(request.backgroundImg(), ResponseCodeEnum.UPLOAD_BACKGROUND_IMG_FAIL);
        var profile = new UpdateUserProfile(request.nickname(), avatar, background, request.introduction());
        if (profiles.update(userId, profile, request.sex(), request.birthday()) == 0) {
            current(userId);
        }
        localUserInfoCache.invalidate(userId);
        redis.delete(RedisKeyConstants.buildUserInfoKey(userId));
        invalidatePublicProfile(xiaohongshuId);
    }

    private void invalidatePublicProfile(String xiaohongshuId) {
        if (xiaohongshuId == null || xiaohongshuId.isBlank()) {
            return;
        }
        localPublicProfileCache.invalidate(xiaohongshuId);
        redis.delete(RedisKeyConstants.buildUserProfileKey(xiaohongshuId));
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
