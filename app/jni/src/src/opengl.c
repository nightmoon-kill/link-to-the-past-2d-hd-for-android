#include "third_party/gl_core/gl_core_3_1.h"
#include <SDL.h>
#include <stdio.h>
#include <stdbool.h>
#include <string.h>
#include "types.h"
#include "util.h"
#include "glsl_shader.h"
#include "config.h"
#include "hd2d/hd2d.h"
#include "hd2d/settings.h"

#define CODE(...) #__VA_ARGS__

static SDL_Window *g_window;
static SDL_GLContext g_context;
static uint8 *g_screen_buffer;
static size_t g_screen_buffer_size;
#ifdef __ANDROID__
static uint8 *g_rgba_upload;
static size_t g_rgba_upload_size;
#endif
static int g_draw_width, g_draw_height;
static unsigned int g_program, g_VAO;
static int g_crt_params_loc, g_crt_origin_loc;
static GlTextureWithSize g_texture;
static GlslShader *g_glsl_shader;
static bool g_opengl_es;
static GlTextureWithSize g_shader_scene;
static unsigned g_shader_fbo, g_shader_depth;

// Matches the sdl renderer's crt filter (see CrtFilter_Build in main.c).
static const float kCrtScanlineDepth = 0.28f;
static const float kCrtMaskDepth = 0.12f;

int ZeldaGetSnesHeight(void);  // main.c

static void GL_APIENTRY MessageCallback(GLenum source,
                GLenum type,
                GLuint id,
                GLenum severity,
                GLsizei length,
                const GLchar *message,
                const void *userParam) {
  if (type == GL_DEBUG_TYPE_OTHER)
    return;

  fprintf(stderr, "GL CALLBACK: %s type = 0x%x, severity = 0x%x, message = %s\n",
          (type == GL_DEBUG_TYPE_ERROR ? "** GL ERROR **" : ""),
          type, severity, message);
  if (type == GL_DEBUG_TYPE_ERROR)
    Die("OpenGL error!\n");
}

static bool OpenGLRenderer_Init(SDL_Window *window) {
  g_window = window;
  SDL_GLContext context = SDL_GL_CreateContext(window);
  g_context = context;
  if (!context) { fprintf(stderr, "Cannot create graphics context: %s\n", SDL_GetError()); return false; }

  // The main loop keeps the time. Waiting for the display as well would halve the
  // speed of the game whenever a frame just misses a refresh.
  SDL_GL_SetSwapInterval(g_config.disable_frame_delay ? 1 : 0);
  ogl_LoadFunctions();

  if (!g_opengl_es) {
    if (!ogl_IsVersionGEQ(3, 3))
      Die("You need OpenGL 3.3");
  } else {
    int majorVersion = 0, minorVersion = 0;
    SDL_GL_GetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, &majorVersion);
    SDL_GL_GetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, &minorVersion);
#ifdef __ANDROID__
    glGetIntegerv(GL_MAJOR_VERSION, &majorVersion);
    glGetIntegerv(GL_MINOR_VERSION, &minorVersion);
    if (majorVersion < 3 || (majorVersion == 3 && minorVersion < 2))
      Die("HD-2D requires OpenGL ES 3.2");
    if (!SDL_GL_ExtensionSupported("GL_EXT_color_buffer_float") ||
        !SDL_GL_ExtensionSupported("GL_EXT_float_blend"))
      Die("HD-2D requires floating-point rendering and blending support");
    fprintf(stderr, "HD-2D GLES %d.%d: %s\n", majorVersion, minorVersion, glGetString(GL_RENDERER));
#else
    if (majorVersion < 3)
      Die("You need OpenGL ES 3.0");
