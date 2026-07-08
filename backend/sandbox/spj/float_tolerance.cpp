/**
 * SPJ: 浮点数误差容忍
 * 用法: ./Spj input.txt output.txt expected.txt
 *
 * expected.txt 第一行为允许的绝对/相对误差（默认 1e-6）：
 *   EPS=1e-6
 * 后续行为预期输出，与用户输出逐行比较。
 * 数值按 double 解析后比较 |a-b| <= max(eps, eps * max(|a|,|b|))。
 * 非数值行严格字符串比对。
 *
 * 适用: 浮点计算题（求根、几何问题）
 */
#include <cstdio>
#include <cstdlib>
#include <cmath>
#include <string>
#include <cstring>
#include <fstream>
#include <sstream>
#include <vector>

static const double DEFAULT_EPS = 1e-6;

static bool isNumber(const std::string &s) {
    if (s.empty()) return false;
    char *end = nullptr;
    strtod(s.c_str(), &end);
    return end != nullptr && *end == '\0' && end != s.c_str();
}

static bool fuzzyEqual(const std::string &a, const std::string &b, double eps) {
    if (a == b) return true;
    if (isNumber(a) && isNumber(b)) {
        double va = strtod(a.c_str(), nullptr);
        double vb = strtod(b.c_str(), nullptr);
        double diff = fabs(va - vb);
        double rel = eps * fmax(1.0, fmax(fabs(va), fabs(vb)));
        return diff <= rel;
    }
    return false; // 非数值不同 → WA
}

static std::vector<std::string> readLines(const char *path) {
    std::vector<std::string> lines;
    std::ifstream in(path);
    if (!in) return lines;
    std::string line;
    while (std::getline(in, line)) {
        while (!line.empty() && (line.back() == '\r')) line.pop_back();
        lines.push_back(line);
    }
    return lines;
}

int main(int argc, char **argv) {
    if (argc != 4) {
        fprintf(stderr, "Usage: %s input output expected\n", argv[0]);
        return 2;
    }

    std::vector<std::string> expected = readLines(argv[3]);
    std::vector<std::string> user = readLines(argv[2]);

    double eps = DEFAULT_EPS;
    size_t start = 0;

    // 首行可指定误差
    if (!expected.empty() && expected[0].rfind("EPS=", 0) == 0) {
        eps = strtod(expected[0].c_str() + 4, nullptr);
        start = 1;
    }

    // 移除 expected 末尾空行
    while (!expected.empty() && expected.back().empty()) expected.pop_back();
    while (!user.empty() && user.back().empty()) user.pop_back();

    size_t n = expected.size() - start;
    if (user.size() != n) return 1; // WA: 行数不一致

    for (size_t i = 0; i < n; i++) {
        if (!fuzzyEqual(user[i], expected[start + i], eps))
            return 1; // WA
    }

    return 0; // AC
}
