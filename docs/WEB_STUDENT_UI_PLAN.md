# Student Web UI — Professional Design Plan

**Goal:** Phone + host share one identity — **Ink Navy / Pearl / Electric Coral**.

## Palette

| Token | Hex | Use |
|---|---|---|
| Ink Navy | `#141B2D` | Background / structure |
| Pearl | `#F4F1EA` | Primary text |
| Electric Coral | `#FF5A4E` | CTAs / focus / accents |

## Decision

| Do | Don’t |
|---|---|
| Brand-first masthead, coral CTA | Teal SaaS glow / IP soup on join |
| Offline-safe local fonts only | Google Fonts / CDN |
| Technical URLs on `/connect` only | Clutter the join form |
| Same palette on Swing host + web | Mismatched themes |

## Build

1. Student CSS (`app.css`)  
2. Host `UiTheme` + FlatLaf  
3. Join / room / About / Connect / Privacy  
