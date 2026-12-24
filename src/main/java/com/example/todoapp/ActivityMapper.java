package com.example.todoapp;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ActivityMapper {
    int insert(Activity activity);
    List<Activity> findRecent(@Param("userId") long userId, @Param("actionType") String actionType);
}
