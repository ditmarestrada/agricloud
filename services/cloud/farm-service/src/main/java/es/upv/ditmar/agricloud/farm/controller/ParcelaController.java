package es.upv.ditmar.agricloud.farm.controller;

import es.upv.ditmar.agricloud.farm.dto.ParcelaRequest;
import es.upv.ditmar.agricloud.farm.dto.ParcelaResponse;
import es.upv.ditmar.agricloud.farm.service.ParcelaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farms/{fincaId}/parcelas")
@RequiredArgsConstructor
public class ParcelaController {

    private final ParcelaService parcelaService;

    @PostMapping
    public ResponseEntity<ParcelaResponse> create(@PathVariable String fincaId,
                                                  @Valid @RequestBody ParcelaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(parcelaService.create(fincaId, request));
    }

    @GetMapping
    public ResponseEntity<List<ParcelaResponse>> findAll(@PathVariable String fincaId) {
        return ResponseEntity.ok(parcelaService.findAll(fincaId));
    }

    @GetMapping("/{parcelaId}")
    public ResponseEntity<ParcelaResponse> findById(@PathVariable String fincaId,
                                                    @PathVariable String parcelaId) {
        return ResponseEntity.ok(parcelaService.findById(fincaId, parcelaId));
    }

    @PutMapping("/{parcelaId}")
    public ResponseEntity<ParcelaResponse> update(@PathVariable String fincaId,
                                                  @PathVariable String parcelaId,
                                                  @Valid @RequestBody ParcelaRequest request) {
        return ResponseEntity.ok(parcelaService.update(fincaId, parcelaId, request));
    }

    @DeleteMapping("/{parcelaId}")
    public ResponseEntity<Void> delete(@PathVariable String fincaId,
                                       @PathVariable String parcelaId) {
        parcelaService.delete(fincaId, parcelaId);
        return ResponseEntity.noContent().build();
    }
}