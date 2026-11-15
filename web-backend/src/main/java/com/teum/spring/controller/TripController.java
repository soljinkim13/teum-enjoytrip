package com.teum.spring.controller;

import com.teum.model.Trip;
import com.teum.service.TripService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService trips;
    public TripController(TripService trips) { this.trips=trips; }
    @GetMapping
    public ResponseEntity<String> list(HttpServletRequest req) {
        return ApiSupport.json(200,trips.list(ApiSupport.owner(req)).stream().map(Trip::publicData).toList());
    }
    @PostMapping
    public ResponseEntity<String> create(HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);
        return ApiSupport.json(201,trips.create(ApiSupport.owner(req),ApiSupport.body(req)).publicData());
    }
    @GetMapping("/{id}")
    public ResponseEntity<String> detail(@PathVariable("id") String id,HttpServletRequest req) {
        return ApiSupport.json(200,trips.get(ApiSupport.owner(req),id).publicData());
    }
    @PatchMapping("/{id}")
    public ResponseEntity<String> update(@PathVariable("id") String id,HttpServletRequest req) throws IOException {
        ApiSupport.requireCsrf(req);
        return ApiSupport.json(200,trips.update(ApiSupport.owner(req),id,ApiSupport.body(req)).publicData());
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(@PathVariable("id") String id,HttpServletRequest req) {
        ApiSupport.requireCsrf(req);trips.delete(ApiSupport.owner(req),id);
        return ApiSupport.json(200,Map.of("ok",true));
    }
}
