package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("feedback")
public class Feedback {
    private Long id;
    private Long activityId;
    private Long studentId;
    private Integer score;
    private String content;
    private LocalDateTime createTime;
}
