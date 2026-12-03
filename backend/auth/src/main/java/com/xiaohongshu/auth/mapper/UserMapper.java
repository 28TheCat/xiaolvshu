package com.xiaohongshu.auth.mapper;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户认证与账号核心数据访问接口，负责登录凭证检索、密码行级锁控制、会话版本递增更新及用户注册初始化。
 */
@Mapper
public interface UserMapper {
    record CurrentUser(@JsonProperty("user_id") String xiaohongshuId, String nickname, String avatar) {}

    CurrentUser findCurrentUser(@Param("id") long id);

    /**
     * 登录凭证精简投影，仅携带校验密码所需的最小字段集合。
     *
     * @param id       用户主键 ID
     * @param password 加密存储的登录密码（验证码注册用户可能为 {@code null}）
     */
    record LoginUser(Long id, String password) {}

    /**
     * 根据手机号查询处于正常状态且未删除用户的登录凭证。
     *
     * @param phone 用户手机号
     * @return 登录凭证投影；用户不存在、被禁用或已删除时返回 {@code null}
     */
    LoginUser findLoginUser(@Param("phone") String phone);

    /**
     * 密码变更与会话版本管理投影。
     *
     * @param id             用户主键 ID
     * @param phone          用户手机号
     * @param password       当前密码摘要
     * @param sessionVersion 当前会话版本号，用于密码修改后使旧登录态失效
     */
    record PasswordUser(Long id, String phone, String password, long sessionVersion) {}

    /**
     * 根据用户 ID 查询有效用户的密码与会话版本信息。
     *
     * @param id 用户主键 ID
     * @return 密码用户投影；不存在或状态异常时返回 {@code null}
     */
    PasswordUser findPasswordUser(@Param("id") Long id);

    /**
     * 根据手机号查询有效用户的密码与会话版本信息。
     *
     * @param phone 用户手机号
     * @return 密码用户投影；不存在或状态异常时返回 {@code null}
     */
    PasswordUser findPasswordUserByPhone(@Param("phone") String phone);

    /**
     * 根据用户 ID 对有效用户行加排他锁，在创建会话时重新确认密码哈希和会话版本。
     *
     * @param id 用户主键 ID
     * @return 加锁后的密码用户投影；不存在或状态异常时返回 {@code null}
     */
    PasswordUser lockPasswordUser(@Param("id") Long id);

}
