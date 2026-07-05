package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("signup")
public class Signup {
    private Long id;
    private Long activityId;
    private Long studentId;
    private String auditStatus;
    private String auditRemark;
    private LocalDateTime createTime;
    private LocalDateTime auditTime;
}
