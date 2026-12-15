package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import lastai.sagalib.SagaLog;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * A blur for visuals (SagaLib 1.5, task #96, experimental): one GLSL 1.10 program that samples
 * the bound texture in a disk around each pixel (a golden-angle spiral of taps, alpha-weighted so
 * transparent pixels don't darken the edges of a figure), read straight from the image: no
 * off-screen buffer. Compiled once, on first use, on the render thread. Where shaders aren't
 * available or don't compile, it reports once and visuals are drawn sharp.
 */
final class BlurShader {
    private BlurShader() {}

    /** Taps per pixel: enough that a blur of a few pixels on a 2–3 × UI scale shows no grain. */
    static final int TAPS = 40;

    private static final String VERTEX =
            "void main() {\n"
            + "  gl_TexCoord[0] = gl_MultiTexCoord0;\n"
            + "  gl_FrontColor = gl_Color;\n"
            + "  gl_Position = ftransform();\n"
            + "}\n";

    private static final String FRAGMENT =
            "uniform sampler2D tex;\n"
            + "uniform vec2 radius;\n"   // the blur radius in texture coordinates (x, y)
            + "uniform vec4 bounds;\n"   // the image's area in texture coordinates, half a texel in
            + "void main() {\n"
            + "  vec2 uv = gl_TexCoord[0].st;\n"
            + "  vec4 acc = vec4(0.0);\n"
            + "  float wsum = 0.0;\n"
            + "  for (int i = 0; i < " + TAPS + "; i++) {\n"
            + "    float fi = float(i) + 0.5;\n"
            + "    float r = sqrt(fi / " + TAPS + ".0);\n"
            + "    float a = fi * 2.39996323;\n"
            + "    vec2 p = clamp(uv + vec2(cos(a), sin(a)) * r * radius, bounds.xy, bounds.zw);\n"
            + "    vec4 c = texture2D(tex, p);\n"
            + "    float w = 1.0 - 0.6 * r * r;\n"
            + "    acc += vec4(c.rgb * c.a, c.a) * w;\n"
            + "    wsum += w;\n"
            + "  }\n"
            + "  acc /= wsum;\n"
            + "  vec3 rgb = acc.a > 0.0001 ? acc.rgb / acc.a : vec3(0.0);\n"
            + "  gl_FragColor = vec4(rgb, acc.a) * gl_Color;\n"
            + "}\n";

    private static boolean tried, ok;
    private static int program, uTex, uRadius, uBounds;
    private static int previous;

    /** True when the shader can be used (compiles it the first time). */
    static boolean available() {
        if (tried) return ok;
        tried = true;
        try {
            if (!GLContext.getCapabilities().OpenGL20) {
                SagaLog.warn("visuals: this graphics driver has no OpenGL 2.0 shaders; blur and depth of field are drawn sharp");
                return ok = false;
            }
            int vs = compile(GL20.GL_VERTEX_SHADER, VERTEX);
            int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT);
            if (vs == 0 || fs == 0) return ok = false;
            program = GL20.glCreateProgram();
            GL20.glAttachShader(program, vs);
            GL20.glAttachShader(program, fs);
            GL20.glLinkProgram(program);
            if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
                SagaLog.warn("visuals: the blur shader didn't link (drawn sharp): " + GL20.glGetProgramInfoLog(program, 2000));
                return ok = false;
            }
            uTex = GL20.glGetUniformLocation(program, "tex");
            uRadius = GL20.glGetUniformLocation(program, "radius");
            uBounds = GL20.glGetUniformLocation(program, "bounds");
            ok = true;
            if (Global.getSettings().isDevMode()) SagaLog.info("visuals (dev): blur shader ready (" + TAPS + " taps)");
        } catch (Throwable t) {
            SagaLog.warn("visuals: the blur shader couldn't be set up (drawn sharp): " + t);
            ok = false;
        }
        return ok;
    }

    private static int compile(int type, String src) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            SagaLog.warn("visuals: the blur shader didn't compile (drawn sharp): " + GL20.glGetShaderInfoLog(s, 2000));
            return 0;
        }
        return s;
    }

    /**
     * Starts drawing blurred: {@code rx}, {@code ry} the radius and {@code bounds} {u0, v0, u1, v1}
     * the image's area, all in texture coordinates. Returns false (draw sharp) when the shader isn't
     * there. Pair with {@link #end}.
     */
    static boolean begin(float rx, float ry, float[] bounds) {
        if (!available()) return false;
        previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(program);
        GL20.glUniform1i(uTex, 0);
        GL20.glUniform2f(uRadius, rx, ry);
        GL20.glUniform4f(uBounds, bounds[0], bounds[1], bounds[2], bounds[3]);
        return true;
    }

    static void end() {
        GL20.glUseProgram(previous);
    }
}