#endif

  }

  if (kDebugFlag && glDebugMessageCallback) {
    glEnable(GL_DEBUG_OUTPUT);
    glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS);
    glDebugMessageCallback(MessageCallback, 0);
  }

  glGenTextures(1, &g_texture.gl_texture);

  static const float kVertices[] = {
    // positions          // texture coords
    -1.0f,  1.0f, 0.0f,   0.0f, 0.0f, // top left
    -1.0f, -1.0f, 0.0f,   0.0f, 1.0f, // bottom left
     1.0f,  1.0f, 0.0f,   1.0f, 0.0f, // top right
     1.0f, -1.0f, 0.0f,   1.0f, 1.0f,  // bottom right
  };

  // create a vertex buffer object
  unsigned int vbo;
  glGenBuffers(1, &vbo);

  // vertex array object
  glGenVertexArrays(1, &g_VAO);
  // 1. bind Vertex Array Object
  glBindVertexArray(g_VAO);
  // 2. copy our vertices array in a buffer for OpenGL to use
  glBindBuffer(GL_ARRAY_BUFFER, vbo);
  glBufferData(GL_ARRAY_BUFFER, sizeof(kVertices), kVertices, GL_STATIC_DRAW);
  // position attribute
  glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 5 * sizeof(float), (void *)0);
  glEnableVertexAttribArray(0);
  // texture coord attribute
  glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, 5 * sizeof(float), (void *)(3 * sizeof(float)));
  glEnableVertexAttribArray(1);

  // vertex shader
  const GLchar *vs_code_core = "#version 330 core\n" CODE(
  layout(location = 0) in vec3 aPos;
  layout(location = 1) in vec2 aTexCoord;
  out vec2 TexCoord;
  void main() {
    gl_Position = vec4(aPos, 1.0);
    TexCoord = vec2(aTexCoord.x, aTexCoord.y);
  }
);

  const GLchar *vs_code_es = "#version 300 es\n" CODE(
  layout(location = 0) in vec3 aPos;
  layout(location = 1) in vec2 aTexCoord;
  out vec2 TexCoord;
  void main() {
    gl_Position = vec4(aPos, 1.0);
    TexCoord = vec2(aTexCoord.x, aTexCoord.y);
  }
);

  const GLchar *vs_code = g_opengl_es ? vs_code_es : vs_code_core;
  unsigned int vs = glCreateShader(GL_VERTEX_SHADER);
  glShaderSource(vs, 1, &vs_code, NULL);
  glCompileShader(vs);

  int success;
  char infolog[512];
  glGetShaderiv(vs, GL_COMPILE_STATUS, &success);
  if (!success) {
    glGetShaderInfoLog(vs, 512, NULL, infolog);
    printf("%s\n", infolog);
  }

  // fragment shader. crtParams is (scanline depth, mask depth, output rows per
  // snes scanline), the last one 0 when the crt filter is off; crtOrigin is the
  // viewport corner, so the pattern is counted from the picture, not the window.
  const GLchar *fs_code_core = "#version 330 core\n" CODE(
  out vec4 FragColor;
  in vec2 TexCoord;
  // texture samplers
  uniform sampler2D texture1;
  uniform vec3 crtParams;
  uniform vec2 crtOrigin;
  void main() {
    vec4 c = texture(texture1, TexCoord);
    if (crtParams.z > 0.0) {
      vec2 p = gl_FragCoord.xy - crtOrigin;
      // brightest across the middle of a scanline, darkest at the seam
      float f = fract(p.y / crtParams.z);
      c.rgb *= 1.0 - crtParams.x * (0.5 + 0.5 * cos(f * 6.2831853));
      // aperture grille: every pixel keeps one channel and dims the other two
      float m = mod(p.x, 3.0);
      vec3 sel = vec3(float(m < 1.0), float(m >= 1.0 && m < 2.0), float(m >= 2.0));
      c.rgb *= vec3(1.0 - crtParams.y) + crtParams.y * sel;
    }
    FragColor = c;
  }
);

  // highp, else fract() of a screen row over a scanline height is too coarse
  const GLchar *fs_code_es = "#version 300 es\n" CODE(
  precision highp float;
  out vec4 FragColor;
  in vec2 TexCoord;
  // texture samplers
  uniform sampler2D texture1;
  uniform vec3 crtParams;
  uniform vec2 crtOrigin;
  void main() {
    vec4 c = texture(texture1, TexCoord);
    if (crtParams.z > 0.0) {
      vec2 p = gl_FragCoord.xy - crtOrigin;
      // brightest across the middle of a scanline, darkest at the seam
      float f = fract(p.y / crtParams.z);
      c.rgb *= 1.0 - crtParams.x * (0.5 + 0.5 * cos(f * 6.2831853));
      // aperture grille: every pixel keeps one channel and dims the other two
      float m = mod(p.x, 3.0);
      vec3 sel = vec3(float(m < 1.0), float(m >= 1.0 && m < 2.0), float(m >= 2.0));
      c.rgb *= vec3(1.0 - crtParams.y) + crtParams.y * sel;
    }
    FragColor = c;
  }
);

  const GLchar *fs_code = g_opengl_es ? fs_code_es : fs_code_core;
  unsigned int fs = glCreateShader(GL_FRAGMENT_SHADER);
  glShaderSource(fs, 1, &fs_code, NULL);
  glCompileShader(fs);

  glGetShaderiv(fs, GL_COMPILE_STATUS, &success);
  if (!success) {
    glGetShaderInfoLog(fs, 512, NULL, infolog);
    printf("%s\n", infolog);
  }

  // create program
  int program = g_program = glCreateProgram();
  glAttachShader(program, vs);
  glAttachShader(program, fs);
  glLinkProgram(program);
  glGetProgramiv(program, GL_LINK_STATUS, &success);

  if (!success) {
    glGetProgramInfoLog(program, 512, NULL, infolog);
    printf("%s\n", infolog);
  }

  g_crt_params_loc = glGetUniformLocation(program, "crtParams");
  g_crt_origin_loc = glGetUniformLocation(program, "crtOrigin");

  if (g_config.shader)
    g_glsl_shader = GlslShader_CreateFromFile(g_config.shader, g_opengl_es);
  
  return true;
}

