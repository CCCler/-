package com.hd.lab.extensions;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public final class MemberBExtensionRequests {

    private MemberBExtensionRequests() {
    }

    public static class PanoramaHotspotRequest {
        @NotBlank
        private String name;
        private BigDecimal x;
        private BigDecimal y;
        private BigDecimal z;
        @NotBlank
        private String targetType;
        private Long targetId;
        private String description;
        private String modelType;
        private String positionJson;
        private String objectName;

        public PanoramaHotspotRequest() {
        }

        public PanoramaHotspotRequest(String name, BigDecimal x, BigDecimal y, String targetType, Long targetId, String description) {
            this(name, x, y, null, targetType, targetId, description, null, null, null);
        }

        public PanoramaHotspotRequest(String name, BigDecimal x, BigDecimal y, BigDecimal z, String targetType, Long targetId,
                                      String description, String modelType, String positionJson, String objectName) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.targetType = targetType;
            this.targetId = targetId;
            this.description = description;
            this.modelType = modelType;
            this.positionJson = positionJson;
            this.objectName = objectName;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public BigDecimal getX() { return x; }
        public void setX(BigDecimal x) { this.x = x; }
        public BigDecimal getY() { return y; }
        public void setY(BigDecimal y) { this.y = y; }
        public BigDecimal getZ() { return z; }
        public void setZ(BigDecimal z) { this.z = z; }
        public String getTargetType() { return targetType; }
        public void setTargetType(String targetType) { this.targetType = targetType; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getModelType() { return modelType; }
        public void setModelType(String modelType) { this.modelType = modelType; }
        public String getPositionJson() { return positionJson; }
        public void setPositionJson(String positionJson) { this.positionJson = positionJson; }
        public String getObjectName() { return objectName; }
        public void setObjectName(String objectName) { this.objectName = objectName; }
    }

    public static class VisitLogRequest {
        @NotBlank
        private String sceneNo;
        @NotBlank
        private String visitorType;
        private String source;

        public VisitLogRequest() {
        }

        public VisitLogRequest(String sceneNo, String visitorType, String source) {
            this.sceneNo = sceneNo;
            this.visitorType = visitorType;
            this.source = source;
        }

        public String getSceneNo() { return sceneNo; }
        public void setSceneNo(String sceneNo) { this.sceneNo = sceneNo; }
        public String getVisitorType() { return visitorType; }
        public void setVisitorType(String visitorType) { this.visitorType = visitorType; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
    }
}
