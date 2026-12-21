package com.campus.lab.vo;

import com.campus.lab.entity.Equipment;
import com.campus.lab.util.Formats;
import lombok.Data;

/**
 * 设备台账出参
 */
@Data
public class EquipmentVO {

    private Long id;
    private Long labId;
    private String labName;
    private String name;
    private String code;
    private String model;
    private String category;
    private String purchaseDate;
    private String status;
    private String statusText;
    private Integer quantity;
    private String remark;

    public static EquipmentVO from(Equipment equipment) {
        EquipmentVO vo = new EquipmentVO();
        vo.setId(equipment.getId());
        vo.setLabId(equipment.getLabId());
        vo.setLabName(equipment.getLabName());
        vo.setName(equipment.getName());
        vo.setCode(equipment.getCode());
        vo.setModel(equipment.getModel());
        vo.setCategory(equipment.getCategory());
        vo.setPurchaseDate(equipment.getPurchaseDate() == null ? null
                : equipment.getPurchaseDate().format(Formats.DATE));
        vo.setStatus(equipment.getStatus());
        vo.setStatusText(equipment.getStatusText());
        vo.setQuantity(equipment.getQuantity());
        vo.setRemark(equipment.getRemark());
        return vo;
    }
}
