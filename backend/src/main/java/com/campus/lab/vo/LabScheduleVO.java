package com.campus.lab.vo;

import com.campus.lab.util.Formats;
import lombok.Data;

import java.util.List;

/**
 * 实验室某日时段出参，避免把实体直接暴露给接口调用方
 */
@Data
public class LabScheduleVO {

    private LabVO lab;
    private String date;
    private List<SlotVO> slots;
    private int availableCount;

    public static LabScheduleVO from(ScheduleVO view) {
        LabScheduleVO vo = new LabScheduleVO();
        vo.setLab(LabVO.from(view.getLab()));
        vo.setDate(view.getDate() == null ? null : view.getDate().format(Formats.DATE));
        vo.setAvailableCount(view.getAvailableCount());
        vo.setSlots(view.getSlots().stream().map(LabScheduleVO::toSlotVO).toList());
        return vo;
    }

    private static SlotVO toSlotVO(ScheduleVO.Slot slot) {
        SlotVO vo = new SlotVO();
        vo.setStart(slot.getStart() == null ? null : slot.getStart().format(Formats.TIME));
        vo.setEnd(slot.getEnd() == null ? null : slot.getEnd().format(Formats.TIME));
        vo.setOccupied(slot.isOccupied());
        vo.setEnded(slot.isEnded());
        return vo;
    }

    /**
     * 单个时段：占用只认待审核 / 已通过
     */
    @Data
    public static class SlotVO {

        private String start;
        private String end;
        private boolean occupied;
        private boolean ended;
    }
}
