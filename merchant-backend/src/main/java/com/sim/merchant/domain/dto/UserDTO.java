package com.sim.merchant.domain.dto;

import lombok.Data;

@Data
public class UserDTO {
    private Integer id;
    private String username;
    private String phone;
    private String signature;
    private String avatar;
    private boolean isFollowing;
}