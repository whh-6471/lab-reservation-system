package com.campus.lab.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 教室筛选元数据：楼层、媒体类型与各状态计数
 */
@Data
public class ClassroomFiltersVO {

    private List<Integer> floors;
    private List<String> mediaTypes;
    private long total;
    private long free;
    private long inUse;
    private long maintenance;

    /** 计数来自 ClassroomService.stats()，键固定为 total / free / inUse / maintenance */
    public static ClassroomFiltersVO of(List<Integer> floors, List<String> mediaTypes, Map<String, Long> stats) {
        ClassroomFiltersVO vo = new ClassroomFiltersVO();
        vo.setFloors(floors);
        vo.setMediaTypes(mediaTypes);
        vo.setTotal(stats.getOrDefault("total", 0L));
        vo.setFree(stats.getOrDefault("free", 0L));
        vo.setInUse(stats.getOrDefault("inUse", 0L));
        vo.setMaintenance(stats.getOrDefault("maintenance", 0L));
        return vo;
    }
}
