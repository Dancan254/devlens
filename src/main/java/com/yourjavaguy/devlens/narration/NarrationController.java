package com.yourjavaguy.devlens.narration;

import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yourjavaguy.devlens.narration.dto.NarrationResponse;

@RestController
@RequestMapping("/api/v1/analyses/{id}/narration")
class NarrationController {

    private final NarrationService narrationService;

    NarrationController(NarrationService narrationService) {
        this.narrationService = narrationService;
    }

    @PostMapping
    ResponseEntity<NarrationResponse> narrate(@PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean audio) {
        return ResponseEntity.ok(narrationService.narrate(id, audio));
    }

    @GetMapping
    ResponseEntity<NarrationResponse> find(@PathVariable UUID id) {
        return ResponseEntity.ok(narrationService.find(id));
    }

    @GetMapping("/audio")
    ResponseEntity<byte[]> audio(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header("Content-Disposition", ContentDisposition.inline()
                        .filename(id + ".mp3").build().toString())
                .body(narrationService.readAudio(id));
    }
}
