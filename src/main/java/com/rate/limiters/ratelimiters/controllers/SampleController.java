package com.rate.limiters.ratelimiters.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller("/api")
public class SampleController {

    @GetMapping("/tokenbucket")
    public void tokenBucket() {}

    @GetMapping("/leakybucket")
    public void leakyBucket() {}

    @GetMapping("/fixedwindow")
    public void fixedWindow() {}

    @GetMapping("/slidingwindow")
    public void slidingWindow() {}
}
