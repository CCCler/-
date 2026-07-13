package com.hd.lab.teaching.service;

import com.hd.lab.teaching.mapper.TeachingProcessMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeachingProcessLogService {
    private final TeachingProcessMapper mapper;
    public TeachingProcessLogService(TeachingProcessMapper mapper){this.mapper=mapper;}

    @Transactional(propagation= Propagation.REQUIRES_NEW)
    public void qrDenied(Long processId,Long equipmentId,Long operatorId,String reason) {
        mapper.insertLog(processId,operatorId,"QR_EQUIPMENT_DENIED",content(processId,equipmentId,operatorId,"denied",reason));
    }

    @Transactional(propagation= Propagation.REQUIRES_NEW)
    public void panoramaDenied(Long processId,Long equipmentId,Long operatorId,String reason) {
        mapper.insertLog(processId,operatorId,"PANORAMA_EQUIPMENT_DENIED",content(processId,equipmentId,operatorId,"denied",reason));
    }

    public String content(Long processId,Long equipmentId,Long operatorId,String result,String detail) {
        return "processId="+processId+", equipmentId="+(equipmentId==null?"unknown":equipmentId)+
            ", operatorId="+operatorId+", result="+result+(detail==null?"":", detail="+detail);
    }
}
