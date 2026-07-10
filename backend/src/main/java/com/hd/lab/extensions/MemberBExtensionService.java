package com.hd.lab.extensions;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.extensions.mapper.MemberBExtensionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class MemberBExtensionService {

    private final MemberBExtensionMapper mapper;

    public MemberBExtensionService(MemberBExtensionMapper mapper) {
        this.mapper = mapper;
    }

    public List<Map<String, Object>> panoramas(String visibility, Long roomId) {
        return mapper.selectPanoramas(visibility, roomId);
    }

    public Map<String, Object> panoramaScene(Long id) {
        Map<String, Object> scene = mapper.selectPanoramaScene(id);
        if (scene == null) {
            throw badRequest("panorama scene not found");
        }
        scene.put("hotspots", mapper.selectHotspotsBySceneId(id));
        return scene;
    }

    @Transactional
    public Map<String, Object> createPanoramaHotspot(Long sceneId,
                                                     MemberBExtensionRequests.PanoramaHotspotRequest request,
                                                     Long operatorId) {
        ensurePanoramaExists(sceneId);
        MemberBExtensionRequests.PanoramaHotspotRequest normalized = new MemberBExtensionRequests.PanoramaHotspotRequest(
            request.getName(),
            request.getX() == null ? BigDecimal.ZERO : request.getX(),
            request.getY() == null ? BigDecimal.ZERO : request.getY(),
            request.getZ() == null ? BigDecimal.ZERO : request.getZ(),
            request.getTargetType(),
            request.getTargetId(),
            request.getDescription(),
            request.getModelType(),
            request.getPositionJson(),
            request.getObjectName()
        );
        mapper.insertPanoramaHotspot(sceneId, normalized, operatorId);
        return Map.of("sceneId", sceneId, "name", request.getName(), "status", "created");
    }

    @Transactional
    public Map<String, Object> createVisitLog(MemberBExtensionRequests.VisitLogRequest request, Long operatorId) {
        if (mapper.countPanoramaBySceneNo(request.getSceneNo()) == 0) {
            throw badRequest("panorama scene not found");
        }
        mapper.insertVisitLog(request, operatorId);
        return Map.of("sceneNo", request.getSceneNo(), "status", "recorded");
    }

    private void ensurePanoramaExists(Long sceneId) {
        if (mapper.countPanoramaById(sceneId) == 0) {
            throw badRequest("panorama scene not found");
        }
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
