package es.upv.ditmar.agricloud.farm.controller;

import es.upv.ditmar.agricloud.farm.dto.FincaRequest;
import es.upv.ditmar.agricloud.farm.dto.FincaResponse;
import es.upv.ditmar.agricloud.farm.service.FincaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farms")
@RequiredArgsConstructor
public class FincaController {

    private final FincaService fincaService;

    @PostMapping
    public ResponseEntity<FincaResponse> create(@Valid @RequestBody FincaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fincaService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<FincaResponse>> findAll() {
        return ResponseEntity.ok(fincaService.findAll());
    }

    @GetMapping("/{fincaId}")
    public ResponseEntity<FincaResponse> findById(@PathVariable String fincaId) {
        return ResponseEntity.ok(fincaService.findById(fincaId));
    }

    @PutMapping("/{fincaId}")
    public ResponseEntity<FincaResponse> update(@PathVariable String fincaId,
                                                @Valid @RequestBody FincaRequest request) {
        return ResponseEntity.ok(fincaService.update(fincaId, request));
    }

    @DeleteMapping("/{fincaId}")
    public ResponseEntity<Void> delete(@PathVariable String fincaId) {
        fincaService.delete(fincaId);
        return ResponseEntity.noContent().build();
    }
}