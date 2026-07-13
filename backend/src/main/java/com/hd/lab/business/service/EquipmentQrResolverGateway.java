package com.hd.lab.business.service;

import com.hd.lab.business.dto.EquipmentQrReference;
import com.hd.lab.business.mapper.EquipmentQrResolverMapper;
import com.hd.lab.business.mapper.BusinessMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class EquipmentQrResolverGateway {
    private final EquipmentQrResolverMapper mapper;
    private final BusinessMapper businessMapper;
    public EquipmentQrResolverGateway(EquipmentQrResolverMapper mapper,BusinessMapper businessMapper){this.mapper=mapper;this.businessMapper=businessMapper;}

    public EquipmentQrReference resolveQrToken(String qrToken) {
        if(qrToken==null||qrToken.isBlank()) badRequest("二维码令牌不能为空");
        Map<String,Object> row=businessMapper.selectEquipmentByQrToken(qrToken.trim());
        if(row==null) badRequest("二维码无效或设备不存在");
        return reference(row);
    }

    public EquipmentQrReference resolveById(Long equipmentId) {
        Map<String,Object> row=mapper.selectById(equipmentId);
        if(row==null) badRequest("设备不存在");
        return reference(row);
    }

    public EquipmentQrReference lockById(Long equipmentId) {
        if(mapper.lockEquipment(equipmentId)==null) badRequest("设备不存在");
        return resolveById(equipmentId);
    }

    private EquipmentQrReference reference(Map<String,Object> row){return new EquipmentQrReference(number(row,"equipmentId"),string(row,"assetNo"),first(row,"equipmentName","name"),string(row,"equipmentType"),first(row,"equipmentStatus","status"),number(row,"roomId"),string(row,"roomName"));}
    private String first(Map<String,Object> row,String first,String second){String value=string(row,first);return value==null?string(row,second):value;}
    private Long number(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number n?n.longValue():null;}
    private String string(Map<String,Object> row,String key){Object value=row.get(key);return value==null?null:value.toString();}
    private void badRequest(String message){throw new BusinessException(ErrorCode.BAD_REQUEST,message);}
}
