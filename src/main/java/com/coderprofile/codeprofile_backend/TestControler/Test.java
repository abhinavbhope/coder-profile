package com.coderprofile.codeprofile_backend.TestControler;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Test {
    @GetMapping("/test")
    public String test() {
        return "🚀 Career Platform API is working!";
    }
}
