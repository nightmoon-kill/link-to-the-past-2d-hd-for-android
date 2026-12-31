#ifndef ZELDA_PROFILE_PATH_H
#define ZELDA_PROFILE_PATH_H
#include <stdbool.h>
#include <stddef.h>
#include <stdio.h>
#include <unistd.h>

/* The native main thread selects the profile with chdir() once, before any
 * game data is opened. Resolve every profile file from that directory, not
 * Android's app-wide external-storage root. Use an absolute path for SDL. */
static inline bool ProfileDataPath(char *out, size_t capacity, const char *name) {
  if (!out || !capacity || !name || !*name) return false;
  if (name[0] == '/') {
    int n = snprintf(out, capacity, "%s", name);
    return n >= 0 && (size_t)n < capacity;
  }
  if (!getcwd(out, capacity)) return false;
  size_t len = 0;
  while (out[len]) len++;
  int n = snprintf(out + len, capacity - len, "/%s", name);
  return n >= 0 && (size_t)n < capacity - len;
}
#endif
