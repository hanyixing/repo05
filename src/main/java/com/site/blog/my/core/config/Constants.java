package com.site.blog.my.core.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 应用常量配置，支持通过 application.yml 或环境变量配置上传路径。
 */
@Component
public class Constants {

    @Value("${app.upload.path:/opt/deploy/upload/}")
    private String fileUploadDic;

    /**
     * 获取配置的上传目录路径（可通过环境配置覆盖）。
     */
    public String getFileUploadDic() {
        return fileUploadDic;
    }

    /**
     * @deprecated 使用 {@link #getFileUploadDic()} 替代，保留兼容旧代码。
     */
    @Deprecated
    public final static String FILE_UPLOAD_DIC = "/opt/deploy/upload/";
}
