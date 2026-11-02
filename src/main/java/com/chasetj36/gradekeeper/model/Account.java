package com.chasetj36.gradekeeper.model;

import java.time.LocalDateTime;

/**
 * 账号实体，对应 account 表。
 *
 * <p>本类只在 DAO 与 Service 之间流转，包含口令哈希，<b>不直接返回给前端</b>。
 * 对外一律转成 {@link SessionUser}，避免哈希串顺着某个接口漏出响应体。
 */
public class Account {

    private long id;
    private String loginName;
    private String passwordHash;
    private Role role;
    private String displayName;
    private boolean mustChangePwd;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isMustChangePwd() {
        return mustChangePwd;
    }

    public void setMustChangePwd(boolean mustChangePwd) {
        this.mustChangePwd = mustChangePwd;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
