# Toketrope
*One toke. One tap.*

## Project objective

Develop a sleek, elegant, extremely simple native Android application called **Toketrope**, written in Java, for my personal use on my Google Pixel 9.

Its sole purpose is to record my cannabis consumption with a single screen tap by incrementing the appropriate hourly entry in an existing Google spreadsheet.

This is a personal utility, not a commercial product. There is no intended audience other than me. Do not engineer for hypothetical users or future commercial distribution.

## Core functionality

Every tap of the main button should:

1. Capture the timestamp of the tap.
2. Round that timestamp to the nearest hour in my local time zone, America/Denver.
3. Locate the corresponding date and hour in the worksheet `dab log 2026`.
4. Increment the existing numerical value in the corresponding cell by one, treating an empty cell as zero.
5. Provide immediate, discreet visual confirmation of the successful recording.

The target Google spreadsheet is:

https://docs.google.com/spreadsheets/d/1tN57VX7Xpo-IWCC6jk3MtTT7GaM0lStXcITH3zytdK0/edit

Inspect the actual spreadsheet structure before implementing the integration. Do not redesign the spreadsheet.

Handle midnight rollover, daylight saving time, year boundaries, rapid successive taps and temporary connectivity failures correctly. Protect against lost or duplicate increments.

## Visual identity

The application should feel refined, understated, modern and deliberately minimalist.

- Brand name styled as **toketrope**.
- Dark forest green, charcoal and muted sage accents.
- Elegant, clean typography.
- Generous negative space.
- One prominent, beautifully designed circular button labeled **TOKE**.
- Subtle visual and haptic feedback.
- A discreet indication of the most recent successful recording.
- A simple geometric app icon, perhaps inspired by a clock or radial pattern.

No marijuana leaves, psychedelic graphics, stoner caricatures or unnecessary decoration.

Think elegant precision instrument rather than cannabis lifestyle app.

## Android integration

Use native Android development in Java, with a lightweight architecture and minimal dependencies.

Consider a home-screen widget that performs the same recording operation with a single tap, without requiring me to open the application.

Choose the simplest reliable and secure method of integrating with Google Sheets. Compare direct Sheets API access and a lightweight Google Apps Script endpoint before selecting an approach.

Do not embed sensitive credentials in the application or repository.

## Explicitly out of scope

- Commercial distribution
- Multi-user support
- Onboarding workflows
- User profiles
- Consumption recommendations
- Health coaching
- Social features
- Advertising
- Monetization
- Analytics dashboards
- Product or strain databases
- Unnecessary settings
- Speculative future features

Google authentication, if required for spreadsheet access, is an implementation detail rather than a product feature.

## Development workflow

We will develop this collaboratively in VS Code using Codex.

Begin by inspecting the available workspace, development environment and spreadsheet structure. Identify any missing prerequisites and propose a concise implementation plan. Explain consequential architectural decisions before committing to them.

Keep the codebase small, readable, maintainable and appropriately tested. Avoid architectural abstractions that serve no present purpose.

Ultimately, provide a working APK that I can install directly on my Pixel 9 without publishing it to Google Play.

## Guiding principle

Simplicity is the defining feature of Toketrope.

Every additional dependency, screen, interaction and line of code should justify its existence.

Make it sleek. Make it reliable. Make it beautiful.

**One toke. One tap. Nothing else.**