package com.winery.exception;

import java.util.Date;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ErrorDetails {

    private Date time;
    private String message;
    private Map<String, String> fieldErrors;

    public ErrorDetails(Date time, String message) {
        this.time = time;
        this.message = message;
    }
}
