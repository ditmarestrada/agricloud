package es.upv.ditmar.agricloud.telemetry.application.command;

import lombok.RequiredArgsConstructor;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.core.GenericTypeResolver;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class CommandBus {

    private final ApplicationContext context;

    @SuppressWarnings("unchecked")
    public <R> R dispatch(Command<R> command) {
        Map<String, CommandHandler> handlers = context.getBeansOfType(CommandHandler.class);

        CommandHandler<Command<R>, R> handler = handlers.values().stream()
                .filter(h -> {
                    Class<?> target = AopUtils.getTargetClass(h);
                    Class<?>[] generics = GenericTypeResolver.resolveTypeArguments(
                            target, CommandHandler.class);
                    return generics != null && generics[0].equals(command.getClass());
                })
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No handler found for command: " + command.getClass().getSimpleName()));

        return handler.handle(command);
    }
}