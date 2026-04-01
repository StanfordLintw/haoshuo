package com.hdlab.haoshuo.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Agent {

    /** Agent 識別碼，如 "linda"、"大史" */
    private String id;

    /** 顯示名稱 */
    private String name;

    /** 角色描述，如 "PM Agent"、"CTO / Backend" */
    private String role;

    /** 頭像 URL */
    private String avatarUrl;

    /** 是否在線 */
    @Builder.Default
    private boolean isOnline = false;
}
