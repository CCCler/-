package com.hd.lab.extensions;

import com.hd.lab.extensions.mapper.MemberBExtensionMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberBExtensionServiceTest {

    private final MemberBExtensionMapper mapper = mock(MemberBExtensionMapper.class);
    private final MemberBExtensionService service = new MemberBExtensionService(mapper);

    @Test
    void panoramaHotspotQueryReturnsExistingEquipmentQrcodeEndpoint() throws NoSuchMethodException {
        Select select = MemberBExtensionMapper.class
            .getMethod("selectHotspotsBySceneId", Long.class)
            .getAnnotation(Select.class);

        assertThat(String.join("\n", select.value()))
            .contains("equipmentQrcodeUrl")
            .contains("/api/equipment/")
            .contains("/qrcode");
    }

    @Test
    void panoramaHotspotRequestSupportsThreeDimensionalPlacement() {
        MemberBExtensionRequests.PanoramaHotspotRequest request =
            new MemberBExtensionRequests.PanoramaHotspotRequest(
                "spectrometer",
                new BigDecimal("0.2500"),
                new BigDecimal("0.6000"),
                new BigDecimal("1.2000"),
                "equipment",
                8L,
                "visible instrument",
                "spectrometer",
                "{\"x\":1.2,\"y\":0.8,\"z\":-2.4,\"model\":\"spectrometer\"}",
                null
            );

        assertThat(request.getZ()).isEqualByComparingTo("1.2000");
        assertThat(request.getModelType()).isEqualTo("spectrometer");
        assertThat(request.getPositionJson()).contains("\"z\":-2.4");
    }

    @Test
    void createPanoramaHotspotPreservesThreeObjectName() {
        MemberBExtensionRequests.PanoramaHotspotRequest request =
            new MemberBExtensionRequests.PanoramaHotspotRequest(
                "fume hood",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "equipment",
                25L,
                "hood",
                "chemical-fume-hood",
                "{}",
                "FumeHood_01"
            );
        when(mapper.countPanoramaById(2L)).thenReturn(1L);

        service.createPanoramaHotspot(2L, request, 1L);

        ArgumentCaptor<MemberBExtensionRequests.PanoramaHotspotRequest> captor =
            ArgumentCaptor.forClass(MemberBExtensionRequests.PanoramaHotspotRequest.class);
        verify(mapper).insertPanoramaHotspot(eq(2L), captor.capture(), eq(1L));
        assertThat(captor.getValue().getObjectName()).isEqualTo("FumeHood_01");
    }

    @Test
    void panoramaSceneReturnsSceneWithHotspots() {
        Map<String, Object> scene = new LinkedHashMap<>();
        scene.put("id", 1L);
        scene.put("sceneNo", "PANO-2026-001");
        scene.put("sceneName", "A301 实验室全景");

        Map<String, Object> hotspot = new LinkedHashMap<>();
        hotspot.put("id", 2L);
        hotspot.put("name", "高性能工作站");
        hotspot.put("x", new BigDecimal("0.3200"));
        hotspot.put("y", new BigDecimal("0.4500"));

        hotspot.put("z", new BigDecimal("0.0000"));
        hotspot.put("modelType", "workstation");
        hotspot.put("positionJson", "{\"x\":1.2,\"y\":0.8,\"z\":-2.4}");
        hotspot.put("equipmentQrcodeUrl", "/api/equipment/1/qrcode");

        when(mapper.selectPanoramaScene(1L)).thenReturn(scene);
        when(mapper.selectHotspotsBySceneId(1L)).thenReturn(List.of(hotspot));

        Map<String, Object> result = service.panoramaScene(1L);

        assertThat(result).containsEntry("sceneNo", "PANO-2026-001");
        assertThat(result.get("hotspots")).isEqualTo(List.of(hotspot));
        assertThat((List<?>) result.get("hotspots"))
            .first()
            .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
            .containsEntry("modelType", "workstation")
            .containsEntry("equipmentQrcodeUrl", "/api/equipment/1/qrcode")
            .containsKey("positionJson");
    }

    @Test
    void createVisitLogStoresSceneAndSource() {
        MemberBExtensionRequests.VisitLogRequest request =
            new MemberBExtensionRequests.VisitLogRequest("PANO-2026-001", "访客", "公开导览页");
        when(mapper.countPanoramaBySceneNo("PANO-2026-001")).thenReturn(1L);

        Map<String, Object> result = service.createVisitLog(request, 5L);

        assertThat(result).containsEntry("sceneNo", "PANO-2026-001").containsEntry("status", "recorded");
        verify(mapper).insertVisitLog(request, 5L);
    }
}
