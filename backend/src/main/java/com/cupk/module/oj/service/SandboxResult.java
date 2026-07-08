package com.cupk.module.oj.service;

import lombok.Data;

@Data
public class SandboxResult {
    /** 程序实际退出码 */
    private int exitCode;
    /** 程序 stdout 输出 */
    private String stdout;
    /** 最终判题状态: AC/TLE/MLE/RE，null 表示需要进一步比对 */
    private String status;
    /** 执行耗时 ms */
    private int timeMs;
    /** 错误信息 */
    private String errorMsg;
}