static void OpenGLRenderer_Destroy() {
  if (g_glsl_shader) { GlslShader_Destroy(g_glsl_shader); g_glsl_shader = NULL; }
  glDeleteFramebuffers(1, &g_shader_fbo);
  glDeleteRenderbuffers(1, &g_shader_depth);
  glDeleteTextures(1, &g_shader_scene.gl_texture);
  g_shader_fbo = g_shader_depth = 0;
  memset(&g_shader_scene, 0, sizeof(g_shader_scene));
}

static void OpenGLRenderer_BeginDraw(int width, int height, uint8 **pixels, int *pitch) {
  // a second window can change the current GL context; re-bind
  if (SDL_GL_GetCurrentContext() != g_context)
    SDL_GL_MakeCurrent(g_window, g_context);
  int size = width * height;

  if (size > g_screen_buffer_size) {
    g_screen_buffer_size = size;
    free(g_screen_buffer);
    g_screen_buffer = malloc(size * 4);
  }

  g_draw_width = width;
  g_draw_height = height;
  *pixels = g_screen_buffer;
  *pitch = width * 4;
}

// Render the HD-2D scene to a bounded intermediate target, then run the
// selected GLSL preset on the completed scene (including depth/lighting).
static bool PrepareShaderScene(int w, int h) {
  if (!g_shader_fbo) {
    glGenFramebuffers(1, &g_shader_fbo);
    glGenTextures(1, &g_shader_scene.gl_texture);
    glGenRenderbuffers(1, &g_shader_depth);
  }
  if (g_shader_scene.width != w || g_shader_scene.height != h) {
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, g_shader_scene.gl_texture);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, NULL);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glBindRenderbuffer(GL_RENDERBUFFER, g_shader_depth);
    glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);
    glBindFramebuffer(GL_FRAMEBUFFER, g_shader_fbo);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, g_shader_scene.gl_texture, 0);
    glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, g_shader_depth);
    if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
      glBindFramebuffer(GL_FRAMEBUFFER, 0);
      return false;
    }
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    g_shader_scene.width = w; g_shader_scene.height = h;
  }
  return true;
}

