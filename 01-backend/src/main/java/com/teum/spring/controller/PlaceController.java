package com.teum.spring.controller;

import com.teum.service.PlaceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PlaceController {
    private final PlaceService service;
    public PlaceController(PlaceService service) { this.service=service; }
    @GetMapping("/regions")
    public ResponseEntity<String> regions() { return ApiSupport.json(200,service.regions()); }
    @GetMapping("/regions/{sido}/subregions")
    public ResponseEntity<String> subregions(@PathVariable("sido") String sido) {
        return ApiSupport.json(200,service.subregions(sido));
    }
    @GetMapping("/places")
    public ResponseEntity<String> search(HttpServletRequest request) {
        return ApiSupport.json(200,service.search(request.getParameterMap()));
    }
    @GetMapping("/places/{contentId}")
    public ResponseEntity<String> detail(@PathVariable("contentId") String contentId) {
        return ApiSupport.json(200,service.detail(contentId));
    }
}
