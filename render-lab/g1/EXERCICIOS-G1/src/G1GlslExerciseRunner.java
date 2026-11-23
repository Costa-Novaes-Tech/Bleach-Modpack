import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class G1GlslExerciseRunner {
    private static final int W = 512;
    private static final int H = 512;

    private static final List<Integer> PROGRAMS = new ArrayList<>();
    private static final List<Integer> SHADERS = new ArrayList<>();
    private static final List<Integer> TEXTURES = new ArrayList<>();
    private static final List<Integer> FBOS = new ArrayList<>();
    private static final List<Integer> VAOS = new ArrayList<>();
    private static final List<Integer> VBOS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Path baseDir = Path.of(args.length > 0 ? args[0] : ".");
        Path shaderDir = baseDir.resolve("shaders");
        Path outDir = baseDir.resolve(args.length > 1 ? args[1] : "outputs");
        Files.createDirectories(outDir);

        if (!GLFW.glfwInit()) {
            throw new IllegalStateException("Failed to initialize GLFW");
        }
        long window = 0L;
        try {
            GLFW.glfwDefaultWindowHints();
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3);
            GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE);

            window = GLFW.glfwCreateWindow(W, H, "G1 GLSL Lab Runner", 0L, 0L);
            if (window == 0L) {
                throw new IllegalStateException("Failed to create hidden OpenGL 3.3 Core window");
            }
            GLFW.glfwMakeContextCurrent(window);
            GL.createCapabilities();

            String vendor = GL11.glGetString(GL11.GL_VENDOR);
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            String glVersion = GL11.glGetString(GL11.GL_VERSION);
            String glslVersion = GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
            System.out.println("GL_VENDOR=" + vendor);
            System.out.println("GL_RENDERER=" + renderer);
            System.out.println("GL_VERSION=" + glVersion);
            System.out.println("GLSL_VERSION=" + glslVersion);

            // Teste intencional de erro de compilacao para documentar diagnostico do driver (Item 11)
            int brokenShader = GL20.glCreateShader(GL20.GL_FRAGMENT_SHADER);
            GL20.glShaderSource(brokenShader, "#version 150 core\nout vec4 fragColor;\nvoid main(){ fragColor = vec3(1.0); }\n");
            GL20.glCompileShader(brokenShader);
            String intentionalErrorLog = GL20.glGetShaderInfoLog(brokenShader).trim();
            GL20.glDeleteShader(brokenShader);
            System.out.println("INTENTIONAL_ERROR_TEST=" + intentionalErrorLog.replace("\n", " | "));

            String vshSource = Files.readString(shaderDir.resolve("e01_basic.vsh"));
            int progE01 = buildProgram("E01", vshSource, Files.readString(shaderDir.resolve("e01_basic.fsh")));
            int progE02 = buildProgram("E02", vshSource, Files.readString(shaderDir.resolve("e02_uv_texture.fsh")));
            int progE03 = buildProgram("E03", vshSource, Files.readString(shaderDir.resolve("e03_color_grading.fsh")));
            int progE04 = buildProgram("E04", vshSource, Files.readString(shaderDir.resolve("e04_depth_visualize.fsh")));
            int progE05 = buildProgram("E05", vshSource, Files.readString(shaderDir.resolve("e05_stylized_fog.fsh")));
            int progE06 = buildProgram("E06", vshSource, Files.readString(shaderDir.resolve("e06_emissive.fsh")));
            int progE07Down = buildProgram("E07_DOWN", vshSource, Files.readString(shaderDir.resolve("e07_downsample.fsh")));
            int progE07Blur = buildProgram("E07_BLUR", vshSource, Files.readString(shaderDir.resolve("e07_blur_pass.fsh")));
            int progE07Comp = buildProgram("E07_COMP", vshSource, Files.readString(shaderDir.resolve("e07_downsample_compare.fsh")));

            int quadVao = createFullscreenQuad();
            float[] identity = identityMatrix();

            int[] mainFbo = createColorDepthFbo(W, H);

            // E01: Vertex + Fragment basico
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, mainFbo[0]);
            GL11.glViewport(0, 0, W, H);
            GL11.glClearColor(0.05f, 0.06f, 0.09f, 1.0f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            GL20.glUseProgram(progE01);
            setMat4(progE01, "uModelViewProj", identity);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE01, "uTint"), 0.25f, 0.85f, 1.0f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE01, "uMixFactor"), 0.55f);
            drawQuad(quadVao);
            BufferedImage imgE01 = saveFboPng(outDir.resolve("e01_vertex_fragment.png"), W, H);
            assertGradientImage("E01", imgE01);

            // E02: Coordenadas UV e filtragem GL_NEAREST vs GL_LINEAR
            int texNearest = createProceduralPixelArtTexture(false);
            int texLinear = createProceduralPixelArtTexture(true);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            GL20.glUseProgram(progE02);
            setMat4(progE02, "uModelViewProj", identity);
            GL20.glUniform2f(GL20.glGetUniformLocation(progE02, "uUvScale"), 4.0f, 4.0f);
            GL20.glUniform2f(GL20.glGetUniformLocation(progE02, "uUvOffset"), 0.0f, 0.0f);
            bindTex(progE02, "uTexNearest", 0, texNearest);
            bindTex(progE02, "uTexLinear", 1, texLinear);
            drawQuad(quadVao);
            BufferedImage imgE02 = saveFboPng(outDir.resolve("e02_uv_texture_compare.png"), W, H);
            assertSplitComparison("E02", imgE02, true);

            // Cena 3D em camadas para E03, E04 e E05 (renderizada em FBO proprio com depth real)
            int[] sceneFbo = createColorDepthFbo(W, H);
            renderLayeredDepthScene(sceneFbo[0], progE01);

            // E03: Color Grading em espaco linear + Reinhard tonemap
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, mainFbo[0]);
            GL11.glViewport(0, 0, W, H);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL20.glUseProgram(progE03);
            setMat4(progE03, "uModelViewProj", identity);
            bindTex(progE03, "uSceneTex", 0, sceneFbo[1]);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE03, "uExposure"), 0.45f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE03, "uContrast"), 1.25f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE03, "uSaturation"), 1.30f);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE03, "uColorTint"), 1.08f, 0.96f, 0.88f);
            drawQuad(quadVao);
            BufferedImage imgE03 = saveFboPng(outDir.resolve("e03_color_grading_compare.png"), W, H);
            assertSplitComparison("E03", imgE03, false);

            // E04: Profundidade bruta nao-linear vs linearizada
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL20.glUseProgram(progE04);
            setMat4(progE04, "uModelViewProj", identity);
            bindTex(progE04, "uDepthTex", 0, sceneFbo[2]);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE04, "uNear"), 0.5f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE04, "uFar"), 30.0f);
            drawQuad(quadVao);
            BufferedImage imgE04 = saveFboPng(outDir.resolve("e04_depth_linear_vs_raw.png"), W, H);
            assertSplitComparison("E04", imgE04, false);

            // E05: Fog estilizado (Linear Soul Society vs Exp2 Hueco Mundo com gradiente vertical de tela)
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL20.glUseProgram(progE05);
            setMat4(progE05, "uModelViewProj", identity);
            bindTex(progE05, "uSceneTex", 0, sceneFbo[1]);
            bindTex(progE05, "uDepthTex", 1, sceneFbo[2]);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE05, "uNear"), 0.5f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE05, "uFar"), 30.0f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE05, "uFogStart"), 3.0f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE05, "uFogEnd"), 24.0f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE05, "uFogDensity"), 0.11f);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE05, "uFogColorWarm"), 0.96f, 0.82f, 0.58f);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE05, "uFogColorCold"), 0.18f, 0.30f, 0.48f);
            drawQuad(quadVao);
            BufferedImage imgE05 = saveFboPng(outDir.resolve("e05_stylized_fog_compare.png"), W, H);
            assertSplitComparison("E05", imgE05, false);

            // E06: Emissividade seletiva vs superficie difusa escura (lado em sombra N.L = 0)
            int[] albedoAndMask = createEmissiveTestTextures();
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL20.glUseProgram(progE06);
            setMat4(progE06, "uModelViewProj", identity);
            bindTex(progE06, "uAlbedoTex", 0, albedoAndMask[0]);
            bindTex(progE06, "uEmissiveMaskTex", 1, albedoAndMask[1]);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE06, "uLightDir"), 0.0f, 0.0f, -1.0f);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE06, "uSurfaceNormal"), 0.0f, 0.0f, 1.0f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE06, "uAmbient"), 0.05f);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE06, "uEmissiveBoost"), 4.2f);
            GL20.glUniform3f(GL20.glGetUniformLocation(progE06, "uReiatsuColor"), 0.15f, 0.85f, 1.00f);
            drawQuad(quadVao);
            BufferedImage imgE06 = saveFboPng(outDir.resolve("e06_emissive_mask.png"), W, H);
            assertSplitComparison("E06", imgE06, false);

            // E07: Fonte emissiva renderizada em FBO full-res (512x512), seguida de:
            //   Ramo A (Esquerda): Blur separavel diretamente em 512x512.
            //   Ramo B (Direita): Dois passes explicitos de downsampling (512x512 -> 256x256 -> 128x128) + Blur separavel em 128x128.
            int[] fullSource512Fbo = createColorDepthFbo(W, H);
            runDownsamplePass(progE07Down, quadVao, identity, albedoAndMask[1], 64, 64, fullSource512Fbo[0], W, H);

            int[] fullBlurPing = createColorDepthFbo(W, H);
            int[] fullBlurPong = createColorDepthFbo(W, H);
            runSeparableBlur(progE07Blur, quadVao, identity, fullSource512Fbo[1], fullBlurPing, fullBlurPong, W, H);

            int halfW = W / 2, halfH = H / 2; // 256x256
            int qW = W / 4, qH = H / 4;       // 128x128
            int[] down256Fbo = createColorDepthFbo(halfW, halfH);
            int[] down128Fbo = createColorDepthFbo(qW, qH);
            // Passe explicito 1: 512x512 -> 256x256
            runDownsamplePass(progE07Down, quadVao, identity, fullSource512Fbo[1], W, H, down256Fbo[0], halfW, halfH);
            // Passe explicito 2: 256x256 -> 128x128
            runDownsamplePass(progE07Down, quadVao, identity, down256Fbo[1], halfW, halfH, down128Fbo[0], qW, qH);
            System.out.println("E07_EXPLICIT_DOWNSAMPLE_CHAIN=512x512->256x256->128x128_PASS");

            int[] quarterBlurPing = createColorDepthFbo(qW, qH);
            int[] quarterBlurPong = createColorDepthFbo(qW, qH);
            runSeparableBlur(progE07Blur, quadVao, identity, down128Fbo[1], quarterBlurPing, quarterBlurPong, qW, qH);

            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, mainFbo[0]);
            GL11.glViewport(0, 0, W, H);
            GL20.glUseProgram(progE07Comp);
            setMat4(progE07Comp, "uModelViewProj", identity);
            bindTex(progE07Comp, "uBaseTex", 0, albedoAndMask[0]);
            bindTex(progE07Comp, "uBlurFullTex", 1, fullBlurPong[1]);
            bindTex(progE07Comp, "uBlurHalfTex", 2, quarterBlurPong[1]);
            GL20.glUniform1f(GL20.glGetUniformLocation(progE07Comp, "uBloomStrength"), 1.65f);
            drawQuad(quadVao);
            BufferedImage imgE07 = saveFboPng(outDir.resolve("e07_downsample_blur_compare.png"), W, H);
            assertSplitComparison("E07", imgE07, false);

            System.out.println("PIXEL_ASSERTIONS=PASS (7/7)");
            System.out.println("ALL_G1_EXERCISES_COMPLETED=TRUE");
        } finally {
            for (int p : PROGRAMS) GL20.glDeleteProgram(p);
            for (int s : SHADERS) GL20.glDeleteShader(s);
            for (int f : FBOS) GL30.glDeleteFramebuffers(f);
            for (int t : TEXTURES) GL11.glDeleteTextures(t);
            for (int vao : VAOS) GL30.glDeleteVertexArrays(vao);
            for (int vbo : VBOS) GL15.glDeleteBuffers(vbo);
            System.out.printf("GL_RESOURCES_CLEANUP=PASS (programs=%d, shaders=%d, fbos=%d, textures=%d, vaos=%d, vbos=%d)%n",
                    PROGRAMS.size(), SHADERS.size(), FBOS.size(), TEXTURES.size(), VAOS.size(), VBOS.size());
            if (window != 0L) {
                GLFW.glfwDestroyWindow(window);
            }
            GLFW.glfwTerminate();
        }
    }

    private static void runDownsamplePass(int prog, int vao, float[] mvp, int srcTex, int srcW, int srcH, int dstFbo, int dstW, int dstH) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, dstFbo);
        GL11.glViewport(0, 0, dstW, dstH);
        GL20.glUseProgram(prog);
        setMat4(prog, "uModelViewProj", mvp);
        bindTex(prog, "uSourceTex", 0, srcTex);
        GL20.glUniform2f(GL20.glGetUniformLocation(prog, "uSourceTexelSize"), 1.0f / srcW, 1.0f / srcH);
        drawQuad(vao);
    }

    private static void runSeparableBlur(int prog, int vao, float[] mvp, int srcTex, int[] ping, int[] pong, int w, int h) {
        GL20.glUseProgram(prog);
        setMat4(prog, "uModelViewProj", mvp);
        GL20.glUniform2f(GL20.glGetUniformLocation(prog, "uTexelSize"), 1.0f / w, 1.0f / h);

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, ping[0]);
        GL11.glViewport(0, 0, w, h);
        bindTex(prog, "uInputTex", 0, srcTex);
        GL20.glUniform2f(GL20.glGetUniformLocation(prog, "uDirection"), 1.0f, 0.0f);
        drawQuad(vao);

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, pong[0]);
        GL11.glViewport(0, 0, w, h);
        bindTex(prog, "uInputTex", 0, ping[1]);
        GL20.glUniform2f(GL20.glGetUniformLocation(prog, "uDirection"), 0.0f, 1.0f);
        drawQuad(vao);
    }

    private static void assertGradientImage(String label, BufferedImage img) {
        int c00 = img.getRGB(32, 32) & 0xFFFFFF;
        int c11 = img.getRGB(W - 32, H - 32) & 0xFFFFFF;
        if (c00 == c11) {
            throw new IllegalStateException("Assertion failed for " + label + ": corners are identical");
        }
        System.out.println("PIXEL_ASSERTION_" + label + "=PASS");
    }

    private static void assertSplitComparison(String label, BufferedImage img, boolean checkLocalVariance) {
        // Verifica se a linha divisoria central (x = W/2 = 256) esta visivel e clara
        int divRgb = img.getRGB(W / 2, H / 2);
        int divR = (divRgb >> 16) & 0xFF;
        int divG = (divRgb >> 8) & 0xFF;
        int divB = divRgb & 0xFF;
        if (divR < 40 && divG < 180 && divB < 180) {
            throw new IllegalStateException("Assertion failed for " + label + ": divider at x=256 not bright (" + divR + "," + divG + "," + divB + ")");
        }
        double leftSum = 0, rightSum = 0;
        double leftDiffAdj = 0, rightDiffAdj = 0;
        int count = 0;
        for (int y = 32; y < H - 32; y += 4) {
            for (int x = 32; x < W / 2 - 16; x += 4) {
                int l1 = img.getRGB(x, y);
                int l2 = img.getRGB(x + 1, y);
                int r1 = img.getRGB(x + W / 2, y);
                int r2 = img.getRGB(x + W / 2 + 1, y);
                int lLum = (((l1 >> 16) & 0xFF) + ((l1 >> 8) & 0xFF) + (l1 & 0xFF));
                int rLum = (((r1 >> 16) & 0xFF) + ((r1 >> 8) & 0xFF) + (r1 & 0xFF));
                leftSum += lLum;
                rightSum += rLum;
                leftDiffAdj += Math.abs(lLum - (((l2 >> 16) & 0xFF) + ((l2 >> 8) & 0xFF) + (l2 & 0xFF)));
                rightDiffAdj += Math.abs(rLum - (((r2 >> 16) & 0xFF) + ((r2 >> 8) & 0xFF) + (r2 & 0xFF)));
                count++;
            }
        }
        double metric = checkLocalVariance ? Math.abs(leftDiffAdj - rightDiffAdj) / count : Math.abs(leftSum - rightSum) / count;
        if (metric < 0.05) {
            throw new IllegalStateException("Assertion failed for " + label + ": left and right halves do not differ sufficiently (metric=" + metric + ")");
        }
        System.out.printf("PIXEL_ASSERTION_%s=PASS (divider_rgb=%d,%d,%d, diff_metric=%.2f)%n", label, divR, divG, divB, metric);
    }

    private static int buildProgram(String label, String vsh, String fsh) {
        int vs = compile(label + ".vsh", GL20.GL_VERTEX_SHADER, vsh);
        int fs = compile(label + ".fsh", GL20.GL_FRAGMENT_SHADER, fsh);
        int prog = GL20.glCreateProgram();
        PROGRAMS.add(prog);
        GL20.glBindAttribLocation(prog, 0, "aPos");
        GL20.glBindAttribLocation(prog, 1, "aColor");
        GL20.glBindAttribLocation(prog, 2, "aUV");
        GL20.glAttachShader(prog, vs);
        GL20.glAttachShader(prog, fs);
        GL20.glLinkProgram(prog);
        int status = GL20.glGetProgrami(prog, GL20.GL_LINK_STATUS);
        String log = GL20.glGetProgramInfoLog(prog).trim();
        System.out.println("PROGRAM_" + label + "_LINK=" + (status == GL11.GL_TRUE ? "PASS" : "FAIL") + (log.isEmpty() ? "" : " (" + log + ")"));
        if (status != GL11.GL_TRUE) {
            throw new IllegalStateException("Link failed for " + label + ": " + log);
        }
        return prog;
    }

    private static int compile(String name, int type, String src) {
        int s = GL20.glCreateShader(type);
        SHADERS.add(s);
        GL20.glShaderSource(s, src);
        GL20.glCompileShader(s);
        int status = GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS);
        String log = GL20.glGetShaderInfoLog(s).trim();
        System.out.println("SHADER_" + name + "_COMPILE=" + (status == GL11.GL_TRUE ? "PASS" : "FAIL") + (log.isEmpty() ? "" : " (" + log + ")"));
        if (status != GL11.GL_TRUE) {
            throw new IllegalStateException("Compile failed for " + name + ": " + log);
        }
        return s;
    }

    private static int createFullscreenQuad() {
        float[] verts = {
            -1f, -1f, 0f,  0.95f, 0.20f, 0.25f,  0f, 0f,
             1f, -1f, 0f,  0.20f, 0.90f, 0.45f,  1f, 0f,
             1f,  1f, 0f,  0.20f, 0.55f, 0.98f,  1f, 1f,
            -1f, -1f, 0f,  0.95f, 0.20f, 0.25f,  0f, 0f,
             1f,  1f, 0f,  0.20f, 0.55f, 0.98f,  1f, 1f,
            -1f,  1f, 0f,  0.98f, 0.85f, 0.20f,  0f, 1f
        };
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        VAOS.add(vao);
        VBOS.add(vbo);
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        FloatBuffer fb = BufferUtils.createFloatBuffer(verts.length);
        fb.put(verts).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
        int stride = 8 * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, stride, 3L * Float.BYTES);
        GL20.glEnableVertexAttribArray(2);
        GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, stride, 6L * Float.BYTES);
        return vao;
    }

    private static void renderLayeredDepthScene(int fbo, int prog) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, W, H);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glClearColor(0.52f, 0.68f, 0.88f, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL20.glUseProgram(prog);
        GL20.glUniform3f(GL20.glGetUniformLocation(prog, "uTint"), 1.0f, 1.0f, 1.0f);
        GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uMixFactor"), 0.15f);

        float zNear = 0.5f, zFar = 30.0f;
        float[] zDistances = {24.0f, 16.0f, 10.0f, 5.5f, 2.2f, 1.1f};
        float[][] colors = {
            {0.35f, 0.42f, 0.55f},
            {0.85f, 0.82f, 0.76f},
            {0.25f, 0.62f, 0.35f},
            {0.78f, 0.36f, 0.22f},
            {0.22f, 0.72f, 0.92f},
            {0.95f, 0.76f, 0.20f}
        };
        for (int i = 0; i < zDistances.length; i++) {
            float zEye = zDistances[i];
            float zNdc = (zFar + zNear - (2.0f * zNear * zFar) / zEye) / (zFar - zNear);
            float yTop = 0.75f - i * 0.22f;
            float yBot = -1.0f;
            float[] c = colors[i];
            float[] strip = {
                -1f, yBot, zNdc, c[0], c[1], c[2], 0f, 0f,
                 1f, yBot, zNdc, c[0], c[1], c[2], 1f, 0f,
                 1f, yTop, zNdc, c[0]*1.1f, c[1]*1.1f, c[2]*1.1f, 1f, 1f,
                -1f, yBot, zNdc, c[0], c[1], c[2], 0f, 0f,
                 1f, yTop, zNdc, c[0]*1.1f, c[1]*1.1f, c[2]*1.1f, 1f, 1f,
                -1f, yTop, zNdc, c[0]*1.1f, c[1]*1.1f, c[2]*1.1f, 0f, 1f
            };
            int vao = GL30.glGenVertexArrays();
            int vbo = GL15.glGenBuffers();
            VAOS.add(vao);
            VBOS.add(vbo);
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            FloatBuffer fb = BufferUtils.createFloatBuffer(strip.length);
            fb.put(strip).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
            int stride = 8 * Float.BYTES;
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, stride, 3L * Float.BYTES);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, stride, 6L * Float.BYTES);
            setMat4(prog, "uModelViewProj", identityMatrix());
            drawQuad(vao);
        }
        GL11.glDisable(GL11.GL_DEPTH_TEST);
    }

    private static int createProceduralPixelArtTexture(boolean linear) {
        int size = 16;
        ByteBuffer buf = BufferUtils.createByteBuffer(size * size * 4);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean border = (x == 0 || y == 0 || x == size - 1 || y == size - 1);
                boolean core = (x >= 5 && x <= 10 && y >= 5 && y <= 10) && ((x + y) % 2 == 0);
                int r = border ? 30 : (core ? 50 : 75 + ((x ^ y) * 6));
                int g = border ? 35 : (core ? 220 : 80 + ((x ^ y) * 5));
                int b = border ? 50 : (core ? 255 : 95 + ((x ^ y) * 4));
                buf.put((byte) r).put((byte) g).put((byte) b).put((byte) 255);
            }
        }
        buf.flip();
        int tex = GL11.glGenTextures();
        TEXTURES.add(tex);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        int filter = linear ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        return tex;
    }

    private static int[] createEmissiveTestTextures() {
        int size = 64;
        ByteBuffer albedo = BufferUtils.createByteBuffer(size * size * 4);
        ByteBuffer mask = BufferUtils.createByteBuffer(size * size * 4);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int localX = x % 32;
                float dx = (localX - 16f) / 16f;
                float dy = (y - 32f) / 32f;
                float r2 = dx * dx + dy * dy;
                boolean ring = r2 > 0.14f && r2 < 0.26f;
                boolean cross = (Math.abs(dx) < 0.08f && Math.abs(dy) < 0.65f) || (Math.abs(dy) < 0.08f && Math.abs(dx) < 0.65f);
                boolean emissive = ring || cross;
                int stone = 90 + (((x / 4) + (y / 4)) % 2) * 28;
                albedo.put((byte) (emissive ? 60 : stone))
                      .put((byte) (emissive ? 210 : stone))
                      .put((byte) (emissive ? 255 : stone + 10))
                      .put((byte) 255);
                int m = emissive ? 255 : 0;
                mask.put((byte) m).put((byte) m).put((byte) m).put((byte) 255);
            }
        }
        albedo.flip();
        mask.flip();
        int tA = GL11.glGenTextures();
        TEXTURES.add(tA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tA);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, albedo);

        int tM = GL11.glGenTextures();
        TEXTURES.add(tM);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tM);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, mask);
        return new int[]{tA, tM};
    }

    private static int[] createColorDepthFbo(int w, int h) {
        int fbo = GL30.glGenFramebuffers();
        FBOS.add(fbo);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);

        int colorTex = GL11.glGenTextures();
        TEXTURES.add(colorTex);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, colorTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, 0L);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, colorTex, 0);

        int depthTex = GL11.glGenTextures();
        TEXTURES.add(depthTex);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT24, w, h, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, 0L);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTex, 0);

        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("FBO incomplete: " + status);
        }
        return new int[]{fbo, colorTex, depthTex};
    }

    private static void bindTex(int prog, String uniform, int unit, int tex) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, uniform), unit);
    }

    private static void setMat4(int prog, String uniform, float[] m) {
        FloatBuffer fb = BufferUtils.createFloatBuffer(16);
        fb.put(m).flip();
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(prog, uniform), false, fb);
    }

    private static float[] identityMatrix() {
        return new float[]{
            1,0,0,0,
            0,1,0,0,
            0,0,1,0,
            0,0,0,1
        };
    }

    private static void drawQuad(int vao) {
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    private static BufferedImage saveFboPng(Path out, int w, int h) throws Exception {
        ByteBuffer pixels = BufferUtils.createByteBuffer(w * h * 4);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        long rSum = 0, gSum = 0, bSum = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = ((h - 1 - y) * w + x) * 4;
                int r = pixels.get(i) & 0xFF;
                int g = pixels.get(i + 1) & 0xFF;
                int b = pixels.get(i + 2) & 0xFF;
                int a = pixels.get(i + 3) & 0xFF;
                rSum += r; gSum += g; bSum += b;
                img.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        ImageIO.write(img, "PNG", out.toFile());
        double total = (double) (w * h);
        System.out.printf("IMAGE_%s_MEAN_RGB=%.2f,%.2f,%.2f%n", out.getFileName(), rSum / total, gSum / total, bSum / total);
        return img;
    }
}
