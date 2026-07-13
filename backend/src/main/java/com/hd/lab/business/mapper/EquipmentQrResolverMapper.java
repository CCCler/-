package com.hd.lab.business.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface EquipmentQrResolverMapper {
    @Select("SELECT id FROM lab_equipment WHERE id=#{equipmentId} AND deleted=0 FOR UPDATE")
    Long lockEquipment(@Param("equipmentId") Long equipmentId);

    @Select("""
        SELECT e.id equipmentId,e.asset_no assetNo,e.name equipmentName,e.equipment_type equipmentType,
          CASE WHEN e.status!='available' THEN e.status
            WHEN EXISTS (SELECT 1 FROM equipment_borrow b WHERE b.equipment_id=e.id AND b.deleted=0
              AND b.status='approved' AND b.start_time<=NOW() AND b.end_time>NOW() AND b.return_time IS NULL)
            THEN 'borrowed' ELSE 'available' END equipmentStatus,
          e.room_id roomId,r.name roomName
        FROM lab_equipment e JOIN lab_room r ON r.id=e.room_id AND r.deleted=0
        WHERE e.deleted=0 AND e.id=#{equipmentId}
        """)
    Map<String,Object> selectById(@Param("equipmentId") Long equipmentId);
}
