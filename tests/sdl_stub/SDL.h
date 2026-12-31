#ifndef PROFILE_TEST_SDL_H
#define PROFILE_TEST_SDL_H
#include <stdio.h>
#include <stdint.h>
typedef int64_t Sint64;
typedef FILE SDL_RWops;
static inline SDL_RWops *SDL_RWFromFile(const char *name, const char *mode) { return fopen(name, mode); }
static inline Sint64 SDL_RWsize(SDL_RWops *rw) {
    long old = ftell(rw);
    if (old < 0 || fseek(rw, 0, SEEK_END)) return -1;
    long n = ftell(rw);
    if (fseek(rw, old, SEEK_SET)) return -1;
    return n;
}
static inline size_t SDL_RWread(SDL_RWops *rw, void *buffer, size_t size, size_t num) {
    return fread(buffer, size, num, rw);
}
static inline int SDL_RWclose(SDL_RWops *rw) { return fclose(rw); }
#endif
