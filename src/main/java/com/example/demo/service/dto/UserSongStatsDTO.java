package com.example.demo.service.dto;

import lombok.Data;

@Data
public class UserSongStatsDTO {
    private Long songId;
    private Integer playCount;
}
