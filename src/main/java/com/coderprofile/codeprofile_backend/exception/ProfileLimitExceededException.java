package com.coderprofile.codeprofile_backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ProfileLimitExceededException extends RuntimeException {
    public ProfileLimitExceededException(String msg) {
        super(msg);
    }
}
