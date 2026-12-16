package com.ocworkdone.tools;

public record ToolDescriptor(
        String id,
        String displayName,
        String description,
        String category,
        String route,
        ToolAvailability availability) {
}
