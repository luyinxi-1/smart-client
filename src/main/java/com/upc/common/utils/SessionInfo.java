package com.upc.common.utils;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class SessionInfo {

    private String token;

    private Long id;
}
