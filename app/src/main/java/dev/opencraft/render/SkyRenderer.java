package dev.opencraft.render;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Procedural sky: gradient by time of day, sun and moon discs, stars at night, and a water
 * tint while the camera is submerged. Drawn as one full screen quad before the world, so the
 * pass costs a single triangle pair regardless of render distance.
 */
public final class SkyRenderer {

    private static final String VERTEX_SOURCE =
            "attribute vec2 aPos;\n"
                    + "uniform vec3 uRight;\n"
                    + "uniform vec3 uUp;\n"
                    + "uniform vec3 uForward;\n"
                    + "uniform float uTanHalfFov;\n"
                    + "uniform float uAspect;\n"
                    + "varying vec3 vDir;\n"
                    + "void main() {\n"
                    + "  vDir = uForward\n"
                    + "    + uRight * (aPos.x * uTanHalfFov * uAspect)\n"
                    + "    + uUp * (aPos.y * uTanHalfFov);\n"
                    + "  gl_Position = vec4(aPos, 0.999, 1.0);\n"
                    + "}\n";

    private static final String FRAGMENT_SOURCE =
            // highp where the GPU has it, mediump elsewhere: asking for highp outright is refused
            // by GPUs without it, and mediump alone loses the precision the disc edges need.
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\n"
                    + "precision highp float;\n"
                    + "#else\n"
                    + "precision mediump float;\n"
                    + "#endif\n"
                    + "varying vec3 vDir;\n"
                    + "uniform vec3 uSkyTop;\n"
                    + "uniform vec3 uSkyHorizon;\n"
                    + "uniform vec3 uSunDir;\n"
                    + "uniform vec3 uSunColor;\n"
                    + "uniform float uStarStrength;\n"
                    + "uniform float uUnderwater;\n"
                    + "uniform vec3 uWaterColor;\n"
                    + "// Bounded hash: every step stays below 64, so the value a cell gets is the same\n"
                    + "// on a GPU with highp and on one with only mediump. sin() of a large argument\n"
                    + "// is what made the star field differ machine to machine.\n"
                    + "float hash(vec3 p) {\n"
                    + "  p = fract(p * 0.1031);\n"
                    + "  p += dot(p, p.yzx + 33.33);\n"
                    + "  return fract((p.x + p.y) * p.z);\n"
                    + "}\n"
                    + "void main() {\n"
                    + "  vec3 d = normalize(vDir);\n"
                    + "  float up = clamp(d.y, -1.0, 1.0);\n"
                    + "  vec3 color = mix(uSkyHorizon, uSkyTop, pow(clamp(up, 0.0, 1.0), 0.55));\n"
                    + "  vec3 sunDir = normalize(uSunDir);\n"
                    + "  vec3 reference = abs(sunDir.y) > 0.98 ? vec3(1.0, 0.0, 0.0)\n"
                    + "      : vec3(0.0, 1.0, 0.0);\n"
                    + "  vec3 sunRight = normalize(cross(sunDir, reference));\n"
                    + "  vec3 sunUp = cross(sunRight, sunDir);\n"
                    + "  float sunFacing = dot(d, sunDir);\n"
                    + "  // Divide only well inside the sun's hemisphere: a near zero facing turned the\n"
                    + "  // radial distance into noise, which drew discs away from the sun.\n"
                    + "  float sunRadial = sunFacing > 0.05\n"
                    + "      ? length(vec2(dot(d, sunRight), dot(d, sunUp))) / sunFacing : 99.0;\n"
                    + "  // Fade the discs out over the last few degrees above the horizon instead of\n"
                    + "  // switching them off: the hard step cut the sun into a half disc that popped.\n"
                    + "  float above = smoothstep(-0.06, 0.04, d.y);\n"
                    + "  float sunDisc = above * (1.0 - smoothstep(0.030, 0.042, sunRadial));\n"
                    + "  vec3 moonDir = -sunDir;\n"
                    + "  vec3 moonRight = normalize(cross(moonDir, reference));\n"
                    + "  vec3 moonUp = cross(moonRight, moonDir);\n"
                    + "  float moonFacing = dot(d, moonDir);\n"
                    + "  float moonRadial = moonFacing > 0.05\n"
                    + "      ? length(vec2(dot(d, moonRight), dot(d, moonUp))) / moonFacing : 99.0;\n"
                    + "  float moonDisc = above * (1.0 - smoothstep(0.030, 0.040, moonRadial));\n"
                    + "  color += uSunColor * sunDisc * 2.6;\n"
                    + "  color += uSunColor * pow(max(sunFacing, 0.0), 12.0) * 0.22 * above;\n"
                    + "  color += vec3(0.86, 0.9, 1.0) * moonDisc * 2.0;\n"
                    + "  float starFade = smoothstep(0.0, 0.08, d.y);\n"
                    + "  if (uStarStrength > 0.001 && starFade > 0.001) {\n"
                    + "    vec3 grid = floor(d * 240.0);\n"
                    + "    if (hash(grid) > 0.9982) color += vec3(uStarStrength * starFade);\n"
                    + "  }\n"
                    + "  color = mix(color, uWaterColor, uUnderwater);\n"
                    + "  gl_FragColor = vec4(color, 1.0);\n"
                    + "}\n";

    private int program;
    private int aPos;
    private int uRight;
    private int uUp;
    private int uForward;
    private int uTanHalfFov;
    private int uAspect;
    private int uSkyTop;
    private int uSkyHorizon;
    private int uSunDir;
    private int uSunColor;
    private int uStarStrength;
    private int uUnderwater;
    private int uWaterColor;

