package com.vibelink.dto;

import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfileDto {
    private String id;
    private String displayName;
    private String email;
    private String imageUrl;
    private Integer followers;
}
