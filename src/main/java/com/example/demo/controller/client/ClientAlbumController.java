package com.example.demo.controller.client;

import com.example.demo.service.AlbumService;
import com.example.demo.service.dto.AlbumDetailVO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/album")
public class ClientAlbumController {

    @Autowired
    private AlbumService albumService;

    @GetMapping("/{id}")
    public Result<AlbumDetailVO> getAlbumDetail(@PathVariable Long id) {
        return Result.success(albumService.getAlbumDetail(id));
    }
}
