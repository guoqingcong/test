package com.example.demo.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReportMapper extends BaseMapper<Report> {

    @Select("SELECT DATE_FORMAT(create_time, '%m-%d') as day, COUNT(*) as count\n" +
            "    FROM sys_report\n" +
            "    WHERE create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)\n" +
            "    GROUP BY day\n" +
            "    ORDER BY day ASC")
    List<Map<String, Object>> selectLast7DaysTrend();
}