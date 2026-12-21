package com.campus.lab.vo;

import com.campus.lab.entity.Announcement;
import lombok.Data;

/**
 * 公告接口出参，避免直接把实体交给前端。
 */
@Data
public class AnnouncementVO {

    private Long id;
    private String title;
    private String content;
    private String publisher;
    private String createTime;

    public static AnnouncementVO from(Announcement announcement) {
        AnnouncementVO vo = new AnnouncementVO();
        vo.setId(announcement.getId());
        vo.setTitle(announcement.getTitle());
        vo.setContent(announcement.getContent());
        vo.setPublisher(announcement.getPublisher());
        vo.setCreateTime(announcement.getCreateTimeText());
        return vo;
    }
}
