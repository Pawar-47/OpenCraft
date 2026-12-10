package dev.opencraft.render;

import android.opengl.GLES20;

/** A minimal GLES2 program: position, atlas UV and per-face light level. */
public final class ShaderProgram {

    private static final String VERTEX_SOURCE =
            "uniform mat4 uMvp;\n"
                    + "attribute vec3 aPos;\n"
                    + "attribute vec2 aUv;\n"
                    + "attribute float aLight;\n"
                    + "varying vec2 vUv;\n"
                    + "varying float vLight;\n"
                    + "void main() {\n"
                    + "  vUv = aUv;\n"
                    + "  vLight = aLight;\n"
                    + "  gl_Position = uMvp * vec4(aPos, 1.0);\n"
                    + "}\n";

    private static final String FRAGMENT_SOURCE =
            "precision mediump float;\n"
                    + "uniform sampler2D uTex;\n"
                    + "varying vec2 vUv;\n"
                    + "varying float vLight;\n"
                    + "void main() {\n"
                    + "  vec4 texel = texture2D(uTex, vUv);\n"
                    + "  if (texel.a < 0.5) discard;\n"
                    + "  gl_FragColor = vec4(texel.rgb * vLight, 1.0);\n"
                    + "}\n";

    public final int program;
    public final int aPos;
    public final int aUv;
    public final int aLight;
    public final int uMvp;
    public final int uTex;

    public ShaderProgram() {
        int vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SOURCE);
        int fragment = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SOURCE);

        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vertex);
        GLES20.glAttachShader(program, fragment);
        GLES20.glLinkProgram(program);

        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(program);
            GLES20.glDeleteProgram(program);
            throw new IllegalStateException("shader link failed: " + log);
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);

        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aUv = GLES20.glGetAttribLocation(program, "aUv");
        aLight = GLES20.glGetAttribLocation(program, "aLight");
        uMvp = GLES20.glGetUniformLocation(program, "uMvp");
        uTex = GLES20.glGetUniformLocation(program, "uTex");
    }

    public void use() {
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aUv);
        GLES20.glEnableVertexAttribArray(aLight);
    }

    public void setMvp(float[] matrix) {
        GLES20.glUniformMatrix4fv(uMvp, 1, false, matrix, 0);
    }

    private static int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new IllegalStateException("shader compile failed: " + log);
        }
        return shader;
    }
}
