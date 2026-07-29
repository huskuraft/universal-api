package dev.huskuraft.universal.api.renderer;

public enum DepthTestFunction {
    GL_NEVER(0x200),
    GL_LESS(0x201),
    GL_EQUAL(0x202),
    GL_LEQUAL(0x203),
    GL_GREATER(0x204),
    GL_NOTEQUAL(0x205),
    GL_GEQUAL(0x206),
    GL_ALWAYS(0x207);

    private final int value;

    DepthTestFunction(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}

