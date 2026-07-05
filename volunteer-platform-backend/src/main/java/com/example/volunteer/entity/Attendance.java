package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("attendance")
public class Attendance {
    private Long id;
    private Long signupId;
    private Long activityId;
    private Long studentId;
    private LocalDateTime checkinTime;
    private LocalDateTime checkoutTime;
    private String checkinStatus;
    private String checkoutStatus;
    private Integer serviceMinutes;
    private BigDecimal serviceHours;
    private String checkinPhotoUrl;
    private String checkoutPhotoUrl;
    private BigDecimal checkinLng;
    private BigDecimal checkinLat;
    private BigDecimal checkoutLng;
    private BigDecimal checkoutLat;
    private String checkinMethod;
    private String checkoutMethod;
    private String confirmStatus;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
