package com.example.appsuivienutritionnelfitness;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    @GetMapping("/")
    public String accueil() {
        return "Application Suivie Nutritionnelle Fitness fonctionne !";
    }
}