static void OpenGLRenderer_EndDraw() {
  int drawable_width, drawable_height;

  SDL_GL_GetDrawableSize(g_window, &drawable_width, &drawable_height);
  
  int viewport_width = drawable_width, viewport_height = drawable_height;

  if (!g_config.ignore_aspect_ratio) {
    if (viewport_width * g_draw_height < viewport_height * g_draw_width)
      viewport_height = viewport_width * g_draw_height / g_draw_width;  // limit height
    else
      viewport_width = viewport_height * g_draw_width / g_draw_height;  // limit width
  }

  int viewport_x = (drawable_width - viewport_width) >> 1;
  int viewport_y = (drawable_height - viewport_height) >> 1;

  Hd2d_CountPicture();
  Hd2d_DrawNotice((unsigned *)g_screen_buffer, g_draw_width, g_draw_height, 16);
  static bool was_3d;  // the 3D view shows the frame rate itself
  if (!was_3d && g_draw_height > 40)
    Hd2d_DrawFps((unsigned *)g_screen_buffer, g_draw_width, 4, g_draw_height - 19, 16);
  glActiveTexture(GL_TEXTURE0);
  glBindTexture(GL_TEXTURE_2D, g_texture.gl_texture);
#ifdef __ANDROID__
  const size_t pixels=(size_t)g_draw_width*g_draw_height;
  if (pixels*4 > g_rgba_upload_size) {
    uint8 *next=realloc(g_rgba_upload,pixels*4);
    if (!next) Die("Cannot allocate RGBA upload buffer");
    g_rgba_upload=next;g_rgba_upload_size=pixels*4;
  }
  for (size_t i=0;i<pixels;i++) {
    g_rgba_upload[4*i+0]=g_screen_buffer[4*i+2];
    g_rgba_upload[4*i+1]=g_screen_buffer[4*i+1];
    g_rgba_upload[4*i+2]=g_screen_buffer[4*i+0];
    g_rgba_upload[4*i+3]=g_screen_buffer[4*i+3];
  }
  if (g_draw_width == g_texture.width && g_draw_height == g_texture.height) {
    glTexSubImage2D(GL_TEXTURE_2D,0,0,0,g_draw_width,g_draw_height,GL_RGBA,GL_UNSIGNED_BYTE,g_rgba_upload);
  } else {
    g_texture.width=g_draw_width;g_texture.height=g_draw_height;
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,g_draw_width,g_draw_height,0,GL_RGBA,GL_UNSIGNED_BYTE,g_rgba_upload);
  }
#else
  if (g_draw_width == g_texture.width && g_draw_height == g_texture.height) {
    if (!g_opengl_es)
      glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, g_draw_width, g_draw_height, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, g_screen_buffer);
    else
      glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, g_draw_width, g_draw_height, GL_BGRA, GL_UNSIGNED_BYTE, g_screen_buffer);
  } else {
    g_texture.width = g_draw_width;
    g_texture.height = g_draw_height;
    if (!g_opengl_es)
      //According to OpenGL ES 2 specification, internalformat must match format.
      glTexImage2D(GL_TEXTURE_2D, 0, GL_BGRA, g_draw_width, g_draw_height, 0, GL_BGRA, GL_UNSIGNED_INT_8_8_8_8_REV, g_screen_buffer);
    else
      glTexImage2D(GL_TEXTURE_2D, 0, GL_BGRA, g_draw_width, g_draw_height, 0, GL_BGRA, GL_UNSIGNED_BYTE, g_screen_buffer);
  }

#endif

  int filter = g_config.linear_filtering ? GL_LINEAR : GL_NEAREST;
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);

#ifdef __ANDROID__
  const bool can_hd2d = true; // GL version/float capabilities checked at init
#else
  const bool can_hd2d = !g_opengl_es;
