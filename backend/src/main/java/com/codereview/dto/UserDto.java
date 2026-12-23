package com.codereview.dto;

import com.codereview.entity.Role;
import lombok.*;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private String id;
    private String name;
    private String email;
    private Role role;
    private String bio;
    private Instant createdAt;
}
