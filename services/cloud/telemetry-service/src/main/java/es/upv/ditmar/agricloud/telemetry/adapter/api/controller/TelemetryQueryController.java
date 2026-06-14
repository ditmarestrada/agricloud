package es.upv.ditmar.agricloud.telemetry.adapter.api.controller;

import es.upv.ditmar.agricloud.telemetry.adapter.api.config.TenantContext;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.request.HistoricoRequest;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.HistoricoResponse;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.ResumenParcelaResponse;
import es.upv.ditmar.agricloud.telemetry.adapter.api.dto.response.UltimoValorResponse;
import es.upv.ditmar.agricloud.telemetry.adapter.api.mapper.TelemetryApiMapper;
import es.upv.ditmar.agricloud.telemetry.application.dto.HistoricoDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.ResumenParcelaDto;
import es.upv.ditmar.agricloud.telemetry.application.dto.UltimoValorDto;
import es.upv.ditmar.agricloud.telemetry.application.query.historico.GetHistoricoQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.resumen.GetResumenParcelaQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.ultimovalor.GetUltimoValorQuery;
import es.upv.ditmar.agricloud.telemetry.application.query.QueryBus;
import es.upv.ditmar.agricloud.telemetry.domain.model.TipoLectura;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/telemetry")
@RequiredArgsConstructor
public class TelemetryQueryController {

    private final QueryBus queryBus;
    private final TelemetryApiMapper apiMapper;

    @GetMapping("/{deviceId}/ultimo-valor")
    public ResponseEntity<UltimoValorResponse> getUltimoValor(
            @PathVariable String deviceId,
            @RequestParam(required = false) TipoLectura tipo) {

        String tenantId = TenantContext.getTenantId();
        Optional<UltimoValorDto> result = queryBus.dispatch(
                new GetUltimoValorQuery(tenantId, deviceId, tipo));

        return result
                .map(apiMapper::toUltimoValorResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{deviceId}/historico")
    public ResponseEntity<HistoricoResponse> getHistorico(
            @PathVariable String deviceId,
            @Valid HistoricoRequest request) {

        String tenantId = TenantContext.getTenantId();
        HistoricoDto dto = queryBus.dispatch(new GetHistoricoQuery(
                tenantId, deviceId, request.getTipo(),
                request.getDesde(), request.getHasta(), request.getLimite()));

        return ResponseEntity.ok(apiMapper.toHistoricoResponse(dto));
    }

    @GetMapping("/parcela/{parcelaId}/resumen")
    public ResponseEntity<ResumenParcelaResponse> getResumenParcela(
            @PathVariable String parcelaId) {

        String tenantId = TenantContext.getTenantId();
        ResumenParcelaDto dto = queryBus.dispatch(
                new GetResumenParcelaQuery(tenantId, parcelaId));

        return ResponseEntity.ok(apiMapper.toResumenParcelaResponse(dto));
    }
}
