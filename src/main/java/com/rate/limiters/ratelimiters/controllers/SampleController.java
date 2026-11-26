package com.rate.limiters.ratelimiters.controllers;

import com.rate.limiters.ratelimiters.annotations.RateLimited;
import com.rate.limiters.ratelimiters.data.SampleData;
import com.rate.limiters.ratelimiters.models.RateLimitingMethod;
import com.rate.limiters.ratelimiters.models.SampleModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller()
@RequestMapping("/api")
public class SampleController {

    @RateLimited(limiter = RateLimitingMethod.TOKEN_BUCKET)
    @GetMapping("/tokenbucket")
    public ResponseEntity<List<SampleModel>> tokenBucket() {
        return ResponseEntity.status(HttpStatus.OK).body(SampleData.ITEMS);
    }

    @RateLimited(limiter = RateLimitingMethod.LEAKY_BUCKET)
    @GetMapping("/leakybucket")
    public ResponseEntity<List<SampleModel>> leakyBucket() {
        return ResponseEntity.status(HttpStatus.OK).body(SampleData.ITEMS);
    }

    @RateLimited(limiter = RateLimitingMethod.FIXED_WINDOW)
    @GetMapping("/fixedwindow")
    public ResponseEntity<List<SampleModel>> fixedWindow() {
        return ResponseEntity.status(HttpStatus.OK).body(SampleData.ITEMS);
    }

    @RateLimited(limiter = RateLimitingMethod.SLIDING_WINDOW)
    @GetMapping("/slidingwindow")
    public ResponseEntity<List<SampleModel>> slidingWindow() {
        return ResponseEntity.status(HttpStatus.OK).body(SampleData.ITEMS);
    }
}
