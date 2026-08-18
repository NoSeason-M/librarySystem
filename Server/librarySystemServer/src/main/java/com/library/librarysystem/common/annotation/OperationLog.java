package com.library.librarysystem.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解 —— 标注在 Controller 写操作接口上，
 * 由 {@code OperationLogAspect} 切面自动记录操作人/IP/参数/耗时/结果。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
    /** 模块标识（与前端日志页筛选下拉一致，如 auth/book/borrow/reader/system/fine/category） */
    String module();

    /** 操作描述（中文，展示在日志页"操作"列） */
    String operation();
}
