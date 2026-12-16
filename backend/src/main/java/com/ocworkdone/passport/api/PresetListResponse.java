package com.ocworkdone.passport.api;

import java.util.List;

public record PresetListResponse(List<PhotoPresetDto> presets) {
    public PresetListResponse { presets = List.copyOf(presets); }
}
