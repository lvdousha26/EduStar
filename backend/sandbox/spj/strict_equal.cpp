/**
 * SPJ: 严格逐字节比对
 * 用法: ./Spj input.txt output.txt expected.txt
 * 退出码: 0=AC, 1=WA, 2=PE
 *
 * 适用: 答案唯一确定的题目（如 A+B Problem）
 */
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <fstream>
#include <sstream>

static std::string readAll(const char *path) {
    std::ifstream in(path);
    if (!in) {
        fprintf(stderr, "SPJ: cannot open %s\n", path);
        exit(2);
    }
    std::ostringstream oss;
    oss << in.rdbuf();
    std::string s = oss.str();
    // 去除末尾空白
    while (!s.empty() && (s.back() == '\n' || s.back() == '\r' || s.back() == ' '))
        s.pop_back();
    return s;
}

int main(int argc, char **argv) {
    if (argc != 4) {
        fprintf(stderr, "Usage: %s input output expected\n", argv[0]);
        return 2;
    }
    std::string user = readAll(argv[2]);
    std::string expected = readAll(argv[3]);

    // 严格比对
    if (user == expected) return 0;   // AC
    return 1;                          // WA
}
