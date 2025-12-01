package dev.huskuraft.universal.api.renderer;

import java.util.Map;
import java.util.Set;

public record ShaderDefines(Map<String, String> values, Set<String> flags) {
}

