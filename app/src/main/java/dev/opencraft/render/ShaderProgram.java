package dev.opencraft.render;

import android.opengl.GLES20;

import java.util.ArrayList;
import java.util.List;

/**
 * The world shader: textured, biome-tinted, fogged, with a day/night light factor and an
 * alpha test so the same program serves the opaque pass and the transparent liquid pass.
 */
public final class ShaderProgram {

    private static final String VERTEX_SOURCE =
            "uniform mat4 uMvp;\n"
                    + "uniform vec3 uCamPos;\n"
                    + "attribute vec3 aPos;\n"
                    + "attribute vec2 aUv;\n"
                    + "attribute float aSky;\n"
                    + "attribute float aBlock;\n"
                    + "attribute vec3 aTint;\n"
                    + "varying vec2 vUv;\n"
                    + "varying float vSky;\n"
                    + "varying float vBlock;\n"
                    + "varying vec3 vTint;\n"
                    + "varying float vDistance;\n"
                    + "void main() {\n"
                    + "  vUv = aUv;\n"
                    + "  vSky = aSky;\n"
                    + "  vBlock = aBlock;\n"
                    + "  vTint = aTint;\n"
                    + "  vDistance = distance(aPos, uCamPos);\n"
                    + "  gl_Position = uMvp * vec4(aPos, 1.0);\n"
                    + "}\n";

    private static final String FRAGMENT_SOURCE =
            "precision mediump float;\n"
                    + "uniform sampler2D uTex;\n"
                    + "uniform float uDayLight;\n"
                    + "uniform vec3 uFogColor;\n"
                    + "uniform float uFogStart;\n"
                    + "uniform float uFogEnd;\n"
                    + "uniform float uAlpha;\n"
                    + "uniform float uAlphaTest;\n"
                    + "varying vec2 vUv;\n"
                    + "varying float vSky;\n"
                    + "varying float vBlock;\n"
                    + "varying vec3 vTint;\n"
                    + "varying float vDistance;\n"
                    + "void main() {\n"
                    + "  vec4 texel = texture2D(uTex, vUv);\n"
                    + "  if (texel.a < uAlphaTest) discard;\n"
                    + "  float raw = clamp(max(vSky * uDayLight, vBlock), 0.0, 1.0);\n"
                    + "  // Minecraft's light curve: a squared term steepens the dark end so a cave wall\n"
                    + "  // and a shadowed face stay apart, and a small ambient floor keeps the darkest\n"
                    + "  // block a dim colour instead of a flat black silhouette. The old flat 0.05 floor\n"
                    + "  // on the light itself collapsed every level below it into one grey.\n"
                    + "  float lit = mix(raw * raw, raw, 0.65);\n"
                    + "  float light = 0.06 + 0.94 * lit;\n"
                    + "  vec3 color = texel.rgb * vTint * light;\n"
                    + "  float fog = clamp((vDistance - uFogStart) / max(1.0, uFogEnd - uFogStart), 0.0, 1.0);\n"
                    + "  color = mix(color, uFogColor, fog);\n"
                    + "  gl_FragColor = vec4(color, texel.a * uAlpha);\n"
                    + "}\n";

    private final int program;
    public final int aPos;
    public final int aUv;
    public final int aSky;
    public final int aBlock;
    public final int aTint;
    public final int uMvp;
    public final int uTex;
    public final int uCamPos;
    public final int uDayLight;
    public final int uFogColor;
    public final int uFogStart;
    public final int uFogEnd;
    public final int uAlpha;
    public final int uAlphaTest;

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
            throw new IllegalStateException("world shader link failed: " + log);
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);

        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aUv = GLES20.glGetAttribLocation(program, "aUv");
        aSky = GLES20.glGetAttribLocation(program, "aSky");
        aBlock = GLES20.glGetAttribLocation(program, "aBlock");
        aTint = GLES20.glGetAttribLocation(program, "aTint");
        uMvp = GLES20.glGetUniformLocation(program, "uMvp");
        uTex = GLES20.glGetUniformLocation(program, "uTex");
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos");
        uDayLight = GLES20.glGetUniformLocation(program, "uDayLight");
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor");
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart");
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd");
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha");
        uAlphaTest = GLES20.glGetUniformLocation(program, "uAlphaTest");

        // A negative location means the attribute is not active in the linked program, and passing
        // it to glEnableVertexAttribArray or glVertexAttribPointer is invalid. Report the name
        // instead of submitting a draw that can never produce geometry.
        List<String> missing = new ArrayList<>();
        if (aPos < 0) missing.add("aPos");
        if (aUv < 0) missing.add("aUv");
        if (aSky < 0) missing.add("aSky");
        if (aBlock < 0) missing.add("aBlock");
        if (aTint < 0) missing.add("aTint");
        if (uMvp < 0) missing.add("uMvp");
        if (uTex < 0) missing.add("uTex");
        if (!missing.isEmpty()) {
            GLES20.glDeleteProgram(program);
            throw new IllegalStateException("world shader is missing " + missing);
        }
    }

    public void use() {
        GLES20.glUseProgram(program);
    }

    public void setMvp(float[] matrix) {
        GLES20.glUniformMatrix4fv(uMvp, 1, false, matrix, 0);
    }

    public void setCamera(float x, float y, float z) {
        GLES20.glUniform3f(uCamPos, x, y, z);
    }

    public void setDayLight(float value) {
        GLES20.glUniform1f(uDayLight, value);
    }

    public void setFog(float r, float g, float b, float start, float end) {
        GLES20.glUniform3f(uFogColor, r, g, b);
        GLES20.glUniform1f(uFogStart, start);
        GLES20.glUniform1f(uFogEnd, end);
    }

    public void setAlpha(float alpha, float alphaTest) {
        GLES20.glUniform1f(uAlpha, alpha);
        GLES20.glUniform1f(uAlphaTest, alphaTest);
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
            throw new IllegalStateException("world shader compile failed: " + log);
        }
        return shader;
    }
}
