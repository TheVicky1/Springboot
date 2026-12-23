package edu.sst.volunteershifthub.controller;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.service.VolunteerShiftService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class VolunteerShiftController {

    private final VolunteerShiftService shiftService;

    public VolunteerShiftController(VolunteerShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @PostMapping
    public ResponseEntity<VolunteerShiftResponse> create(
            @Valid @RequestBody VolunteerShiftCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<VolunteerShiftResponse>> findAll() {
        return ResponseEntity.ok(shiftService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(shiftService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> replace(
            @PathVariable Long id,
            @Valid @RequestBody VolunteerShiftReplaceRequest request) {
        return ResponseEntity.ok(shiftService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VolunteerShiftResponse> patch(
            @PathVariable Long id,
            @Valid @RequestBody VolunteerShiftPatchRequest request) {
        return ResponseEntity.ok(shiftService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<VolunteerShiftResponse>> searchByTag(@RequestParam String tag) {
        return ResponseEntity.ok(shiftService.searchByTag(tag));
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<List<VolunteerShiftResponse>> findByOwnerId(@PathVariable Long ownerId) {
        return ResponseEntity.ok(shiftService.findByOwnerId(ownerId));
    }
}
