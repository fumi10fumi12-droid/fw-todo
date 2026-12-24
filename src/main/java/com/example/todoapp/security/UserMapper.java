package com.example.todoapp.security;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserMapper {

    @Select("SELECT id, username, role, enabled, updated_at FROM users ORDER BY username")
    List<UserAccount> findAll();

    @Select("SELECT id, username, role, enabled, updated_at FROM users WHERE id = #{id}")
    UserAccount findById(@Param("id") long id);

    @Select("SELECT id, username, role, enabled, updated_at FROM users WHERE id = #{id} FOR UPDATE")
    UserAccount lockById(@Param("id") long id);

    @Select("SELECT id FROM users WHERE role = 'ADMIN' AND enabled = TRUE ORDER BY id FOR UPDATE")
    List<Long> lockEnabledAdmins();

    @Insert("INSERT INTO users (username, password, role) VALUES (#{username}, #{passwordHash}, 'USER')")
    void insert(@Param("username") String username, @Param("passwordHash") String passwordHash);

    @Update("""
            UPDATE users SET role = #{role}, enabled = #{enabled},
                password = COALESCE(#{passwordHash,jdbcType=VARCHAR}, password)
            WHERE id = #{id}
            """)
    void update(@Param("id") long id, @Param("role") String role, @Param("enabled") boolean enabled,
            @Param("passwordHash") String passwordHash);

    @Delete("DELETE FROM todos WHERE user_id = #{id}")
    void deleteTodos(@Param("id") long id);

    @Delete("DELETE FROM users WHERE id = #{id}")
    void deleteUser(@Param("id") long id);
}
