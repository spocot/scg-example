package com.example;

import java.util.function.Function;

import org.springframework.stereotype.Component;

@Component("userCustomMapper")
public class UserCustomMapper implements Function<UserRequest, UserResponse> {

    @Override
    public UserResponse apply(UserRequest request) {
        UserResponse response = new UserResponse();
        response.setFullName(request.getFirstName() + " " + request.getLastName());
        response.setContactEmail(request.getEmail());
        
        if (request.getAge() != null) {
            response.setIsAdult(request.getAge() >= 18);
            response.setAgeGroup(determineAgeGroup(request.getAge()));
        } else {
            response.setIsAdult(false);
            response.setAgeGroup("unknown");
        }
        
        return response;
    }

    private String determineAgeGroup(int age) {
        if (age < 13) return "child";
        if (age < 18) return "teen";
        if (age < 65) return "adult";
        return "senior";
    }
}
