package com.example.mapper;

import com.example.auth.Role;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface AccountPasswordMapper {
    // 表名取自 Role 枚举，密码的比较必须区分大小写。
    @Update("""
            UPDATE ${role.tableName} SET password = #{replacement}
            WHERE id = #{id} AND BINARY password = BINARY #{expected}
            """)
    int replacePassword(@Param("role") Role role, @Param("id") int id,
                        @Param("expected") String expected, @Param("replacement") String replacement);
}