    private FloatBuffer quad;
    private float aspect = 1.75f;
    private final float[] skyTop = new float[3];
    private final float[] fog = new float[3];

    public void onSurfaceCreated() {
        int vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SOURCE);
        int fragment = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SOURCE);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vertex);
        GLES20.glAttachShader(program, fragment);
        GLES20.glLinkProgram(program);
        int[] status = new int[1];
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            throw new IllegalStateException("sky shader link failed: "
                    + GLES20.glGetProgramInfoLog(program));
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);

        aPos = GLES20.glGetAttribLocation(program, "aPos");
        uRight = GLES20.glGetUniformLocation(program, "uRight");
        uUp = GLES20.glGetUniformLocation(program, "uUp");
        uForward = GLES20.glGetUniformLocation(program, "uForward");
        uTanHalfFov = GLES20.glGetUniformLocation(program, "uTanHalfFov");
        uAspect = GLES20.glGetUniformLocation(program, "uAspect");
        uSkyTop = GLES20.glGetUniformLocation(program, "uSkyTop");
        uSkyHorizon = GLES20.glGetUniformLocation(program, "uSkyHorizon");
        uSunDir = GLES20.glGetUniformLocation(program, "uSunDir");
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor");
        uStarStrength = GLES20.glGetUniformLocation(program, "uStarStrength");
        uUnderwater = GLES20.glGetUniformLocation(program, "uUnderwater");
        uWaterColor = GLES20.glGetUniformLocation(program, "uWaterColor");

        float[] corners = {
                -1f, -1f, 1f, -1f, 1f, 1f,
                -1f, -1f, 1f, 1f, -1f, 1f
        };
        ByteBuffer bytes = ByteBuffer.allocateDirect(corners.length * 4).order(ByteOrder.nativeOrder());
        quad = bytes.asFloatBuffer();
        quad.put(corners);
        quad.flip();
    }

    public void setAspect(float value) {
        aspect = value;
    }

    /** Horizon colour of the current sky, used as the fog colour. */
    public float[] fogColor() {
        return fog;
    }

    public void draw(double timeOfDay, float yaw, float pitch, boolean underwater, int waterTint) {
        float angle = (float) (timeOfDay * Math.PI * 2.0);
        float sunX = (float) Math.cos(angle);
        float sunY = (float) Math.sin(angle);
        float sunHeight = sunY;

        float day = clamp01((sunHeight + 0.18f) / 0.34f);
        float sunset = clamp01(1f - Math.abs(sunHeight) / 0.28f) * (1f - Math.abs(day - 0.5f) * 2f);

        float topR = lerp(0.02f, 0.30f, day) + sunset * 0.05f;
        float topG = lerp(0.03f, 0.51f, day) + sunset * 0.02f;
        float topB = lerp(0.10f, 0.93f, day);
        float horizonR = lerp(0.05f, 0.66f, day) + sunset * 0.30f;
        float horizonG = lerp(0.06f, 0.80f, day) + sunset * 0.10f;
        float horizonB = lerp(0.16f, 0.99f, day) + sunset * 0.02f;

        skyTop[0] = topR;
        skyTop[1] = topG;
        skyTop[2] = topB;
        fog[0] = horizonR;
        fog[1] = horizonG;
        fog[2] = horizonB;

        float yawRad = (float) Math.toRadians(yaw);
        float pitchRad = (float) Math.toRadians(pitch);
        float cosPitch = (float) Math.cos(pitchRad);
        float forwardX = - (float) Math.sin(yawRad) * cosPitch;
        float forwardY = (float) Math.sin(pitchRad);
        float forwardZ = - (float) Math.cos(yawRad) * cosPitch;
        float rightX = (float) Math.cos(yawRad);
        float rightZ = - (float) Math.sin(yawRad);
        // up = right x forward
        float upX = 0f * forwardZ - rightZ * forwardY;
        float upY = rightZ * forwardX - rightX * forwardZ;
        float upZ = rightX * forwardY - 0f * forwardX;
        float upLength = (float) Math.sqrt(upX * upX + upY * upY + upZ * upZ);
        if (upLength < 1e-5f) upLength = 1f;
        upX /= upLength;
        upY /= upLength;
        upZ /= upLength;

        GLES20.glUseProgram(program);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);

        GLES20.glUniform3f(uRight, rightX, 0f, rightZ);
        GLES20.glUniform3f(uUp, upX, upY, upZ);
        GLES20.glUniform3f(uForward, forwardX, forwardY, forwardZ);
        GLES20.glUniform1f(uTanHalfFov, (float) Math.tan(Math.toRadians(35.0)));
        GLES20.glUniform1f(uAspect, aspect);
        GLES20.glUniform3f(uSkyTop, topR, topG, topB);
        GLES20.glUniform3f(uSkyHorizon, horizonR, horizonG, horizonB);
        GLES20.glUniform3f(uSunDir, sunX, sunY, 0.15f);
        GLES20.glUniform3f(uSunColor, 1.0f, 0.94f, 0.72f);
        GLES20.glUniform1f(uStarStrength, clamp01(-sunHeight * 2.2f) * 0.9f);
        GLES20.glUniform1f(uUnderwater, underwater ? 1f : 0f);
        GLES20.glUniform3f(uWaterColor,
                ((waterTint >> 16) & 0xFF) / 255f * 0.32f,
                ((waterTint >> 8) & 0xFF) / 255f * 0.36f,
                (waterTint & 0xFF) / 255f * 0.5f);

        quad.position(0);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 8, quad);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6);
        GLES20.glDisableVertexAttribArray(aPos);

        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : value > 1f ? 1f : value;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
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
            throw new IllegalStateException("sky shader compile failed: " + log);
        }
        return shader;
    }
}
