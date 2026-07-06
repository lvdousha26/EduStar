package com.cupk.module.auth.captcha;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

public final class CaptchaUtils {

    private static final int WIDTH = 130;
    private static final int HEIGHT = 44;
    private static final int CODE_LENGTH = 4;
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Random RANDOM = new Random();

    private CaptchaUtils() {}

    public static CaptchaResult generate() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 背景
        g.setColor(new Color(245, 247, 250));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // 干扰线
        g.setColor(new Color(200, 210, 220));
        for (int i = 0; i < 5; i++) {
            int x1 = RANDOM.nextInt(WIDTH);
            int y1 = RANDOM.nextInt(HEIGHT);
            int x2 = RANDOM.nextInt(WIDTH);
            int y2 = RANDOM.nextInt(HEIGHT);
            g.drawLine(x1, y1, x2, y2);
        }

        // 干扰点
        for (int i = 0; i < 40; i++) {
            g.setColor(new Color(180 + RANDOM.nextInt(60), 190 + RANDOM.nextInt(50), 200 + RANDOM.nextInt(40)));
            g.fillOval(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), 2, 2);
        }

        // 验证码文字
        StringBuilder code = new StringBuilder();
        Font[] fonts = {
                new Font("Arial", Font.BOLD, 26),
                new Font("Arial", Font.ITALIC, 26),
        };

        for (int i = 0; i < CODE_LENGTH; i++) {
            char ch = CHARS.charAt(RANDOM.nextInt(CHARS.length()));
            code.append(ch);
            g.setFont(fonts[RANDOM.nextInt(fonts.length)]);
            Color color = new Color(40 + RANDOM.nextInt(80), 80 + RANDOM.nextInt(100), 160 + RANDOM.nextInt(60));
            g.setColor(color);
            int x = 15 + i * 26 + RANDOM.nextInt(8);
            int y = 28 + RANDOM.nextInt(10);
            double angle = (RANDOM.nextDouble() - 0.5) * 0.4;
            g.rotate(angle, x, y);
            g.drawString(String.valueOf(ch), x, y);
            g.rotate(-angle, x, y);
        }

        g.dispose();

        // 转 Base64
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        try {
            javax.imageio.ImageIO.write(image, "png", baos);
        } catch (java.io.IOException e) {
            throw new RuntimeException("验证码生成失败", e);
        }
        String base64 = java.util.Base64.getEncoder().encodeToString(baos.toByteArray());
        return new CaptchaResult(code.toString(), "data:image/png;base64," + base64);
    }

    public record CaptchaResult(String code, String imageBase64) {}
}
