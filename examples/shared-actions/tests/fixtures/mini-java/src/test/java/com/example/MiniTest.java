package com.example;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MiniTest {
  @Test
  void returnsGreeting() {
    assertEquals("hi", Mini.hello());
  }
}
