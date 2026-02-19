package com.example;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String fullName;
    private String contactEmail;
    private String ageGroup;
    private Boolean isAdult;
}
