package com.xiaohongshu.gateway.auth;

/** Raised when a valid Sa-Token session has an outdated user session version. */
public class SessionRevokedException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SessionRevokedException() {
        super("The login session has been revoked");
    }
}
