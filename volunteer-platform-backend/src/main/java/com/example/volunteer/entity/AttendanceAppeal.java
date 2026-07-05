package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("attendance_appeal")
public class AttendanceAppeal {
    private Long id;
    private Long attendanceId;
    private Long activityId;
    private Long studentId;
    private String appealType;
    private String reason;
    private String evidenceUrl;
    private LocalDateTime requestedCheckinTime;
    private LocalDateTime requestedCheckoutTime;
    private String status;
    private Long reviewerId;
    private String reviewComment;
    private LocalDateTime createTime;
    private LocalDateTime reviewTime;
}
