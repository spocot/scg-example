package com.example;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.stereotype.Component;

@Component("testMapper")
public class TestMapper implements Function<TestDTO, TestResponse> {

    @Override
    public TestResponse apply(TestDTO t) {
        TestResponse response = new TestResponse();
        List<Character> characters = new ArrayList<>();

        // Add logic to transform TestDTO to TestResponse
        for (char c : t.getTest().toCharArray()) {
            characters.add(c);
        }
        response.setCharacters(characters);

        return response;
    }
}
