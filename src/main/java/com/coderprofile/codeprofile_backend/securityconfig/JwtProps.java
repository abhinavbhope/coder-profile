package com.coderprofile.codeprofile_backend.securityconfig;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.jwt")   // binds app.jwt.* from yml
public class JwtProps {
    private String secret;
    private long   expiration;
}