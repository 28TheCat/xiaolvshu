package com.xiaohongshu.user.service;

import com.google.common.base.Preconditions;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.validator.ParamValidator;
import com.xiaohongshu.user.UserProfileValidator;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.enums.ResponseCodeEnum;
import com.xiaohongshu.user.mapper.UserProfileMapper;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileService {
    private static final Logger LOG = LoggerFactory.getLogger(UserProfileService.class);
    private final UserProfileMapper profiles;
    private final OssRpcService images;

    public UserProfileService(UserProfileMapper profiles, OssRpcService images) {
        this.profiles = profiles;
        this.images = images;
    }

    public UserProfile current(long userId) {
        UserProfile profile = profiles.findById(userId);
        if (profile == null) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED);
        }
        return profile;
    }

    public UserProfile find(long viewerId, String userId) {
        Preconditions.checkArgument(userId != null && !userId.isBlank(), "用户ID不能为空");
        current(viewerId);
        UserProfile profile = profiles.findByUserId(userId);
        if (profile == null) {
            throw new BizException(CommonErrorCode.NOT_FOUND);
        }
        return profile;
    }

    @Transactional
    public UserProfile update(long userId, UpdateUserProfile profile) {
        Preconditions.checkArgument(profile != null, "个人资料参数不能为空");
        ParamValidator.require(profile.nickname() != null || profile.avatar() != null
                || profile.backgroundImg() != null || profile.introduction() != null, "至少提供一项要修改的资料");
        UserProfileValidator.validateText(profile.nickname(), profile.introduction());
        UserProfileValidator.validateImageUrl(profile.avatar(), "头像");
        UserProfileValidator.validateImageUrl(profile.backgroundImg(), "背景图");
        profiles.update(userId, profile, null, null);
        return current(userId);
    }

    public void updateInfo(long userId, UpdateUserInfoReqVO request) {
        Preconditions.checkArgument(request != null, "请求参数不能为空");
        ParamValidator.require(request.nickname() != null || request.introduction() != null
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
        ParamValidator.require(!file.isEmpty(), fieldName + "文件不能为空");
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "图片大小不能超过 10 MB");
        }
    }
}
