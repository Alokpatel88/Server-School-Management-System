package com.sms.school;

import java.util.List;

public interface NoticeInternalApi {
    List<NoticeSummary> getLatestNotices(int limit);
}
