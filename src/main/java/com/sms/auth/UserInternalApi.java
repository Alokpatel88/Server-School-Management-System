package com.sms.auth;

/**
 * PUBLIC MODULE API (Spring Modulith Root Package).
 * Other modules call this interface to provision or toggle tenant user logins
 * without coupling to internal auth repositories.
 */
public interface UserInternalApi {
    Long createSchoolAdmin(String schoolCode, String username, String email, String rawPassword);
    Long createTenantUser(String schoolCode, String username, String email, String rawPassword, String role);
    void setUserEnabled(Long userId, boolean enabled);
}
