package com.xiaohongshu.user.model.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

/** 用户资料更新请求参数。 */
public class UpdateUserInfoReqVO {

    /** 用户 ID。 */
    private Long id;

    /** 头像。 */
    private MultipartFile avatar;

    /** 昵称。 */
    private String nickname;

    /** 性别。 */
    @Min(0)
    @Max(2)
    private Integer sex;

    /** 生日。 */
    @PastOrPresent
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthday;

    /** 个人介绍。 */
    private String introduction;

    /** 背景图。 */
    private MultipartFile backgroundImg;

    /** 已上传的头像地址。 */
    private String avatarUrl;

    /** 已上传的背景图地址。 */
    private String backgroundImgUrl;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public MultipartFile getAvatar() {
        return avatar;
    }

    public void setAvatar(MultipartFile avatar) {
        this.avatar = avatar;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname == null ? null : nickname.strip();
    }

    public Integer getSex() {
        return sex;
    }

    public void setSex(Integer sex) {
        this.sex = sex;
    }

    public LocalDate getBirthday() {
        return birthday;
    }

    public void setBirthday(LocalDate birthday) {
        this.birthday = birthday;
    }

    public String getIntroduction() {
        return introduction;
    }

    public void setIntroduction(String introduction) {
        this.introduction = introduction == null ? null : introduction.strip();
    }

    public MultipartFile getBackgroundImg() {
        return backgroundImg;
    }

    public void setBackgroundImg(MultipartFile backgroundImg) {
        this.backgroundImg = backgroundImg;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getBackgroundImgUrl() {
        return backgroundImgUrl;
    }

    public void setBackgroundImgUrl(String backgroundImgUrl) {
        this.backgroundImgUrl = backgroundImgUrl;
    }

    // Keep the existing service call style while exposing JavaBean accessors for MVC binding.
    public Long id() {
        return id;
    }

    public MultipartFile avatar() {
        return avatar;
    }

    public String nickname() {
        return nickname;
    }

    public Integer sex() {
        return sex;
    }

    public LocalDate birthday() {
        return birthday;
    }

    public String introduction() {
        return introduction;
    }

    public MultipartFile backgroundImg() {
        return backgroundImg;
    }
}
