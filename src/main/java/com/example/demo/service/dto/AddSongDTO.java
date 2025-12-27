package com.example.demo.service.dto;

import lombok.Data;
import java.util.List;

@Data
public class AddSongDTO {
    private Long playlistId;
    private List<Long> songIds; // 🔥 改为 List，支持接收数组
}
