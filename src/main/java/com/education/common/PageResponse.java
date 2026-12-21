package com.education.common;

import java.util.List;

/**
 * 统一分页响应结构。
 *
 * @param list     当前页数据
 * @param total    总记录数
 * @param page     当前页码（从 1 开始）
 * @param pageSize 每页条数
 * @param <T>      数据类型
 */
public record PageResponse<T>(List<T> list, long total, long page, long pageSize) {
}
