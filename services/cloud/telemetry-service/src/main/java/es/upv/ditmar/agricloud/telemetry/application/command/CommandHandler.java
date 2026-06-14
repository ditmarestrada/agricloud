package es.upv.ditmar.agricloud.telemetry.application.command;

public interface CommandHandler<C extends Command<R>, R> {
    R handle(C command);
}
