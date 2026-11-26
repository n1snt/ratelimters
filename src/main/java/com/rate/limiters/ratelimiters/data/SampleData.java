package com.rate.limiters.ratelimiters.data;

import com.rate.limiters.ratelimiters.models.SampleModel;

import java.util.ArrayList;
import java.util.List;

public class SampleData {
    public static final List<SampleModel> ITEMS;

    static {
        List<SampleModel> items = new ArrayList<>(1000);
        for (int i = 0; i < 1000; i++) {
            items.add(new SampleModel(
                    String.valueOf(i),
                    "Sample " + i,
                    "/example",
                    java.sql.Date.valueOf("2026-11-26")
            ));
        }
        ITEMS = List.copyOf(items);
    }
}
