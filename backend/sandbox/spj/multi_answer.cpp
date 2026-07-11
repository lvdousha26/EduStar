/**
 * SPJ: 多解判定 — 用户输出任一合法解即 AC
 * 用法: ./Spj input.txt output.txt expected.txt
 *
 * 约定: expected.txt 是一个验证器 C++ 源码片段。
 * SPJ 将用户输出注入 expected.txt 中的检查逻辑并编译执行。
 *
 * 简化实现: expected.txt 第一行为答案行数 N，后续 N 行为合法答案集合。
 * 用户输出只要匹配其中任一行即 AC。
 *
 * 适用: 多解问题（如 "输出任意一组可行解"）
 */
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <fstream>
#include <sstream>
#include <unordered_set>
#include <vector>
#include <algorithm>

static std::string trim(const std::string &s) {
    size_t b = 0, e = s.size();
    while (b < e && (s[b] == ' ' || s[b] == '\t')) b++;
    while (e > b && (s[e-1] == ' ' || s[e-1] == '\t' || s[e-1] == '\r')) e--;
    return s.substr(b, e - b);
}

static std::string normalize(const std::string &s) {
    std::string t;
    bool inSpace = false;
    for (size_t i = 0; i < s.size(); i++) {
        if (s[i] == ' ' || s[i] == '\t') {
            if (!inSpace) { t += ' '; inSpace = true; }
        } else {
            t += s[i]; inSpace = false;
        }
    }
    while (!t.empty() && t.back() == ' ') t.pop_back();
    return t;
}

int main(int argc, char **argv) {
    if (argc != 4) {
        fprintf(stderr, "Usage: %s input output expected\n", argv[0]);
        return 2;
    }

    // 读取合法答案集 (expected.txt)
    std::unordered_set<std::string> validAnswers;
    {
        std::ifstream exp(argv[3]);
        if (!exp) { fprintf(stderr, "SPJ: cannot open %s\n", argv[3]); return 2; }
        std::string line;
        while (std::getline(exp, line)) {
            std::string t = trim(line);
            if (!t.empty()) validAnswers.insert(normalize(t));
        }
    }

    // 读取用户输出
    std::string userOut;
    {
        std::ifstream out(argv[2]);
        if (!out) return 1;
        std::ostringstream oss;
        oss << out.rdbuf();
        userOut = normalize(trim(oss.str()));
    }

    if (validAnswers.count(userOut)) return 0; // AC
    return 1; // WA
}
