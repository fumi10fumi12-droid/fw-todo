package com.example.todoapp;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TodoChangeMapper {

    @Insert("INSERT INTO todo_history (user_id, todo_id, operation) VALUES (#{userId}, #{todoId}, #{operation})")
    void insertHistory(@Param("userId") long userId, @Param("todoId") Long todoId,
            @Param("operation") String operation);

    @Insert("""
            INSERT INTO todo_audit_log (user_id, todo_id, operation, outcome)
            VALUES (#{userId}, #{todoId,jdbcType=BIGINT}, #{operation}, #{outcome})
            """)
    void insertAudit(@Param("userId") long userId, @Param("todoId") Long todoId,
            @Param("operation") String operation, @Param("outcome") String outcome);
}
