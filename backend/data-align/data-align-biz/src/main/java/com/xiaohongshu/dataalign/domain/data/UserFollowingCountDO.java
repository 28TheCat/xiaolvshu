package com.xiaohongshu.dataalign.domain.data;

/** User ID and relation count loaded from a daily alignment batch. */
public class UserFollowingCountDO {

    private Long id;
    private Long userId;
    private Long total;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}

