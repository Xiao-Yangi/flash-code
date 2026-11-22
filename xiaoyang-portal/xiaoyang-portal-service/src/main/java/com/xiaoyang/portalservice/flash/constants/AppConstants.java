package com.xiaoyang.portalservice.flash.constants;

public class AppConstants {

    public final static String APP_DETAIL_CACHE_KEY = "app:detail:";

    /** 【修改点】应用详情缓存过期时间（秒）：加 TTL 兜底，防止脏缓存（如 previewUrl 为空）永久存在 */
    public final static long APP_DETAIL_CACHE_TTL_SECONDS = 600;
}
