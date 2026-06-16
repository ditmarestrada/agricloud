package es.upv.ditmar.agricloud.telemetry.application.query;

import lombok.RequiredArgsConstructor;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.core.GenericTypeResolver;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class QueryBus {

    private final ApplicationContext context;

    @SuppressWarnings("unchecked")
    public <R> R dispatch(Query<R> query) {
        Map<String, QueryHandler> handlers = context.getBeansOfType(QueryHandler.class);

        QueryHandler<Query<R>, R> handler = handlers.values().stream()
                .filter(h -> {
                    Class<?> target = AopUtils.getTargetClass(h);
                    Class<?>[] generics = GenericTypeResolver.resolveTypeArguments(
                            target, QueryHandler.class);
                    return generics != null && generics[0].equals(query.getClass());
                })
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No handler found for query: " + query.getClass().getSimpleName()));

        return handler.handle(query);
    }
}