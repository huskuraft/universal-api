package dev.huskuraft.universal.api.renderer;

// geometry drawn once by Renderer#bakeMesh, drawn again by Renderer#renderMesh under the current pose
public interface Mesh extends AutoCloseable {

    @Override
    void close();

}
