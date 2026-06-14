package es.upv.ditmar.agricloud.telemetry.application.query;

public interface QueryHandler<Q extends Query<R>, R> {
    R handle(Q query);
}
