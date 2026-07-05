package com.example.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    private Long id;
    private String username;
    private String password;
    private String realName;
    private String phone;
    private String college;
    private String major;
    private String role;
    private String skillTags;
    private String aiRecommendedTypeIds;
    private String registerMode;
    private String aiProfileSummary;
    private Integer status;
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
