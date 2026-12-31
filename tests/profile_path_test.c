// Host regression test: the real Android ReadWholeFile path must not fall
// back to the app root when a profile is selected. No game data used.
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#include "util.h"
#include "profile_path.h"

static void put(const char *path, const char *value) {
  FILE *f = fopen(path, "wb");
  assert(f && fwrite(value, 1, strlen(value), f) == strlen(value));
  assert(fclose(f) == 0);
}
static void expect(const char *path, const char *value) {
  size_t n = 0;
  uint8 *data = ReadWholeFile(path, &n);
  assert(data && n == strlen(value) && !memcmp(data, value, n));
  assert(data[n] == 0);
  free(data);
}
int main(void) {
  char temp[] = "/tmp/zelda-profile-XXXXXX";
  assert(mkdtemp(temp));
  assert(chdir(temp) == 0);
  assert(mkdir("profiles", 0700) == 0);
  assert(mkdir("profiles/th", 0700) == 0);
  assert(mkdir("profiles/th/saves", 0700) == 0);
  assert(mkdir("saves", 0700) == 0);
  put("zelda3_assets.dat", "US");
  put("zelda3.ini", "US config");
  put("saves/sram.dat", "US save");
  put("saves/save2.sav", "US state");
  put("profiles/th/zelda3_assets.dat", "TH");
  put("profiles/th/zelda3.ini", "TH config");
  expect("zelda3_assets.dat", "US");
  expect("zelda3.ini", "US config");
  assert(chdir("profiles/th") == 0);
  expect("zelda3_assets.dat", "TH");
  expect("zelda3.ini", "TH config");
  size_t n = 99;
  assert(!ReadWholeFile("saves/sram.dat", &n) && n == 0);
  assert(!ReadWholeFile("saves/save2.sav", &n) && n == 0);
  char path[4096];
  assert(ProfileDataPath(path, sizeof(path), "saves/sram.dat"));
  put(path, "TH save");
  assert(ProfileDataPath(path, sizeof(path), "saves/save2.sav"));
  put(path, "TH state");
  expect("saves/sram.dat", "TH save");
  expect("saves/save2.sav", "TH state");
  assert(rename("saves/sram.dat", "saves/sram.bak") == 0);
  expect("saves/sram.bak", "TH save");
  assert(unlink("zelda3_assets.dat") == 0);
  assert(!ReadWholeFile("zelda3_assets.dat", &n) && n == 0);
  assert(chdir(temp) == 0);
  expect("zelda3_assets.dat", "US");
  expect("saves/sram.dat", "US save");
  expect("saves/save2.sav", "US state");
  char tiny[2]; assert(!ProfileDataPath(tiny, sizeof(tiny), "test"));
  puts("Profile isolation regression passed: ROM assets, config, SRAM, states, no fallback.");
  return 0;
}
