# landing-site Specification

## Purpose

TBD

## Requirements

### Requirement: Static GitHub Pages site
The repository SHALL include a static HTML/CSS landing page deployed to GitHub Pages via GitHub Actions.

#### Scenario: Automated deployment on main
- **WHEN** changes to the landing site are pushed to `main` (or triggered manually)
- **THEN** GitHub Actions deploys the static site to GitHub Pages without requiring a client-side build framework

### Requirement: Direct APK download
The landing page SHALL provide a direct download link to the latest GitHub Release APK without requiring terminal verification steps in the main page flow.

#### Scenario: Visitor downloads latest APK
- **WHEN** a visitor clicks the download button on the landing page
- **THEN** the browser downloads the latest signed release APK from GitHub Releases

### Requirement: Mode showcase and outcome-focused copy
The landing page SHALL present Exact's four active modes (Standard, Scientific, Programmer `Beta`, and Unit Converter) via an interactive mode switcher with Light/Dark screenshot views and concise, outcome-focused descriptions, excluding unshipped `Coming soon` modes and redundant UI narration.

#### Scenario: Interactive mode inspection
- **WHEN** a visitor selects any of the four active mode tabs or toggles Light/Dark theme
- **THEN** the landing page displays real device screenshots and plain-language descriptions of what each mode helps the user accomplish

### Requirement: Footer source and license links
The landing page SHALL keep source repository, license, and privacy links quietly in the footer, without a main-flow verification band or unnecessary disclaimers about the `"Calculator"` launcher label.

#### Scenario: Footer links available
- **WHEN** a visitor scrolls to the footer
- **THEN** links to the GitHub repository, MIT `LICENSE`, Microsoft `NOTICE`, and offline/zero-data privacy statement are present

### Requirement: SEO and social share metadata
The landing page SHALL include SEO-positioned title/description metadata, a canonical URL, theme-color, and Open Graph / Twitter Card tags for link previews.

#### Scenario: Search engine and social preview metadata present
- **WHEN** a search crawler or social platform fetches `https://svijaykoushik.github.io/exact/`
- **THEN** the HTML `<head>` includes `<title>`, SEO-positioned `<meta name="description">` (`<= 125` chars) naming offline/open-source/Standard/Scientific/Programmer/Unit Converter positioning, `<link rel="canonical">`, `<meta name="theme-color">`, `<link rel="apple-touch-icon" sizes="180x180" href="apple-touch-icon.png" />`, `<link rel="manifest" href="site.webmanifest" />`, Open Graph (`og:type`, `og:locale` `en_US`, `og:site_name`, `og:title`, `og:description`, `og:url`, `og:image`, `og:image:width` `1200`, `og:image:height` `630`, `og:image:alt`) pointing to a dedicated `1200×630` logo/headline/CTA social card (`og-image.png`), Twitter Card (`twitter:card` `summary_large_image`, `twitter:site` `@VijaykoushikS`, `twitter:title`, `twitter:description`, `twitter:image`), and JSON-LD `SoftwareApplication` structured data
