package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("activity")
public class Activity {
    private Long id;
    private String title;
    private Long typeId;
    private Long organizerId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private LocalDateTime checkinStartTime;
    private LocalDateTime checkinEndTime;
    private LocalDateTime checkoutStartTime;
    private LocalDateTime checkoutEndTime;
    private String qrcodeToken;
    private Integer recruitNumber;
    private Integer currentNumber;
    private String description;
    private String requirement;
    private String coverImage;
    private String skillRequired;
    private String status;
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
