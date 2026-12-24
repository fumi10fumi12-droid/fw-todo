package com.example.todoapp.persistence;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.example.todoapp.Priority;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

@MappedTypes(Priority.class)
public class PriorityTypeHandler extends BaseTypeHandler<Priority> {

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Priority priority, JdbcType jdbcType)
            throws SQLException {
        statement.setInt(index, priority.getCode());
    }

    @Override
    public Priority getNullableResult(ResultSet resultSet, String columnName) throws SQLException {
        return Priority.fromCode(resultSet.getInt(columnName));
    }

    @Override
    public Priority getNullableResult(ResultSet resultSet, int columnIndex) throws SQLException {
        return Priority.fromCode(resultSet.getInt(columnIndex));
    }

    @Override
    public Priority getNullableResult(CallableStatement statement, int columnIndex) throws SQLException {
        return Priority.fromCode(statement.getInt(columnIndex));
    }
}
