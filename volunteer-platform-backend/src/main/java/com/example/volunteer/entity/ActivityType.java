package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("activity_type")
public class ActivityType {
    private Long id;
    private String typeName;
}
