package com.hd.lab.face.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hd.lab.face.entity.AdminFaceProfile;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AdminFaceProfileMapper extends BaseMapper<AdminFaceProfile> {
    @Select("SELECT COUNT(*) > 0 FROM admin_face_profile WHERE user_id=#{userId} AND enabled=1")
    boolean existsEnabledByUserId(Long userId);

    @Select("SELECT * FROM admin_face_profile WHERE user_id=#{userId} AND enabled=1 LIMIT 1")
    AdminFaceProfile selectEnabledByUserId(Long userId);

    @Insert("""
        INSERT INTO admin_face_profile(user_id,face_embedding,model_name,model_version,enabled)
        VALUES(#{userId},#{embedding},#{modelName},#{modelVersion},1)
        ON DUPLICATE KEY UPDATE face_embedding=VALUES(face_embedding),model_name=VALUES(model_name),
          model_version=VALUES(model_version),enabled=1,updated_at=NOW()
        """)
    int upsert(@Param("userId")Long userId,@Param("embedding")String encryptedEmbedding,
               @Param("modelName")String modelName,@Param("modelVersion")String modelVersion);
}
