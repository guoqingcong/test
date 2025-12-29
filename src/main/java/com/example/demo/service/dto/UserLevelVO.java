package com.example.demo.service.dto;

import lombok.Data;

@Data
public class UserLevelVO {
    private Integer currentLevel;
    private String levelName;
    private Integer nextLevel;
    private Integer currentListenCount;
    private Integer nextLevelThreshold;
    private Integer songsNeeded;      // 还差多少首
    private Double progressPercentage; // 进度条百分比
}