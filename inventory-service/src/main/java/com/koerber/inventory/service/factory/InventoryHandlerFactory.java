package com.koerber.inventory.service.factory;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory for creating/retrieving inventory handlers.
 * New handlers can be added by simply implementing InventoryHandler
 * and registering as a Spring component — they will be auto-discovered.
 */
@Component
public class InventoryHandlerFactory {

    private final Map<String, InventoryHandler> handlerMap;

    public InventoryHandlerFactory(List<InventoryHandler> handlers) {
        this.handlerMap = handlers.stream()
                .collect(Collectors.toMap(InventoryHandler::getType, Function.identity()));
    }

    /**
     * Returns the handler for the given type.
     * Falls back to DEFAULT if the requested type is not found.
     */
    public InventoryHandler getHandler(String type) {
        return handlerMap.getOrDefault(type, handlerMap.get("DEFAULT"));
    }

    /**
     * Returns the default handler.
     */
    public InventoryHandler getDefaultHandler() {
        return handlerMap.get("DEFAULT");
    }
}
