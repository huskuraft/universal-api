package dev.huskuraft.universal.api.renderer;

public enum UniformType {
    INT(1, "int"),
    IVEC3(3, "ivec3"),
    FLOAT(1, "float"),
    VEC2(2, "vec2"),
    VEC3(3, "vec3"),
    VEC4(4, "vec4"),
    MATRIX4X4(16, "matrix4x4");

    final int count;
    final String name;

    UniformType(int count, String name) {
        this.count = count;
        this.name = name;
    }

    public boolean isIntStorage() {
        return this == INT || this == IVEC3;
    }
}

