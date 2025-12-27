package com.example.demo.common.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD) // 作用在方法上
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogOperation {
    String module();    // 模块名称
    String operation(); // 操作描述
}