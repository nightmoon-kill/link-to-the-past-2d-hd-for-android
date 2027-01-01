#include <assert.h>
#include <stdio.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include "third_party/gl_core/gl_core_3_1.h"
#include "glsl_shader.h"
#include "config.h"
typedef void *EGLDisplay,*EGLConfig,*EGLSurface,*EGLContext;
extern EGLDisplay eglGetDisplay(void*);
extern unsigned eglInitialize(EGLDisplay,int*,int*);
extern unsigned eglBindAPI(unsigned);
extern unsigned eglChooseConfig(EGLDisplay,const int*,EGLConfig*,int,int*);
extern EGLSurface eglCreatePbufferSurface(EGLDisplay,EGLConfig,const int*);
extern EGLContext eglCreateContext(EGLDisplay,EGLConfig,EGLContext,const int*);
extern unsigned eglMakeCurrent(EGLDisplay,EGLSurface,EGLSurface,EGLContext);
extern void *eglGetProcAddress(const char*);
void *SDL_GL_GetProcAddress(const char *proc){return eglGetProcAddress(proc);}
Config g_config;
bool ParseBool(const char *v,bool *result){bool value=!strcmp(v,"true")||!strcmp(v,"1");if(result){*result=value;return true;}return value;}
void Die(const char *s){fprintf(stderr,"%s\n",s);abort();}
int main(int argc,char **argv) {
  EGLDisplay display=eglGetDisplay(0); assert(eglInitialize(display,0,0));assert(eglBindAPI(0x30a0));
  EGLConfig cfg; int n;int attrs[]={0x3033,1,0x3040,0x40,0x3024,8,0x3023,8,0x3022,8,0x3038};
  assert(eglChooseConfig(display,attrs,&cfg,1,&n)&&n);
  int sa[]={0x3057,512,0x3056,448,0x3038},ca[]={0x3098,3,0x3038};
  EGLSurface surf=eglCreatePbufferSurface(display,cfg,sa);EGLContext ctx=eglCreateContext(display,cfg,0,ca);
  assert(eglMakeCurrent(display,surf,surf,ctx));assert(ogl_LoadFunctions());
  fprintf(stderr,"%s\n",glGetString(GL_VERSION));
  uint8_t *img=malloc(256*224*4),*out=malloc(512*448*4);
  for(int y=0;y<224;y++)for(int x=0;x<256;x++){int i=(y*256+x)*4;img[i]=x;img[i+1]=y;img[i+2]=(x/16+y/16)%2?200:30;img[i+3]=255;}
  for(int i=1;i<argc;i++){
    GlslShader *gs=GlslShader_CreateFromFile(argv[i],true);assert(gs);
    GlTextureWithSize tex={0,256,224};glGenTextures(1,&tex.gl_texture);glBindTexture(GL_TEXTURE_2D,tex.gl_texture);
    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,256,224,0,GL_RGBA,GL_UNSIGNED_BYTE,img);
    for(int flip=0;flip<2;flip++){
      gs->flip_last=flip;
      assert(GlslShader_Render(gs,&tex,0,0,512,448));
      assert(GlslShader_Render(gs,&tex,0,0,512,448));
      glReadPixels(0,0,512,448,GL_RGBA,GL_UNSIGNED_BYTE,out);
      GLenum e=glGetError();if(e){fprintf(stderr,"GL error %x shader %s\n",e,argv[i]);return 1;}
      unsigned long sum=0,variation=0;for(int j=0;j<512*448*4;j+=4){sum+=out[j]+out[j+1]+out[j+2];variation+=abs(out[j]-out[(j+16)%(512*448*4)]);}
      fprintf(stderr,"%s pass_count=%d flip=%d sum=%lu variation=%lu\n",argv[i],gs->n_pass,flip,sum,variation);assert(sum>1000000&&variation>1000);
    }
    GlslShader_Destroy(gs);glDeleteTextures(1,&tex.gl_texture);
  }
  return 0;
}
