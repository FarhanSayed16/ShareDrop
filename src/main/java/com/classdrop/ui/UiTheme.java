package com.classdrop.ui;

import java.awt.Color;
import java.awt.Font;

/** ClassDrop visual system — Ink Navy / Pearl / Electric Coral. */
public final class UiTheme {
    private UiTheme() {}

    // #141B2D Ink Navy
    public static final Color BG = new Color(0x14, 0x1B, 0x2D);
    public static final Color SURFACE = new Color(0x1C, 0x24, 0x38);
    public static final Color SURFACE_ALT = new Color(0x2A, 0x33, 0x48);
    public static final Color BORDER = new Color(0x3D, 0x48, 0x62);
    // #F4F1EA Pearl
    public static final Color TEXT = new Color(0xF4, 0xF1, 0xEA);
    public static final Color MUTED = new Color(0xA8, 0xB0, 0xC0);
    // #FF5A4E Electric Coral
    public static final Color ACCENT = new Color(0xFF, 0x5A, 0x4E);
    public static final Color ACCENT_SOFT = new Color(0xFF, 0x9A, 0x92);
    public static final Color ACCENT_DIM = new Color(0xFF, 0x5A, 0x4E, 40);
    public static final Color DANGER = new Color(0xFF, 0x5A, 0x4E);
    public static final Color WARN = new Color(0xF5, 0xB9, 0x42);
    public static final Color OK = new Color(0x3D, 0xDC, 0x97);
    public static final Color INFO = new Color(0x7E, 0xB6, 0xFF);

    /** Fully opaque banner fills — avoid translucent + opaque Swing paint bugs. */
    public static final Color BANNER_OK_BG = new Color(0x1A, 0x3A, 0x32);
    public static final Color BANNER_OK_FG = new Color(0xB6, 0xF0, 0xD4);
    public static final Color BANNER_LAN_BG = new Color(0x22, 0x2A, 0x40);
    public static final Color BANNER_LAN_FG = new Color(0xF4, 0xF1, 0xEA);
    public static final Color BANNER_WARN_BG = new Color(0x3A, 0x2E, 0x18);
    public static final Color BANNER_WARN_FG = new Color(0xF8, 0xD4, 0x8A);
    public static final Color BANNER_ERR_BG = new Color(0x3A, 0x1E, 0x24);
    public static final Color BANNER_ERR_FG = new Color(0xFF, 0xB4, 0xAE);
    public static final Color BANNER_INFO_BG = new Color(0x1E, 0x2A, 0x40);
    public static final Color BANNER_INFO_FG = new Color(0xC5, 0xD8, 0xF5);

    public static final Font UI = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font UI_BOLD = new Font("Segoe UI Semibold", Font.BOLD, 13);
    public static final Font UI_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font UI_SMALL_BOLD = new Font("Segoe UI Semibold", Font.BOLD, 12);
    public static final Font BRAND = new Font("Segoe UI Semibold", Font.BOLD, 22);
    public static final Font CODE = new Font("Consolas", Font.BOLD, 40);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 12);
    public static final Font BUTTON = new Font("Segoe UI Semibold", Font.PLAIN, 12);
}
