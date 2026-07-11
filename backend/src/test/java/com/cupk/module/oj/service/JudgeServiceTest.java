package com.cupk.module.oj.service;

import com.cupk.module.oj.entity.OjTestCase;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SPJ（Special Judge）功能单元测试。
 * 需本地已安装 gcc/g++ 或 Docker sandbox 镜像。
 */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class JudgeServiceTest {

    @Autowired
    private JudgeService judgeService;

    private static final String WORK_ID = "spj-test";
    private static final String WORK_ID_COMPILE = "spj-test-compile";

    // ==================== SPJ 程序源码 ====================

    // 严格比对：output == expected → AC；不相等 → WA
    private static final String SPJ_STRICT =
        "#include <fstream>\n" +
        "#include <string>\n" +
        "#include <sstream>\n" +
        "static std::string readAll(const char *p) { std::ifstream in(p); std::ostringstream o; o << in.rdbuf(); return o.str(); }\n" +
        "static std::string trim(std::string s) { while(!s.empty()&&(s.back()=='\\n'||s.back()=='\\r'||s.back()==' '))s.pop_back(); return s; }\n" +
        "int main(int c, char **v) {\n" +
        "  if (c != 4) return 2;\n" +
        "  return trim(readAll(v[2])) == trim(readAll(v[3])) ? 0 : 1;\n" +
        "}\n";

    // 浮点容差比对
    private static final String SPJ_FLOAT =
        "#include <fstream>\n" +
        "#include <cmath>\n" +
        "#include <string>\n" +
        "#include <sstream>\n" +
        "static std::string readAll(const char *p) { std::ifstream in(p); std::ostringstream o; o << in.rdbuf(); return o.str(); }\n" +
        "static std::string trim(std::string s) { while(!s.empty()&&(s.back()=='\\n'||s.back()=='\\r'||s.back()==' '))s.pop_back(); return s; }\n" +
        "int main(int, char **v) {\n" +
        "  std::string a = trim(readAll(v[2]));\n" +
        "  std::string b = trim(readAll(v[3]));\n" +
        "  double va = std::stod(a), vb = std::stod(b);\n" +
        "  double diff = std::fabs(va - vb);\n" +
        "  double rel = 1e-6 * std::fmax(1.0, std::fmax(std::fabs(va), std::fabs(vb)));\n" +
        "  return diff <= rel ? 0 : 1;\n" +
        "}\n";

    // 多解判定：expected.txt 中任意一行匹配即 AC
    private static final String SPJ_MULTI =
        "#include <fstream>\n" +
        "#include <string>\n" +
        "#include <sstream>\n" +
        "#include <unordered_set>\n" +
        "static std::string trim(std::string s) { size_t b=0,e=s.size(); while(b<e&&(s[b]==' '||s[b]=='\\n'||s[b]=='\\r'))b++; while(e>b&&(s[e-1]==' '||s[e-1]=='\\n'||s[e-1]=='\\r'))e--; return s.substr(b,e-b); }\n" +
        "int main(int, char **v) {\n" +
        "  std::unordered_set<std::string> ans;\n" +
        "  std::ifstream exp(v[3]); std::string line;\n" +
        "  while (std::getline(exp, line)) { auto t = trim(line); if (!t.empty()) ans.insert(t); }\n" +
        "  std::ifstream out(v[2]); std::ostringstream o; o << out.rdbuf();\n" +
        "  return ans.count(trim(o.str())) ? 0 : 1;\n" +
        "}\n";

    // 始终 AC（用于测试 SPJ 编译和执行基础设施）
    private static final String SPJ_PASS =
        "int main() { return 0; }\n";

    // 始终 WA
    private static final String SPJ_FAIL =
        "int main() { return 1; }\n";

    // ==================== 测试用的用户程序 ====================

    private static final String USER_AC =
        "#include <stdio.h>\nint main() { printf(\"42\\n\"); return 0; }\n";

    private static final String USER_WA =
        "#include <stdio.h>\nint main() { printf(\"99\\n\"); return 0; }\n";

    // ==================== 编译测试 ====================

    @Test
    @Order(1)
    @DisplayName("SPJ 严格比对源码编译成功")
    void shouldCompileSpjStrict() {
        String err = judgeService.compileSPJ(SPJ_STRICT, WORK_ID_COMPILE + "-1");
        assertNull(err, "编译应成功: " + err);
        assertTrue(Files.exists(Path.of("uploads/oj", WORK_ID_COMPILE + "-1", "Spj")));
    }

    @Test
    @Order(2)
    @DisplayName("SPJ 源码编译失败返回错误信息")
    void shouldFailCompileSpjWithSyntaxError() {
        String err = judgeService.compileSPJ("syntax error !!!", WORK_ID_COMPILE + "-2");
        assertNotNull(err, "语法错误应返回非 null");
        assertTrue(err.length() > 0);
    }

    // ==================== 判题测试 ====================

    @Test
    @Order(3)
    @DisplayName("SPJ 严格比对 — 用户输出正确 → AC")
    void spjStrictAc() {
        assertJudgeResult(SPJ_STRICT, USER_AC, "42", "42", "C", "AC");
    }

    @Test
    @Order(4)
    @DisplayName("SPJ 严格比对 — 用户输出错误 → WA")
    void spjStrictWa() {
        assertJudgeResult(SPJ_STRICT, USER_WA, "42", "42", "C", "WA");
    }

    @Test
    @Order(5)
    @DisplayName("SPJ 浮点容差 — 误差内 → AC")
    void spjFloatWithinTolerance() {
        assertJudgeResult(SPJ_FLOAT, "#include <stdio.h>\nint main() { printf(\"3.141592\\n\"); return 0; }\n",
                "3.14159", "3.141593", "C", "AC");
    }

    @Test
    @Order(6)
    @DisplayName("SPJ 浮点容差 — 误差外 → WA")
    void spjFloatOutOfTolerance() {
        assertJudgeResult(SPJ_FLOAT, "#include <stdio.h>\nint main() { printf(\"1.0\\n\"); return 0; }\n",
                "3.14159", "100.0", "C", "WA");
    }

    @Test
    @Order(7)
    @DisplayName("SPJ 多解判定 — 匹配任一合法解 → AC")
    void spjMultiAnswerMatch() {
        // expected.txt 列出多个合法解
        assertJudgeResult(SPJ_MULTI, "#include <stdio.h>\nint main() { printf(\"YES\\n\"); return 0; }\n",
                "42\nYES\nNO\nPASS", "YES", "C", "AC");
    }

    @Test
    @Order(8)
    @DisplayName("SPJ 多解判定 — 不匹配 → WA")
    void spjMultiAnswerMismatch() {
        // 用户输出 MAYBE，但合法答案只有 YES/NO/UNDECIDED，不包含 MAYBE
        assertJudgeResult(SPJ_MULTI, "#include <stdio.h>\nint main() { printf(\"MAYBE\\n\"); return 0; }\n",
                "YES\nNO\nUNDECIDED", "YES\nNO\nUNDECIDED", "C", "WA");
    }

    @Test
    @Order(9)
    @DisplayName("SPJ 始终返回 0 → AC")
    void spjAlwaysPass() {
        assertJudgeResult(SPJ_PASS, USER_AC, "anything", "anything", "C", "AC");
    }

    @Test
    @Order(10)
    @DisplayName("SPJ 始终返回 1 → WA")
    void spjAlwaysFail() {
        assertJudgeResult(SPJ_FAIL, USER_AC, "anything", "anything", "C", "WA");
    }

    // ==================== 回退模式测试 (无 Docker) ====================

    @Test
    @Order(11)
    @DisplayName("SPJ ProcessBuilder 回退 — 编译+执行")
    void spjFallbackMode() {
        // 此测试在无 Docker 时仍可通过（依赖本地 g++）
        assertJudgeResult(SPJ_STRICT,
                "#include <stdio.h>\nint main() { printf(\"hello\\n\"); return 0; }\n",
                "hello", "hello", "C", "AC");
    }

    // ==================== 用户程序编译失败 ====================

    @Test
    @Order(12)
    @DisplayName("用户程序编译失败 — SPJ 模式 → CE")
    void spjUserCompileError() {
        String userSource = "this is not valid C code !!!";
        String compileErr = judgeService.compile(userSource, "C", WORK_ID + "-ce");
        assertNotNull(compileErr, "编译错误应返回非 null");

        // 不存在可执行文件，judge 应返回 CE
        JudgeService.JudgeResult result = judgeService.judge(
                WORK_ID + "-ce", List.of(testCase(1, "x", "x")),
                1000, 65536, "C", "SPJ", SPJ_STRICT);
        assertEquals("CE", result.getStatus());
    }

    // ==================== 辅助方法 ====================

    private void assertJudgeResult(String spjSource, String userSource,
                                   String input, String expected,
                                   String language, String expectedStatus) {
        String workId = WORK_ID + "-" + System.nanoTime();

        // 1. 编译 SPJ
        String spjErr = judgeService.compileSPJ(spjSource, workId);
        assertNull(spjErr, "SPJ 编译应成功: " + spjErr);

        // 2. 编译用户程序
        String compileErr = judgeService.compile(userSource, language, workId);
        assertNull(compileErr, "用户程序编译应成功: " + compileErr);

        // 3. 判题
        JudgeService.JudgeResult result = judgeService.judge(
                workId, List.of(testCase(1, input, expected)),
                1000, 65536, language, "SPJ", spjSource);

        assertEquals(expectedStatus, result.getStatus(),
                "status mismatch (details: " +
                (result.getDetails().isEmpty() ? "none" : result.getDetails().get(0).getErrorMsg()) + ")");

        // 4. 清理
        judgeService.cleanup(workId);
    }

    private OjTestCase testCase(int id, String input, String expected) {
        OjTestCase tc = new OjTestCase();
        tc.setId(id);
        tc.setInputData(input);
        tc.setExpectedOutput(expected);
        return tc;
    }
}
