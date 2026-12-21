package com.campus.lab.vo;

import com.campus.lab.entity.Classroom;
import lombok.Data;

/**
 * 教室出参
 */
@Data
public class ClassroomVO {

    private Long id;
    private Integer buildingNo;
    private String buildingName;
    private Integer floorNo;
    private Integer roomNo;
    private String roomCode;
    private Integer capacity;
    private String mediaType;
    private String status;
    private String statusText;
    private String remark;

    public static ClassroomVO from(Classroom classroom) {
        ClassroomVO vo = new ClassroomVO();
        vo.setId(classroom.getId());
        vo.setBuildingNo(classroom.getBuildingNo());
        vo.setBuildingName(classroom.getBuildingName());
        vo.setFloorNo(classroom.getFloorNo());
        vo.setRoomNo(classroom.getRoomNo());
        vo.setRoomCode(classroom.getRoomCode());
        vo.setCapacity(classroom.getCapacity());
        vo.setMediaType(classroom.getMediaType());
        vo.setStatus(classroom.getStatus());
        vo.setStatusText(classroom.getStatusText());
        vo.setRemark(classroom.getRemark());
        return vo;
    }
}
