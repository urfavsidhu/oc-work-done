package com.ocworkdone.passport.api;

import java.util.List;

public record AutoProcessManifest(String status, int photoWidthPixels, int photoHeightPixels,
                                  int sheetWidthPixels, int sheetHeightPixels, int quantity,
                                  CropBoundsResponse cropBounds, List<String> warnings) { }
