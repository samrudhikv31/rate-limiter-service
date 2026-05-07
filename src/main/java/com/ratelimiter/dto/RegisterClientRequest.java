package com.ratelimiter.dto;

import lombok.Data;

@Data
public class RegisterClientRequest {
    private String name;
    private String email;
    private String password;
}