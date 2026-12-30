#include <filesystem>
#include <fstream>
#include <string>
#include "hd2d/gles_shader_source.h"
#define HD2D_FILTERS_CODE
#include "hd2d/filters.h"
#include "hd2d/shaders.h"
#define HD2D_SHADER_TEST_ONLY
#include "hd2d/effects.h"
#include "hd2d/stage_draw.h"
#undef HD2D_SHADER_TEST_ONLY
#include "hd2d/gles_visibility_shader.h"
using namespace hd2d;

int main(int argc, char **argv) {
  if (argc != 2) return 2;
  auto base=std::filesystem::path(argv[1]);
  struct Source { const char *name, *code; };
  const Source sources[] = {
    {"shadow.vert", kShadowVs}, {"shadow.frag", kShadowFs},
    {"scene.vert", kSceneVs}, {"scene.frag", kSceneFs},
    {"screen.vert", kScreenVs}, {"far-sky.frag", kFarSkyFs},
    {"smoke.frag", kSmokeFs}, {"mirror.frag", kMirrorFs},
    {"mirror-soft.frag", kMirrorSoftFs}, {"mirror-mix.frag", kMirrorMixFs},
    {"ao.frag", kAoFs}, {"blur.frag", kBlurFs}, {"bright.frag", kBrightFs},
    {"dof.frag", kDofFs}, {"warp.frag", kWarpFs}, {"final.frag", kFinalFs},
    {"cloak.vert", kCloakVs}, {"cloak.frag", kCloakFs},
    {"shade.vert", kShadeVs}, {"shade.frag", kShadeFs},
    {"rain.vert", kRainVs}, {"rain.frag", kRainFs},
    {"mote.vert", kMoteVs}, {"mote.frag", kMoteFs},
    {"flat.frag", kFlatFs}, {"tv.frag", kTvFs}, {"spread.frag", kSpreadFs},
    {"beam.frag", kBeamFs}, {"tube.frag", kTubeFs},
    {"sheet.vert",kSheetVs},{"sheet.frag",kSheetFs},{"fine.vert",kFineVs},{"fine.frag",kFineFs},
    {"relief.vert",kReliefVs},{"relief.frag",kReliefFs},{"gold.vert",kGoldVs},{"gold.frag",kGoldFs},{"layer.frag",kLayerFs},{"spark.frag",kSparkFs},
    {"copy.frag","#version 330 core\nin vec2 uv; layout(location=0) out vec4 o; uniform sampler2D uTex; void main() { o = vec4(texture(uTex, uv).rgb, 0); }"}
  };
  for (bool es : {false, true}) {
    auto dir = base / (es ? "gles" : "desktop");
    std::filesystem::create_directories(dir);
    if (es) { std::ofstream cs(dir / "visibility-reduce.comp", std::ios::binary); cs << kVisibilityReduceCs; if (!cs) return 1; }
    for (auto &s : sources) {
      std::ofstream out(dir / s.name, std::ios::binary);
      out << ShaderSourceForApi(s.code, es);
      if (!out) return 1;
    }
  }
}