#endif
  bool attempted_shader_scene = false;
  if (can_hd2d && g_config.launcher_shader && g_glsl_shader && drawable_width > 0 && drawable_height > 0) {
    int h = ZeldaGetSnesHeight() * 2;
    if (h > drawable_height) h = drawable_height;
    int w = drawable_width * h / drawable_height;
    if (w > 0 && PrepareShaderScene(w, h)) {
      int old_tube = g_hd2d_prefs.tube, old_scan = g_hd2d_prefs.scan;
      g_hd2d_prefs.tube = g_hd2d_prefs.scan = 0;
      attempted_shader_scene = true;
      glBindFramebuffer(GL_FRAMEBUFFER, g_shader_fbo);
      glDisable(GL_SCISSOR_TEST);
      glViewport(0, 0, w, h);
      glClearColor(0, 0, 0, 1);
      glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
      was_3d = Hd2d_Draw(g_texture.gl_texture, g_draw_width, g_draw_height, g_shader_fbo, w, h);
      g_hd2d_prefs.tube = old_tube;
      g_hd2d_prefs.scan = old_scan;
      glBindFramebuffer(GL_FRAMEBUFFER, 0);
      if (was_3d) {
        g_glsl_shader->flip_last = false;
        if (!GlslShader_Render(g_glsl_shader, &g_shader_scene, 0, 0, drawable_width, drawable_height)) {
          // Fail open to the HD-2D scene if the driver cannot render a shader pass.
          glBindFramebuffer(GL_READ_FRAMEBUFFER, g_shader_fbo);
          glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
          glBlitFramebuffer(0, 0, w, h, 0, 0, drawable_width, drawable_height, GL_COLOR_BUFFER_BIT, GL_LINEAR);
          glBindFramebuffer(GL_FRAMEBUFFER, 0);
          GlslShader_Destroy(g_glsl_shader); g_glsl_shader = NULL;
        }
        SDL_GL_SwapWindow(g_window);
        return;
      }
      glActiveTexture(GL_TEXTURE0);
      glBindTexture(GL_TEXTURE_2D, g_texture.gl_texture);
    }
  }
  // Shader-enabled flat scenes are processed from the original source texture.
  was_3d = !attempted_shader_scene && can_hd2d && Hd2d_Draw(g_texture.gl_texture, g_draw_width, g_draw_height, 0, drawable_width, drawable_height);
  if (was_3d) {
    SDL_GL_SwapWindow(g_window);
    return;
  }

  if (can_hd2d && g_glsl_shader == NULL && Hd2d_DrawFlat(g_texture.gl_texture, g_draw_height, 0, drawable_width, drawable_height, viewport_x, viewport_y, viewport_width, viewport_height)) {
    SDL_GL_SwapWindow(g_window);
    return;
  }

  glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
  glClear(GL_COLOR_BUFFER_BIT);

  if (g_glsl_shader) {
    g_glsl_shader->flip_last = true;
    if (!GlslShader_Render(g_glsl_shader, &g_texture, viewport_x, viewport_y, viewport_width, viewport_height)) {
      GlslShader_Destroy(g_glsl_shader); g_glsl_shader = NULL;
    }
  }
  if (g_glsl_shader == NULL) {
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, g_texture.gl_texture);
    glViewport(viewport_x, viewport_y, viewport_width, viewport_height);
    glUseProgram(g_program);
    if (g_crt_params_loc >= 0) {
      // below two rows per scanline there's nothing to draw lines into
      float line_h = g_config.crt_filter ? (float)viewport_height / ZeldaGetSnesHeight() : 0.0f;
      float depth = kCrtScanlineDepth * (line_h >= 2.0f ? 1.0f : line_h - 1.0f);
      glUniform3f(g_crt_params_loc, depth > 0.0f ? depth : 0.0f, kCrtMaskDepth, line_h);
      glUniform2f(g_crt_origin_loc, (float)viewport_x, (float)viewport_y);
    }
    int filter = g_config.linear_filtering ? GL_LINEAR : GL_NEAREST;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
    glBindVertexArray(g_VAO);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
  }

  SDL_GL_SwapWindow(g_window);
}

static const struct RendererFuncs kOpenGLRendererFuncs = {
  &OpenGLRenderer_Init,
  &OpenGLRenderer_Destroy,
  &OpenGLRenderer_BeginDraw,
  &OpenGLRenderer_EndDraw,
};

void OpenGLRenderer_Create(struct RendererFuncs *funcs, bool use_opengl_es) {
  g_opengl_es = use_opengl_es;
  if (!g_opengl_es) {
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_CORE);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 3);
  } else {
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
    #ifdef __ANDROID__
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 2);
#else
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 0);
#endif
  }
  *funcs = kOpenGLRendererFuncs;
}


