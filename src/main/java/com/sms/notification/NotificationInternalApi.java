package com.sms.notification;

/**
 * PUBLIC MODULE API (Spring Modulith Root Package).
 */
public interface NotificationInternalApi {
    void dispatch(NotificationDispatchRequest request);
}
