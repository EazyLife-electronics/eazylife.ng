# EazyLife brand kit

## Logos (svg/ and 2000px png/)
Names are `layout-colour`. Layouts: stacked, horizontal, mark. Colours:
- light: full colour, for light backgrounds
- dark: full colour, for dark backgrounds
- white / black: one colour, for print, stamps, engraving and photos

`logo.svg` is stacked-light. `eazylife-light.svg` and `eazylife-dark.svg` are the horizontal lockups.
`icon-e` is the app icon.

## Colours
| Name | Hex |
|---|---|
| Teal | #00B09B |
| Lime | #8DC63F |
| Ink | #1A2E2B |
| Dark background | #0F1715 |

## Web
Put these files in the site root:
```html
<link rel="icon" href="/favicon.ico" sizes="32x32">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="/apple-touch-icon.png">
<meta property="og:image" content="https://eazylife.ng/og-image.jpg">
```
For a web app manifest use icon-192.png, favicon-512.png and icon-maskable-512.png.

## Android
Copy `android/res/` into `android-app/app/src/main/res/`, then set in AndroidManifest.xml:
`android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"`.

## Source
Traced from `assets/pictures/logo_black.png` (697x464) and `icon_light.png` (446x446).
Social banner text is Poppins, converted to outlines.
