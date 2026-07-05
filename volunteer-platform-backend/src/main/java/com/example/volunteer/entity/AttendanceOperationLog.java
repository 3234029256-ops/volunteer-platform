package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("attendance_operation_log")
public class AttendanceOperationLog {
    private Long id;
    private Long operatorId;
    private String operatorRole;
    private Long activityId;
    private Long studentId;
    private String operationType;
    private String beforeData;
    private String afterData;
    private LocalDateTime createTime;
}
