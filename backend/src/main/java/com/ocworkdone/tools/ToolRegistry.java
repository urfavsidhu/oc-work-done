package com.ocworkdone.tools;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class ToolRegistry {
    private final List<ToolDescriptor> tools;

    public ToolRegistry(List<ToolDescriptorProvider> providers) {
        Map<String, ToolDescriptor> toolsById = providers.stream()
                .map(ToolDescriptorProvider::descriptor)
                .collect(Collectors.toUnmodifiableMap(ToolDescriptor::id, Function.identity()));
        this.tools = toolsById.values().stream()
                .sorted(Comparator.comparing(ToolDescriptor::id))
                .toList();
    }

    public List<ToolDescriptor> availableTools() {
        return tools;
    }
}
