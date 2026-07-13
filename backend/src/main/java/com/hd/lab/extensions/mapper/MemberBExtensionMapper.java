package com.hd.lab.extensions.mapper;

import com.hd.lab.extensions.MemberBExtensionRequests;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface MemberBExtensionMapper {

    @Select("""
        SELECT ps.id,
               CONCAT('PANO-', DATE_FORMAT(ps.created_at, '%Y'), '-', LPAD(ps.id, 3, '0')) AS sceneNo,
               ps.title AS sceneName,
               'panorama-image' AS resourceType,
               CASE ps.visibility WHEN 'public' THEN '公开' ELSE '内部' END AS visibility,
               ps.resource_url AS coverUrl,
               ps.status
        FROM panorama_scene ps
        WHERE ps.deleted = 0
          AND (#{visibility} IS NULL OR #{visibility} = '' OR ps.visibility = #{visibility})
          AND (#{roomId} IS NULL OR ps.room_id = #{roomId})
        ORDER BY ps.updated_at DESC
        """)
    List<Map<String, Object>> selectPanoramas(@Param("visibility") String visibility, @Param("roomId") Long roomId);

    @Select("""
        SELECT ps.id,
               CONCAT('PANO-', DATE_FORMAT(ps.created_at, '%Y'), '-', LPAD(ps.id, 3, '0')) AS sceneNo,
               ps.title AS sceneName,
               'panorama-image' AS resourceType,
               CASE ps.visibility WHEN 'public' THEN '公开' ELSE '内部' END AS visibility,
               ps.resource_url AS coverUrl,
               ps.status,
               ps.room_id AS roomId,
               lr.name AS roomName,
               lr.location
        FROM panorama_scene ps
        LEFT JOIN lab_room lr ON lr.id = ps.room_id
        WHERE ps.deleted = 0 AND ps.id = #{id}
        """)
    Map<String, Object> selectPanoramaScene(@Param("id") Long id);

    // Expose the existing equipment QR endpoint; panorama does not generate QR codes itself.
    @Select("""
        SELECT ph.id,
               CONCAT('PANO-', DATE_FORMAT(ps.created_at, '%Y'), '-', LPAD(ps.id, 3, '0')) AS sceneNo,
               ph.name,
               ph.x,
               ph.y,
               ph.z,
               ph.target_type AS targetType,
               ph.target_id AS targetId,
               ph.description,
               ph.model_type AS modelType,
               ph.object_name AS objectName,
               ph.position_json AS positionJson,
               le.asset_no AS equipmentAssetNo,
               le.name AS equipmentName,
               le.equipment_type AS equipmentType,
               le.model AS equipmentModel,
               le.status AS equipmentStatus,
               CASE
                   WHEN le.id IS NOT NULL THEN CONCAT('/api/equipment/', le.id, '/qrcode')
                   ELSE NULL
               END AS equipmentQrcodeUrl
        FROM panorama_hotspot ph
        INNER JOIN panorama_scene ps ON ps.id = ph.scene_id
        LEFT JOIN lab_equipment le ON le.id = ph.target_id
            AND ph.target_type = 'equipment'
            AND le.deleted = 0
        WHERE ph.deleted = 0 AND ph.scene_id = #{sceneId}
        ORDER BY ph.id
        """)
    List<Map<String, Object>> selectHotspotsBySceneId(@Param("sceneId") Long sceneId);

    @Select("SELECT COUNT(1) FROM panorama_scene WHERE deleted = 0 AND id = #{id}")
    long countPanoramaById(@Param("id") Long id);

    @Select("""
        SELECT COUNT(1)
        FROM panorama_scene
        WHERE deleted = 0
          AND CONCAT('PANO-', DATE_FORMAT(created_at, '%Y'), '-', LPAD(id, 3, '0')) = #{sceneNo}
        """)
    long countPanoramaBySceneNo(@Param("sceneNo") String sceneNo);

    @Insert("""
        INSERT INTO panorama_hotspot
        (scene_id, name, x, y, z, target_type, target_id, description, model_type, object_name, position_json,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{sceneId}, #{request.name}, #{request.x}, #{request.y}, #{request.z}, #{request.targetType}, #{request.targetId},
         #{request.description}, #{request.modelType}, #{request.objectName}, #{request.positionJson},
         NOW(), NOW(), #{operatorId}, #{operatorId}, 0)
        """)
    int insertPanoramaHotspot(@Param("sceneId") Long sceneId,
                              @Param("request") MemberBExtensionRequests.PanoramaHotspotRequest request,
                              @Param("operatorId") Long operatorId);

    @Insert("""
        INSERT INTO visit_log
        (scene_no, visitor_type, source, visited_at, created_by)
        VALUES
        (#{request.sceneNo}, #{request.visitorType}, #{request.source}, NOW(), #{operatorId})
        """)
    int insertVisitLog(@Param("request") MemberBExtensionRequests.VisitLogRequest request,
                       @Param("operatorId") Long operatorId);
}
