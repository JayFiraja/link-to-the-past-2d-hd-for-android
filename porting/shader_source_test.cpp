#include "hd2d/gles_shader_source.h"
#include <cassert>
int main() {
    const std::string source = "#version 330 core\nvoid main() {}\n";
    assert(hd2d::ShaderSourceForApi(source, false) == source);
    auto es = hd2d::ShaderSourceForApi(source, true);
    assert(es.rfind("#version 320 es\n", 0) == 0);
    assert(es.find("precision highp sampler2DArrayShadow;") != std::string::npos);
    assert(es.find("void main() {}\n") != std::string::npos);
    const std::string effect = "#version 330 core\nuniform vec3 uTint = vec3(1);\nf = f * f * (3 - 2 * f);";
    const auto converted = hd2d::ShaderSourceForApi(effect, true);
    assert(converted.find("uniform vec3 uTint;") != std::string::npos);
    assert(converted.find("f = f * f * (3.0 - 2.0 * f);") != std::string::npos);
    assert(hd2d::ShaderSourceForApi(effect, false) == effect);
    const std::string already_es = "#version 320 es\nvoid main() {}";
    assert(hd2d::ShaderSourceForApi(already_es, true) == already_es);
}
