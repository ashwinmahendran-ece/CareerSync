package com.placement.tracker.config;

import com.placement.tracker.util.InputSanitizer;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.beans.PropertyEditorSupport;

/**
 * Sanitizes query parameters, form parameters, and path variables bound to String.
 */
@RestControllerAdvice
public class GlobalInputSanitizerAdvice {

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(text == null ? null : InputSanitizer.sanitize(text));
            }
        });
    }
}
