package com.campus.lab.vo;

import com.campus.lab.entity.Lab;
import com.campus.lab.util.Formats;
import lombok.Data;

/**
 * 实验室出参
 */
@Data
public class LabVO {

    private Long id;
    private String code;
    private String name;
    private String location;
    private Integer capacity;
    private String openStart;
    private String openEnd;
    private String status;
    private String statusText;
    private String description;
    private String imageUrl;

    public static LabVO from(Lab lab) {
        LabVO vo = new LabVO();
        vo.setId(lab.getId());
        vo.setCode(lab.getCode());
        vo.setName(lab.getName());
        vo.setLocation(lab.getLocation());
        vo.setCapacity(lab.getCapacity());
        vo.setOpenStart(lab.getOpenStart() == null ? null : lab.getOpenStart().format(Formats.TIME));
        vo.setOpenEnd(lab.getOpenEnd() == null ? null : lab.getOpenEnd().format(Formats.TIME));
        vo.setStatus(lab.getStatus());
        vo.setStatusText(lab.getStatusText());
        vo.setDescription(lab.getDescription());
        vo.setImageUrl(lab.getImageUrl());
        return vo;
    }
}
