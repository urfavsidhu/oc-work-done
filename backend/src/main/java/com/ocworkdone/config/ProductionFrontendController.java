package com.ocworkdone.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the built React entry point for the application's browser route. */
@Controller
@Profile("release")
public class ProductionFrontendController {

    @GetMapping("/passport-photo")
    public String passportPhoto() {
        return "forward:/index.html";
    }
}
